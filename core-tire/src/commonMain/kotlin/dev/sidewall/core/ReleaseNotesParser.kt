package dev.sidewall.core

/**
 * A single version's human-friendly release notes parsed from `CHANGELOG.md`.
 */
data class ReleaseNoteEntry(
    val version: String,
    val date: String? = null,
    val highlights: List<String>
)

/**
 * Pure KMP parser for `CHANGELOG.md` so both Android and iOS can render human-friendly
 * release notes inside Settings -> About -> What's New.
 */
object ReleaseNotesParser {

    private val headingSeparators = listOf(" — ", " – ", " - ")

    fun parse(markdown: String): List<ReleaseNoteEntry> {
        if (markdown.isBlank()) return emptyList()

        val entries = mutableListOf<ReleaseNoteEntry>()
        var currentVersion: String? = null
        var currentDate: String? = null
        val currentBullets = mutableListOf<String>()

        fun flush() {
            val version = currentVersion ?: return
            if (currentBullets.isNotEmpty()) {
                entries.add(
                    ReleaseNoteEntry(
                        version = version,
                        date = currentDate,
                        highlights = currentBullets.toList()
                    )
                )
            }
            currentVersion = null
            currentDate = null
            currentBullets.clear()
        }

        for (rawLine in markdown.lines()) {
            val line = rawLine.trim()
            if (line.startsWith("## ")) {
                flush()
                val header = line.removePrefix("## ").trim()
                val split = splitHeader(header)
                currentVersion = split.first
                currentDate = split.second
            } else if (currentVersion != null && (line.startsWith("- ") || line.startsWith("* "))) {
                val clean = stripInlineMarkdown(line.substring(2).trim())
                if (clean.isNotEmpty()) {
                    currentBullets.add(clean)
                }
            }
        }
        flush()
        return entries
    }

    fun findForVersion(entries: List<ReleaseNoteEntry>, versionName: String): ReleaseNoteEntry? {
        val target = normalizeVersion(versionName)
        if (target.isEmpty()) return null
        return entries.firstOrNull { normalizeVersion(it.version) == target }
    }

    private fun normalizeVersion(raw: String): String =
        raw.trim().lowercase().removePrefix("v")

    private fun splitHeader(header: String): Pair<String, String?> {
        for (sep in headingSeparators) {
            val idx = header.indexOf(sep)
            if (idx > 0) {
                val version = header.substring(0, idx).trim()
                val date = header.substring(idx + sep.length).trim().ifEmpty { null }
                return version to date
            }
        }
        return header to null
    }

    private fun stripInlineMarkdown(text: String): String =
        text.replace("**", "").replace("`", "")
}
