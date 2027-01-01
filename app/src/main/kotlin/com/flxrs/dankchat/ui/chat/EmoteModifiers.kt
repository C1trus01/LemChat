package com.flxrs.dankchat.ui.chat

import com.flxrs.dankchat.data.twitch.emote.ChatMessageEmoteType
import com.flxrs.dankchat.data.twitch.emote.EmoteEffect
import com.flxrs.dankchat.preferences.chat.ModifierSettings
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import kotlinx.collections.immutable.toImmutableSet

// Chat emote positions store an exclusive end in IntRange.last. Keep the original
// message and all other offsets intact (links, mentions, copies and replies).
internal fun List<EmoteUi>.withModifiers(text: String, options: ModifierSettings, animate: Boolean): ImmutableList<EmoteUi> {
    val prefixes = options.bttv && '!' in text
    val suffixes = options.ffz && "ffz" in text
    if (isEmpty() || (!prefixes && !suffixes)) return toImmutableList()
    // Global modifier icons remain ordinary clickable emotes unless a base consumes them.
    // Channel emotes sharing a code still take precedence over the modifier.
    val (icons, bases) = partition { emote ->
        when (emote.emotes.firstOrNull()?.type) {
            ChatMessageEmoteType.GlobalBTTVEmote -> EmoteEffect.byCode[emote.code]?.prefix == true
            is ChatMessageEmoteType.GlobalFFZEmote -> EmoteEffect.byCode[emote.code]?.prefix == false
            else -> false
        }
    }
    if (bases.isEmpty()) return toImmutableList()
    // Zero-width layers are grouped with the preceding token before effects are parsed.
    // When that token becomes an effect, only its icon should disappear.
    val stackedIcons = icons.filter { it.emotes.size > 1 }.sortedBy { it.position.first }
    val ordered = bases.sortedBy { it.position.first }
    val consumed = mutableSetOf<Int>()
    val result = ArrayList<EmoteUi>(size)
    for ((index, emote) in ordered.withIndex()) {
        var start = emote.position.first
        var end = emote.position.last
        if (emote.cheerAmount != null || start !in text.indices || end !in start..text.length) {
            result.add(emote)
            continue
        }
        val effects = mutableSetOf<EmoteEffect>()
        val previous = result.lastOrNull()?.position?.last ?: 0
        val next = ordered.getOrNull(index + 1)?.position?.first ?: text.length
        while (prefixes && start >= 3 && text[start - 1] == ' ' && text[start - 2] == '!') {
            val left = start - 3
            if (left < previous || (left > 0 && !text[left - 1].isWhitespace())) break
            val effect = EmoteEffect.byCode[text.substring(left, start - 1)] ?: break
            effects.add(effect)
            consumed.add(left)
            start = left
        }
        while (suffixes && text.startsWith(" ffz", end)) {
            val right = text.indexOfFirstSpace(end + 1)
            if (right > next) break
            val effect = EmoteEffect.byCode[text.substring(end + 1, right)] ?: break
            effects.add(effect)
            consumed.add(end + 1)
            end = right
        }
        if (effects.isEmpty()) {
            result.add(emote)
        } else {
            if (EmoteEffect.Join in effects && result.isNotEmpty() && previous + 1 == start && text[previous] == ' ') {
                result[result.lastIndex] = result.last().copy(joinNext = true)
            }
            val layers = if (stackedIcons.isEmpty()) emptyList() else stackedIcons.asSequence()
                .filter { it.position.first in start until end }
                .flatMap { it.emotes.drop(1) }
                .filter { it.isOverlayEmote }
                .toList()
            result.add(emote.copy(
                emotes = if (layers.isEmpty()) emote.emotes else (emote.emotes + layers).toImmutableList(),
                urls = if (layers.isEmpty()) emote.urls else (emote.urls + layers.map { it.url }).toImmutableList(),
                isAnimated = emote.isAnimated || layers.isNotEmpty(),
                position = start..end,
                effects = effects.toImmutableSet(),
                animateEffects = animate && options.animated && effects.any { it.animated },
            ))
        }
    }
    if (icons.isNotEmpty()) {
        icons.filterTo(result) { it.position.first !in consumed }
        result.sortBy { it.position.first }
    }
    return result.toImmutableList()
}

private fun String.indexOfFirstSpace(start: Int): Int {
    var i = start
    while (i < length && !this[i].isWhitespace()) i++
    return i
}
