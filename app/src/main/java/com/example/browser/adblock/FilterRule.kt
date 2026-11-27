package com.example.browser.adblock

enum class FilterCategory {
    AD,
    TRACKER,
    MALVERTISING,
}

enum class ResourceType {
    MAIN_FRAME,
    SUBDOCUMENT,
    SCRIPT,
    IMAGE,
    STYLESHEET,
    XHR,
    MEDIA,
    OTHER,
}

data class NetworkFilterRule(
    val rawRule: String,
    val isException: Boolean,
    val domainAnchor: String?,
    val pattern: String,
    val category: FilterCategory,
    val thirdPartyOnly: Boolean = false,
    val firstPartyOnly: Boolean = false,
    val resourceTypes: Set<ResourceType> = emptySet(),
    val includedDomains: Set<String> = emptySet(),
    val excludedDomains: Set<String> = emptySet(),
)

data class CosmeticRule(
    val selector: String,
    val domains: Set<String>,
    val excludedDomains: Set<String>,
    val isException: Boolean = false,
)

sealed interface ParsedFilterLine {
    data class Network(val rule: NetworkFilterRule) : ParsedFilterLine
    data class Cosmetic(val rule: CosmeticRule) : ParsedFilterLine
    data object Ignore : ParsedFilterLine
}

object EasyListRuleParser {

    fun parseLine(rawLine: String, defaultCategory: FilterCategory): ParsedFilterLine {
        val line = rawLine.trim()
        if (line.isEmpty() || line.startsWith("!") || line.startsWith("[")) {
            return ParsedFilterLine.Ignore
        }

        // Cosmetic exception rule: domain#@#selector
        val exceptionCosmeticIdx = line.indexOf("#@#")
        if (exceptionCosmeticIdx >= 0) {
            val domainsRaw = line.substring(0, exceptionCosmeticIdx)
            val selector = line.substring(exceptionCosmeticIdx + 3).trim()
            if (selector.isEmpty()) return ParsedFilterLine.Ignore
            val (inc, exc) = parseDomainList(domainsRaw)
            return ParsedFilterLine.Cosmetic(
                CosmeticRule(
                    selector = selector,
                    domains = inc,
                    excludedDomains = exc,
                    isException = true,
                )
            )
        }

        // Cosmetic hiding rule: ##selector or domain1,domain2##selector
        val cosmeticIdx = line.indexOf("##")
        if (cosmeticIdx >= 0) {
            val domainsRaw = line.substring(0, cosmeticIdx)
            val selector = line.substring(cosmeticIdx + 2).trim()
            // Skip extended procedural selectors (:has, :-abp-) not valid in standard CSS querySelectorAll
            if (selector.isEmpty() || selector.contains(":-abp-") || selector.contains(":xpath(")) {
                return ParsedFilterLine.Ignore
            }
            val (inc, exc) = parseDomainList(domainsRaw)
            return ParsedFilterLine.Cosmetic(
                CosmeticRule(
                    selector = selector,
                    domains = inc,
                    excludedDomains = exc,
                    isException = false,
                )
            )
        }

        // Skip unsupported scriptlet/HTML rules
        if (line.contains("#%#") || line.contains("#$#") || line.contains("$$")) {
            return ParsedFilterLine.Ignore
        }

        val isException = line.startsWith("@@")
        var body = if (isException) line.substring(2) else line

        var thirdPartyOnly = false
        var firstPartyOnly = false
        val types = mutableSetOf<ResourceType>()
        var incDomains = emptySet<String>()
        var excDomains = emptySet<String>()

        val optionIdx = body.lastIndexOf('$')
        if (optionIdx > 0) {
            val optionsRaw = body.substring(optionIdx + 1)
            body = body.substring(0, optionIdx)
            val options = optionsRaw.split(',')
            for (optRaw in options) {
                val opt = optRaw.trim().lowercase()
                when {
                    opt == "third-party" || opt == "3p" -> thirdPartyOnly = true
                    opt == "~third-party" || opt == "1p" || opt == "first-party" -> firstPartyOnly = true
                    opt == "script" -> types.add(ResourceType.SCRIPT)
                    opt == "image" -> types.add(ResourceType.IMAGE)
                    opt == "stylesheet" -> types.add(ResourceType.STYLESHEET)
                    opt == "xmlhttprequest" || opt == "xhr" -> types.add(ResourceType.XHR)
                    opt == "subdocument" -> types.add(ResourceType.SUBDOCUMENT)
                    opt == "media" -> types.add(ResourceType.MEDIA)
                    opt == "popup" -> types.add(ResourceType.MAIN_FRAME)
                    opt.startsWith("domain=") -> {
                        val (i, e) = parseDomainList(opt.removePrefix("domain="), separator = '|')
                        incDomains = i
                        excDomains = e
                    }
                }
            }
        }

        // Ignore regex rules for fast deterministic matching
        if (body.startsWith("/") && body.endsWith("/") && body.length > 2) {
            return ParsedFilterLine.Ignore
        }

        val cleanPattern = body.trim()
        if (cleanPattern.isEmpty()) return ParsedFilterLine.Ignore

        var domainAnchor: String? = null
        var pathPattern = cleanPattern

        if (cleanPattern.startsWith("||")) {
            val withoutAnchor = cleanPattern.removePrefix("||")
            val sepIdx = withoutAnchor.indexOfAny(charArrayOf('^', '/', '*', '?'))
            if (sepIdx > 0) {
                val candidate = withoutAnchor.substring(0, sepIdx).lowercase()
                if (candidate.contains('.') && !candidate.contains(' ')) {
                    domainAnchor = candidate
                    val rest = withoutAnchor.substring(sepIdx)
                    pathPattern = if (rest == "^" || rest == "^*") "" else rest.trimStart('^')
                }
            } else if (withoutAnchor.contains('.') && !withoutAnchor.contains('*')) {
                domainAnchor = withoutAnchor.lowercase()
                pathPattern = ""
            }
        }

        val category = inferCategory(cleanPattern, defaultCategory)

        return ParsedFilterLine.Network(
            NetworkFilterRule(
                rawRule = line,
                isException = isException,
                domainAnchor = domainAnchor,
                pattern = pathPattern.lowercase(),
                category = category,
                thirdPartyOnly = thirdPartyOnly,
                firstPartyOnly = firstPartyOnly,
                resourceTypes = types,
                includedDomains = incDomains,
                excludedDomains = excDomains,
            )
        )
    }

