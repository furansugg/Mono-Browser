package com.example.browser.bookmarks

import com.example.browser.storage.BookmarkEntity

object BookmarkHtmlCodec {

    fun exportToHtml(bookmarks: List<BookmarkEntity>): String {
        val sb = StringBuilder()
        sb.appendLine("<!DOCTYPE NETSCAPE-Bookmark-file-1>")
        sb.appendLine("<!-- This is an automatically generated file by Mono Browser. -->")
        sb.appendLine("<META HTTP-EQUIV=\"Content-Type\" CONTENT=\"text/html; charset=UTF-8\">")
        sb.appendLine("<TITLE>Mono Browser Bookmarks</TITLE>")
        sb.appendLine("<H1>Mono Browser Bookmarks</H1>")
        sb.appendLine("<DL><p>")
        for (bm in bookmarks) {
            val addDate = (bm.createdAt / 1000L).coerceAtLeast(0L)
            val escapedUrl = escapeHtml(bm.url)
            val escapedTitle = escapeHtml(bm.title.ifBlank { bm.url })
            sb.appendLine("    <DT><A HREF=\"$escapedUrl\" ADD_DATE=\"$addDate\">$escapedTitle</A>")
        }
        sb.appendLine("</DL><p>")
        return sb.toString()
    }

    fun importFromHtml(html: String): List<BookmarkEntity> {
        val anchorRegex = Regex(
            pattern = "<A\\s+[^>]*HREF=[\"']([^\"']+)[\"'][^>]*>(.*?)</A>",
            options = setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL),
        )
        val result = mutableListOf<BookmarkEntity>()
        val seenUrls = mutableSetOf<String>()
        for (match in anchorRegex.findAll(html)) {
            val url = unescapeHtml(match.groupValues[1].trim())
            if (!url.startsWith("http://", true) && !url.startsWith("https://", true)) continue
            if (!seenUrls.add(url)) continue
            val rawTitle = match.groupValues[2].replace(Regex("<[^>]+>"), "").trim()
            val title = unescapeHtml(rawTitle).ifBlank { url }
            result.add(
                BookmarkEntity(
                    url = url,
                    title = title,
                    folder = "Imported",
                    isShortcut = false,
                )
            )
        }
        return result
    }

    private fun escapeHtml(text: String): String = text
        .replace("&", "&amp;")
        .replace("\"", "&quot;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")

    private fun unescapeHtml(text: String): String = text
        .replace("&quot;", "\"")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&amp;", "&")
}
