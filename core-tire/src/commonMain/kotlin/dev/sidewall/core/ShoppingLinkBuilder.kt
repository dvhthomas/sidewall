package dev.sidewall.core

/**
 * Pure-Kotlin builder for external store search links opened in the user's browser.
 *
 * Defaults to a plain, non-tracking search link when no store template is configured.
 * Supports any HTTPS store or bike-shop affiliate template containing `{query}`
 * (for example AvantLink, Impact, REI, or Jenson USA), while keeping the app 100% offline.
 */
data class ShoppingLink(
    val buttonLabel: String,
    val url: String,
    val isAffiliate: Boolean
)

object ShoppingLinkBuilder {

    private const val DEFAULT_SEARCH_TEMPLATE = "https://www.google.com/search?tbm=shop&q={query}"
    private const val QUERY_PLACEHOLDER = "{query}"
    private const val HEX_DIGITS = "0123456789ABCDEF"

    fun build(
        query: String,
        storeName: String = "",
        urlTemplate: String = "",
        isAffiliate: Boolean = false
    ): ShoppingLink {
        val cleanQuery = query.trim().ifBlank { "bike inner tube" }
        val encoded = percentEncode(cleanQuery)

        val trimmedTemplate = urlTemplate.trim()
        val validCustomTemplate = trimmedTemplate.startsWith("https://") &&
            trimmedTemplate.contains(QUERY_PLACEHOLDER) &&
            !trimmedTemplate.any { it.isWhitespace() }

        return if (validCustomTemplate) {
            val cleanStore = storeName.trim()
            val label = if (cleanStore.isNotEmpty()) "Search on $cleanStore" else "Search Online"
            ShoppingLink(
                buttonLabel = label,
                url = trimmedTemplate.replace(QUERY_PLACEHOLDER, encoded),
                isAffiliate = isAffiliate
            )
        } else {
            ShoppingLink(
                buttonLabel = "Search Online",
                url = DEFAULT_SEARCH_TEMPLATE.replace(QUERY_PLACEHOLDER, encoded),
                isAffiliate = false
            )
        }
    }

    internal fun percentEncode(input: String): String {
        val bytes = input.encodeToByteArray()
        val sb = StringBuilder(bytes.size * 2)
        for (b in bytes) {
            val code = b.toInt() and 0xFF
            when {
                code in 'a'.code..'z'.code ||
                    code in 'A'.code..'Z'.code ||
                    code in '0'.code..'9'.code ||
                    code == '-'.code || code == '_'.code || code == '.'.code || code == '~'.code -> {
                    sb.append(code.toChar())
                }
                code == ' '.code -> sb.append('+')
                else -> {
                    sb.append('%')
                    sb.append(HEX_DIGITS[(code shr 4) and 0x0F])
                    sb.append(HEX_DIGITS[code and 0x0F])
                }
            }
        }
        return sb.toString()
    }
}