    private fun parseDomainList(raw: String, separator: Char = ','): Pair<Set<String>, Set<String>> {
        if (raw.isBlank()) return emptySet<String>() to emptySet()
        val included = mutableSetOf<String>()
        val excluded = mutableSetOf<String>()
        for (part in raw.split(separator)) {
            val trimmed = part.trim().lowercase()
            if (trimmed.isEmpty()) continue
            if (trimmed.startsWith("~")) {
                excluded.add(trimmed.removePrefix("~"))
            } else {
                included.add(trimmed)
            }
        }
        return included to excluded
    }

    private fun inferCategory(pattern: String, defaultCategory: FilterCategory): FilterCategory {
        val lower = pattern.lowercase()
        return when {
            lower.contains("analytics") ||
                lower.contains("telemetry") ||
                lower.contains("tracker") ||
                lower.contains("tracking") ||
                lower.contains("beacon") ||
                lower.contains("pixel") ||
                lower.contains("segment.") ||
                lower.contains("mixpanel") ||
                lower.contains("amplitude") ||
                lower.contains("hotjar") ||
                lower.contains("clarity.ms") ||
                lower.contains("scorecardresearch") ||
                lower.contains("omtrdc") ||
                lower.contains("chartbeat") ||
                lower.contains("quantserve") ||
                lower.contains("matomo") -> FilterCategory.TRACKER

            lower.contains("malware") ||
                lower.contains("phish") ||
                lower.contains("cryptominer") ||
                lower.contains("coinhive") -> FilterCategory.MALVERTISING

            else -> defaultCategory
        }
    }
}
