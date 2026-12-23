package dev.aliarslan.musvedde.ui.settings

import java.text.Normalizer

data class SettingsHit(val category: SettingsCategory, val item: SettingsItem?, val title: String)

data class SearchableSetting(val hit: SettingsHit, val keywords: String)

private const val MIN_TYPO_LENGTH = 4

/** Lowercase without accents, one character for each of [text]'s so that positions stay the same. */
fun foldForSearch(text: String): String = buildString {
    text.forEach { c ->
        append(
            when (c) {
                'ı', 'I', 'İ' -> 'i'
                else -> Normalizer.normalize(c.toString(), Normalizer.Form.NFD).first().lowercaseChar()
            },
        )
    }
}

private fun words(text: String): List<String> = foldForSearch(text).split(Regex("[^\\p{L}\\p{N}]+")).filter { it.isNotEmpty() }

/** Settings matching every word of [query], titles before keywords. Typos count only when nothing matches exactly. */
fun searchSettings(query: String, settings: List<SearchableSetting>): List<SettingsHit> {
    val wanted = words(query)
    if (wanted.isEmpty()) return emptyList()
    fun ranked(rank: (String, SearchableSetting) -> Int?) = settings
        .mapNotNull { setting ->
            val ranks = wanted.map { rank(it, setting) ?: return@mapNotNull null }
            ranks.sum() to setting.hit
        }
        .sortedBy { it.first }
        .map { it.second }
    return ranked(::exactRank).ifEmpty { ranked(::typoRank) }
}

private fun exactRank(word: String, setting: SearchableSetting): Int? {
    val title = foldForSearch(setting.hit.title)
    return when {
        title.startsWith(word) -> 0
        words(title).any { it.startsWith(word) } -> 1
        word in title -> 2
        words(setting.keywords).any { it.startsWith(word) } -> 3
        else -> null
    }
}

private fun typoRank(word: String, setting: SearchableSetting): Int? = when {
    word.length < MIN_TYPO_LENGTH -> null
    words(setting.hit.title).any { nearlyStartsWith(it, word) } -> 0
    words(setting.keywords).any { nearlyStartsWith(it, word) } -> 1
    else -> null
}

private fun nearlyStartsWith(text: String, word: String): Boolean =
    (word.length - 1..word.length + 1).any { oneEditApart(word, text.take(it)) }

private fun oneEditApart(a: String, b: String): Boolean {
    if (kotlin.math.abs(a.length - b.length) > 1) return false
    val start = a.commonPrefixWith(b).length
    val restA = a.drop(start)
    val restB = b.drop(start)
    return when {
        restA.length > restB.length -> restA.drop(1) == restB
        restA.length < restB.length -> restA == restB.drop(1)
        else -> restA.drop(1) == restB.drop(1) ||
            (restA.length >= 2 && restA[0] == restB[1] && restA[1] == restB[0] && restA.drop(2) == restB.drop(2))
    }
}

/** Where [query]'s words are in [title]. */
fun matchedRanges(title: String, query: String): List<IntRange> {
    val folded = foldForSearch(title)
    return words(query).mapNotNull { word ->
        val start = Regex("(?<![\\p{L}\\p{N}])" + Regex.escape(word)).find(folded)?.range?.first ?: folded.indexOf(word)
        if (start >= 0) start until start + word.length else null
    }
}
