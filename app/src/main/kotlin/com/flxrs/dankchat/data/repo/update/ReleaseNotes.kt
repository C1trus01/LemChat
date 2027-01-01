package com.flxrs.dankchat.data.repo.update

// Use the same Markdown file for the GitHub release and the installed app's offline changelog.
private val languageHeading = Regex("""^#{1,3}\s+(Русский|English|RU|EN)$""", RegexOption.IGNORE_CASE)

internal fun releaseNotes(body: String?, language: String): String? {
    if (body.isNullOrBlank()) return null
    val sections = mutableMapOf<String, StringBuilder>()
    var current: StringBuilder? = null
    for (line in body.lineSequence()) {
        val heading = languageHeading.matchEntire(line.trim())?.groupValues?.get(1)
        if (heading == null) {
            current?.appendLine(line)
        } else {
            val key = if (heading.equals("ru", true) || heading.equals("Русский", true)) "ru" else "en"
            current = sections.getOrPut(key) { StringBuilder() }
        }
    }
    // Older releases may have only one language and no headings.
    val text = if (sections.isEmpty()) body else {
        sequenceOf(language, "en", "ru").mapNotNull { sections[it] }.firstOrNull { it.isNotBlank() } ?: return null
    }
    return text.toString().trim().lineSequence().joinToString("\n") { line ->
        when {
            line.startsWith("- ") -> "• " + line.drop(2)
            line.startsWith("#") -> line.trimStart('#', ' ')
            else -> line
        }
    }.ifBlank { null }
}
