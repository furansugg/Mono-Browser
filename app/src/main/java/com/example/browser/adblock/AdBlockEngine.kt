package com.example.browser.adblock

import android.content.Context
import com.example.browser.storage.AdBlockDao
import com.example.browser.storage.AdBlockStatsEntity
import com.example.browser.storage.CustomFilterRuleEntity
import com.example.browser.storage.FilterSubscriptionEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicLong

data class BlockedEvent(
    val url: String,
    val host: String,
    val category: FilterCategory,
    val matchedRule: String,
    val timestamp: Long = System.currentTimeMillis(),
)

data class BlockDecision(
    val blocked: Boolean,
    val category: FilterCategory? = null,
    val matchedRule: String? = null,
)

data class AdBlockStatsSnapshot(
    val adsBlocked: Long = 0L,
    val trackersBlocked: Long = 0L,
    val lastFilterUpdateAt: Long = 0L,
    val activeNetworkRuleCount: Int = 0,
    val activeCosmeticRuleCount: Int = 0,
) {
    val totalBlocked: Long get() = adsBlocked + trackersBlocked
}

class AdBlockEngine(
    private val context: Context,
    private val adBlockDao: AdBlockDao,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val filterDir = File(context.filesDir, "adblock").apply { mkdirs() }
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .build()

    // Fast O(1) domain hash maps
    private val blockedDomains = ConcurrentHashMap<String, Pair<FilterCategory, String>>()
    private val exceptionDomains = ConcurrentHashMap<String, String>()
    private val patternRules = CopyOnWriteArrayList<NetworkFilterRule>()
    private val exceptionPatternRules = CopyOnWriteArrayList<NetworkFilterRule>()

    private val globalCosmeticSelectors = CopyOnWriteArrayList<String>()
    private val domainCosmeticRules = ConcurrentHashMap<String, MutableList<CosmeticRule>>()
    private val exceptionCosmeticSelectors = ConcurrentHashMap<String, MutableSet<String>>()

    // Per-site runtime allowlist cache (host -> adBlockEnabled)
    private val siteAllowlistCache = ConcurrentHashMap<String, Boolean>()

    // Per-tab blocked counts & recent blocked request log
    private val tabBlockedCounts = ConcurrentHashMap<String, AtomicLong>()
    private val tabBlockedEvents = ConcurrentHashMap<String, CopyOnWriteArrayList<BlockedEvent>>()

    private val adsCounter = AtomicLong(0L)
    private val trackersCounter = AtomicLong(0L)
    private val lastUpdatedCounter = AtomicLong(0L)

    private val _statsFlow = MutableStateFlow(AdBlockStatsSnapshot())
    val statsFlow: StateFlow<AdBlockStatsSnapshot> = _statsFlow.asStateFlow()

    private val _tabEventsRevision = MutableStateFlow(0L)
    val tabEventsRevision: StateFlow<Long> = _tabEventsRevision.asStateFlow()

    val subscriptionsFlow: Flow<List<FilterSubscriptionEntity>> = adBlockDao.observeSubscriptions()
    val customRulesFlow: Flow<List<CustomFilterRuleEntity>> = adBlockDao.observeCustomRules()

    @Volatile
    private var initialized = false

    suspend fun initialize() = withContext(Dispatchers.IO) {
        if (initialized) return@withContext
        adBlockDao.insertSubscriptionsIgnore(DefaultFilterLists.defaultSubscriptions())
        val existingStats = adBlockDao.getStats()
        if (existingStats == null) {
            val initial = AdBlockStatsEntity(
                id = 1,
                adsBlocked = 0L,
                trackersBlocked = 0L,
                lastFilterUpdateAt = System.currentTimeMillis(),
            )
            adBlockDao.upsertStats(initial)
            lastUpdatedCounter.set(initial.lastFilterUpdateAt)
        } else {
            adsCounter.set(existingStats.adsBlocked)
            trackersCounter.set(existingStats.trackersBlocked)
            lastUpdatedCounter.set(existingStats.lastFilterUpdateAt)
        }
        rebuildRules()
        initialized = true
    }

    suspend fun rebuildRules() = withContext(Dispatchers.IO) {
        val newBlockedDomains = ConcurrentHashMap<String, Pair<FilterCategory, String>>()
        val newExceptionDomains = ConcurrentHashMap<String, String>()
        val newPatternRules = mutableListOf<NetworkFilterRule>()
        val newExceptionPatterns = mutableListOf<NetworkFilterRule>()
        val newGlobalCosmetics = linkedSetOf<String>()
        val newDomainCosmetics = ConcurrentHashMap<String, MutableList<CosmeticRule>>()
        val newExceptionCosmetics = ConcurrentHashMap<String, MutableSet<String>>()

        fun ingestLines(lines: List<String>, category: FilterCategory) {
            for (line in lines) {
                when (val parsed = EasyListRuleParser.parseLine(line, category)) {
                    ParsedFilterLine.Ignore -> Unit
                    is ParsedFilterLine.Cosmetic -> {
                        val rule = parsed.rule
                        if (rule.isException) {
                            if (rule.domains.isEmpty()) {
                                newGlobalCosmetics.remove(rule.selector)
                            } else {
                                rule.domains.forEach { dom ->
                                    newExceptionCosmetics.getOrPut(dom) { mutableSetOf() }.add(rule.selector)
                                }
                            }
                        } else {
                            if (rule.domains.isEmpty() && rule.excludedDomains.isEmpty()) {
                                newGlobalCosmetics.add(rule.selector)
                            } else {
                                val keys = rule.domains.ifEmpty { setOf("*") }
                                keys.forEach { dom ->
                                    newDomainCosmetics.getOrPut(dom) { mutableListOf() }.add(rule)
                                }
                            }
                        }
                    }

                    is ParsedFilterLine.Network -> {
                        val rule = parsed.rule
                        val simpleDomainRule = rule.domainAnchor != null &&
                            rule.pattern.isEmpty() &&
                            !rule.thirdPartyOnly &&
                            !rule.firstPartyOnly &&
                            rule.resourceTypes.isEmpty() &&
                            rule.includedDomains.isEmpty() &&
                            rule.excludedDomains.isEmpty()

                        if (simpleDomainRule) {
                            val anchor = rule.domainAnchor!!
                            if (rule.isException) {
                                newExceptionDomains[anchor] = rule.rawRule
                            } else {
                                newBlockedDomains[anchor] = rule.category to rule.rawRule
                            }
                        } else if (rule.isException) {
                            newExceptionPatterns.add(rule)
                        } else {
                            newPatternRules.add(rule)
                        }
                    }
                }
            }
        }

        val subs = adBlockDao.getSubscriptions()
        for (sub in subs) {
            if (!sub.isEnabled) continue
            val cat = runCatching { FilterCategory.valueOf(sub.category) }.getOrDefault(FilterCategory.AD)
            val cachedFile = File(filterDir, "${sub.id}.txt")
            if (cachedFile.exists()) {
                val lines = cachedFile.readLines()
                ingestLines(lines, cat)
            } else if (sub.isBuiltIn) {
                val (builtInCat, lines) = DefaultFilterLists.rulesForBuiltIn(sub.id)
                ingestLines(lines, builtInCat)
            }
        }

        val customRules = adBlockDao.getEnabledCustomRules()
        ingestLines(customRules.map { it.ruleText }, FilterCategory.AD)

        blockedDomains.clear()
        blockedDomains.putAll(newBlockedDomains)
        exceptionDomains.clear()
        exceptionDomains.putAll(newExceptionDomains)
        patternRules.clear()
        patternRules.addAll(newPatternRules)
        exceptionPatternRules.clear()
        exceptionPatternRules.addAll(newExceptionPatterns)
        globalCosmeticSelectors.clear()
        globalCosmeticSelectors.addAll(newGlobalCosmetics)
        domainCosmeticRules.clear()
        domainCosmeticRules.putAll(newDomainCosmetics)
        exceptionCosmeticSelectors.clear()
        exceptionCosmeticSelectors.putAll(newExceptionCosmetics)

        emitStatsSnapshot()
    }

    fun updateSiteAllowlistSnapshot(allowlistMap: Map<String, Boolean>) {
        siteAllowlistCache.clear()
        siteAllowlistCache.putAll(allowlistMap)
    }

    fun setSiteAdBlockEnabled(host: String, enabled: Boolean) {
        if (host.isBlank()) return
        siteAllowlistCache[host.lowercase()] = enabled
    }

    fun isSiteAdBlockEnabled(host: String): Boolean {
        if (host.isBlank()) return true
        val lower = host.lowercase()
        siteAllowlistCache[lower]?.let { return it }
        val bare = lower.removePrefix("www.")
        siteAllowlistCache[bare]?.let { return it }
        return true
    }

    fun resetTabStats(tabId: String) {
        tabBlockedCounts[tabId] = AtomicLong(0L)
        tabBlockedEvents[tabId] = CopyOnWriteArrayList()
        _tabEventsRevision.value = System.currentTimeMillis()
    }

    fun getTabBlockedCount(tabId: String): Long = tabBlockedCounts[tabId]?.get() ?: 0L

    fun getTabBlockedEvents(tabId: String): List<BlockedEvent> =
        tabBlockedEvents[tabId]?.toList().orEmpty()

    fun shouldBlockRequest(
        tabId: String,
        requestUrl: String,
        pageHost: String,
        resourceType: ResourceType,
        masterEnabled: Boolean,
        trackerProtectionEnabled: Boolean,
        recordStats: Boolean = true,
    ): BlockDecision {
        if (!masterEnabled && !trackerProtectionEnabled) {
            return BlockDecision(blocked = false)
        }
        if (resourceType == ResourceType.MAIN_FRAME) {
            return BlockDecision(blocked = false)
        }
        if (pageHost.isNotBlank() && !isSiteAdBlockEnabled(pageHost)) {
            return BlockDecision(blocked = false)
        }

        val reqUri = runCatching { android.net.Uri.parse(requestUrl) }.getOrNull() ?: return BlockDecision(false)
        val reqHost = reqUri.host?.lowercase()?.trimEnd('.') ?: return BlockDecision(false)
        if (reqHost.isBlank()) return BlockDecision(false)

        val lowerUrl = requestUrl.lowercase()
        val lowerPageHost = pageHost.lowercase().trimEnd('.')
        val isThirdParty = lowerPageHost.isNotBlank() && !isSameSite(reqHost, lowerPageHost)

        // Check exception domains first (@@||domain^)
        if (matchesDomainHierarchy(reqHost, exceptionDomains) != null) {
            return BlockDecision(blocked = false)
        }
        for (excRule in exceptionPatternRules) {
            if (matchesNetworkRule(excRule, lowerUrl, reqHost, lowerPageHost, isThirdParty, resourceType)) {
                return BlockDecision(blocked = false)
            }
        }

        // Fast O(1) domain hierarchy match
        val domainHit = matchesDomainHierarchy(reqHost, blockedDomains)
        if (domainHit != null) {
            val (category, rawRule) = domainHit
            if (shouldEnforceCategory(category, masterEnabled, trackerProtectionEnabled)) {
                if (recordStats) {
                    recordBlockedHit(tabId, requestUrl, reqHost, category, rawRule)
                }
                return BlockDecision(blocked = true, category = category, matchedRule = rawRule)
            }
        }

        // Pattern & option rules
        for (rule in patternRules) {
            if (!shouldEnforceCategory(rule.category, masterEnabled, trackerProtectionEnabled)) continue
            if (matchesNetworkRule(rule, lowerUrl, reqHost, lowerPageHost, isThirdParty, resourceType)) {
                if (recordStats) {
                    recordBlockedHit(tabId, requestUrl, reqHost, rule.category, rule.rawRule)
                }
                return BlockDecision(blocked = true, category = rule.category, matchedRule = rule.rawRule)
            }
        }

        return BlockDecision(blocked = false)
    }

    private fun shouldEnforceCategory(
        category: FilterCategory,
        masterEnabled: Boolean,
        trackerProtectionEnabled: Boolean,
    ): Boolean = when (category) {
        FilterCategory.TRACKER -> trackerProtectionEnabled
        FilterCategory.AD, FilterCategory.MALVERTISING -> masterEnabled
    }

    private fun <T> matchesDomainHierarchy(host: String, map: Map<String, T>): T? {
        var current = host
        while (current.isNotEmpty()) {
            map[current]?.let { return it }
            val dot = current.indexOf('.')
            if (dot < 0) break
            current = current.substring(dot + 1)
        }
        return null
    }

    private fun matchesNetworkRule(
        rule: NetworkFilterRule,
        lowerUrl: String,
        reqHost: String,
        pageHost: String,
        isThirdParty: Boolean,
        resourceType: ResourceType,
    ): Boolean {
        if (rule.thirdPartyOnly && !isThirdParty) return false
        if (rule.firstPartyOnly && isThirdParty) return false
        if (rule.resourceTypes.isNotEmpty() && resourceType !in rule.resourceTypes) return false

        if (rule.excludedDomains.isNotEmpty() && pageHost.isNotEmpty()) {
            if (rule.excludedDomains.any { isHostOrSubdomain(pageHost, it) }) return false
        }
        if (rule.includedDomains.isNotEmpty()) {
            if (pageHost.isEmpty() || rule.includedDomains.none { isHostOrSubdomain(pageHost, it) }) return false
        }

        if (rule.domainAnchor != null && !isHostOrSubdomain(reqHost, rule.domainAnchor)) {
            return false
        }

        if (rule.pattern.isEmpty()) return true
        return if (rule.pattern.contains('*')) {
            val parts = rule.pattern.split('*').filter { it.isNotEmpty() }
            var idx = 0
            for (part in parts) {
                val found = lowerUrl.indexOf(part, idx)
                if (found < 0) return false
                idx = found + part.length
            }
            true
        } else {
            lowerUrl.contains(rule.pattern)
        }
    }

    private fun isHostOrSubdomain(host: String, domain: String): Boolean {
        return host == domain || host.endsWith(".$domain")
    }

    private fun isSameSite(hostA: String, hostB: String): Boolean {
        val baseA = extractBaseDomain(hostA)
        val baseB = extractBaseDomain(hostB)
        return baseA == baseB
    }

    private fun extractBaseDomain(host: String): String {
        val parts = host.split('.')
        return if (parts.size >= 2) {
            "${parts[parts.size - 2]}.${parts[parts.size - 1]}"
        } else {
            host
        }
    }

    private fun recordBlockedHit(
        tabId: String,
        url: String,
        host: String,
        category: FilterCategory,
        matchedRule: String,
    ) {
        if (category == FilterCategory.TRACKER) {
            trackersCounter.incrementAndGet()
        } else {
            adsCounter.incrementAndGet()
        }

        tabBlockedCounts.getOrPut(tabId) { AtomicLong(0L) }.incrementAndGet()
        val events = tabBlockedEvents.getOrPut(tabId) { CopyOnWriteArrayList() }
        if (events.size < 60) {
            events.add(0, BlockedEvent(url = url, host = host, category = category, matchedRule = matchedRule))
        }
        _tabEventsRevision.value = System.nanoTime()
        emitStatsSnapshot()

        // Persist asynchronously
        scope.launch {
            adBlockDao.upsertStats(
                AdBlockStatsEntity(
                    id = 1,
                    adsBlocked = adsCounter.get(),
                    trackersBlocked = trackersCounter.get(),
                    lastFilterUpdateAt = lastUpdatedCounter.get(),
                )
            )
        }
    }

    fun buildCosmeticCssForHost(pageHost: String): String {
        if (pageHost.isNotBlank() && !isSiteAdBlockEnabled(pageHost)) return ""
        val lowerHost = pageHost.lowercase().trimEnd('.')
        val excludedForHost = mutableSetOf<String>()
        var curr = lowerHost
        while (curr.isNotEmpty()) {
            exceptionCosmeticSelectors[curr]?.let { excludedForHost.addAll(it) }
            val dot = curr.indexOf('.')
            if (dot < 0) break
            curr = curr.substring(dot + 1)
        }

        val selectors = linkedSetOf<String>()
        for (sel in globalCosmeticSelectors) {
            if (sel !in excludedForHost) selectors.add(sel)
        }
        domainCosmeticRules["*"]?.forEach { rule ->
            if (rule.excludedDomains.none { isHostOrSubdomain(lowerHost, it) } && rule.selector !in excludedForHost) {
                selectors.add(rule.selector)
            }
        }
        curr = lowerHost
        while (curr.isNotEmpty()) {
            domainCosmeticRules[curr]?.forEach { rule ->
                if (rule.excludedDomains.none { isHostOrSubdomain(lowerHost, it) } && rule.selector !in excludedForHost) {
                    selectors.add(rule.selector)
                }
            }
            val dot = curr.indexOf('.')
            if (dot < 0) break
            curr = curr.substring(dot + 1)
        }

        if (selectors.isEmpty()) return ""
        return selectors.joinToString(",") + "{display:none!important;visibility:hidden!important;height:0!important;min-height:0!important;}"
    }

    fun buildCosmeticInjectionScript(pageHost: String): String? {
        val css = buildCosmeticCssForHost(pageHost)
        if (css.isEmpty()) return null
        val escaped = css.replace("\\", "\\\\").replace("'", "\\'").replace("\n", "")
        return """
            (function() {
                try {
                    var id = 'mono-cosmetic-shield';
                    var existing = document.getElementById(id);
                    if (!existing) {
                        var style = document.createElement('style');
                        style.id = id;
                        style.type = 'text/css';
                        style.appendChild(document.createTextNode('$escaped'));
                        (document.head || document.documentElement).appendChild(style);
                    }
                } catch(e) {}
            })();
        """.trimIndent()
    }

    suspend fun toggleSubscription(subscription: FilterSubscriptionEntity, enabled: Boolean) {
        adBlockDao.upsertSubscription(subscription.copy(isEnabled = enabled))
        rebuildRules()
    }

    suspend fun addCustomSubscription(name: String, url: String): Result<FilterSubscriptionEntity> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanUrl = url.trim()
            require(cleanUrl.startsWith("http://") || cleanUrl.startsWith("https://")) {
                "Subscription URL must start with http:// or https://"
            }
            val id = "custom_${System.currentTimeMillis()}"
            val lines = downloadFilterLines(cleanUrl)
            File(filterDir, "$id.txt").writeText(lines.joinToString("\n"))
            val validCount = lines.count { EasyListRuleParser.parseLine(it, FilterCategory.AD) != ParsedFilterLine.Ignore }
            val entity = FilterSubscriptionEntity(
                id = id,
                name = name.ifBlank { cleanUrl.substringAfter("://").substringBefore("/") },
                url = cleanUrl,
                category = FilterCategory.AD.name,
                isEnabled = true,
                isBuiltIn = false,
                ruleCount = validCount,
                lastUpdatedAt = System.currentTimeMillis(),
            )
            adBlockDao.upsertSubscription(entity)
            lastUpdatedCounter.set(System.currentTimeMillis())
            persistStats()
            rebuildRules()
            entity
        }
    }

    suspend fun updateAllSubscriptions(): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val subs = adBlockDao.getSubscriptions().filter { it.isEnabled && it.url.startsWith("http") }
            var updatedCount = 0
            for (sub in subs) {
                runCatching {
                    val lines = downloadFilterLines(sub.url)
                    if (lines.isNotEmpty()) {
                        // Cap extremely massive remote lists gently to keep mobile RAM fast
                        val bounded = if (lines.size > 85_000) lines.take(85_000) else lines
                        File(filterDir, "${sub.id}.txt").writeText(bounded.joinToString("\n"))
                        val cat = runCatching { FilterCategory.valueOf(sub.category) }.getOrDefault(FilterCategory.AD)
                        val count = bounded.count { EasyListRuleParser.parseLine(it, cat) != ParsedFilterLine.Ignore }
                        adBlockDao.upsertSubscription(
                            sub.copy(
                                ruleCount = count,
                                lastUpdatedAt = System.currentTimeMillis(),
                            )
                        )
                        updatedCount++
                    }
                }
            }
            val now = System.currentTimeMillis()
            lastUpdatedCounter.set(now)
            persistStats()
            rebuildRules()
            updatedCount
        }
    }

    suspend fun removeCustomSubscription(id: String) {
        File(filterDir, "$id.txt").delete()
        adBlockDao.deleteCustomSubscription(id)
        rebuildRules()
    }

    suspend fun addCustomRule(ruleText: String) {
        val clean = ruleText.trim()
        if (clean.isEmpty()) return
        adBlockDao.upsertCustomRule(CustomFilterRuleEntity(ruleText = clean, isEnabled = true))
        rebuildRules()
    }

    suspend fun toggleCustomRule(rule: CustomFilterRuleEntity, enabled: Boolean) {
        adBlockDao.updateCustomRule(rule.copy(isEnabled = enabled))
        rebuildRules()
    }

    suspend fun deleteCustomRule(id: Long) {
        adBlockDao.deleteCustomRule(id)
        rebuildRules()
    }

    suspend fun restoreDefaultFilters() = withContext(Dispatchers.IO) {
        filterDir.listFiles()?.forEach { it.delete() }
        adBlockDao.deleteAllCustomSubscriptions()
        adBlockDao.clearCustomRules()
        DefaultFilterLists.defaultSubscriptions().forEach { adBlockDao.upsertSubscription(it) }
        val now = System.currentTimeMillis()
        lastUpdatedCounter.set(now)
        persistStats()
        rebuildRules()
    }

    suspend fun resetStats() {
        adsCounter.set(0L)
        trackersCounter.set(0L)
        persistStats()
        emitStatsSnapshot()
    }

    private suspend fun persistStats() {
        adBlockDao.upsertStats(
            AdBlockStatsEntity(
                id = 1,
                adsBlocked = adsCounter.get(),
                trackersBlocked = trackersCounter.get(),
                lastFilterUpdateAt = lastUpdatedCounter.get(),
            )
        )
    }

    private fun downloadFilterLines(url: String): List<String> {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "MonoBrowser/1.0")
            .build()
        httpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) error("HTTP ${response.code}")
            val body = response.body?.string() ?: ""
            return body.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.toList()
        }
    }

    private fun emitStatsSnapshot() {
        _statsFlow.value = AdBlockStatsSnapshot(
            adsBlocked = adsCounter.get(),
            trackersBlocked = trackersCounter.get(),
            lastFilterUpdateAt = lastUpdatedCounter.get(),
            activeNetworkRuleCount = blockedDomains.size + patternRules.size,
            activeCosmeticRuleCount = globalCosmeticSelectors.size + domainCosmeticRules.values.sumOf { it.size },
        )
    }
}
