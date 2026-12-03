package com.music.music.data.lyrics

/**
 * Line-start singer markers in hand-written LRC, and the side each one means:
 *
 * ```
 * M: I keep the light on
 * F: I know you do
 * [Singer A] Hello, hello
 * (Female) Is anybody out there?
 * ```
 *
 * This is the plain/enhanced-LRC answer to what `ttm:agent` says outright in
 * TTML: which of the two voices sings the line. The marker is stripped from
 * the text — it is metadata wearing the costume of a lyric, and drawing "M:"
 * on screen is the bug this exists to stop.
 *
 * ## Why a whole song, not a line
 *
 * `A:` is a plausible start to a lyric that has nothing to do with singers
 * ("A: look at the state of it"), so a line on its own proves nothing. What
 * a real duet's markers prove is that *both sides are named*: at least one
 * line starting with a marker for voice 0 (A, M, Male) and one for voice 1
 * (B, F, Female). Only then does anything get stripped or moved — a song with
 * a stray "A:" and no partner leaves every line exactly as written, which is
 * also why a single-voice song labelled "M:" all the way down stays untouched:
 * there is no second side to lay out.
 *
 * Applied once per answer in [LyricsRepository.result], after the
 * background-vocal split so a bracketed answer under a marked lead keeps its
 * own text.
 */
object SingerPrefixes {

    /** `M:` / `F:` / `A:` / `B:` — the marker only counts with whitespace behind it. */
    private val COLON = Regex("""^(M|F|A|B):[ \t]+""", RegexOption.IGNORE_CASE)

    /** `[Singer A]` / `[Singer B]` — the bracket is the marker, so the space after is optional. */
    private val BRACKET = Regex("""^\[(Singer [AB])][ \t]*""", RegexOption.IGNORE_CASE)

    /** `(Male)` / `(Female)` — likewise parenthesised. */
    private val PAREN = Regex("""^\((Male|Female)\)[ \t]*""", RegexOption.IGNORE_CASE)

    /** A marker found at the start of a line: the exact text to strip, and whose line it makes it. */
    private data class Found(val prefix: String, val speaker: Int)

    private fun markerIn(text: String): Found? {
        COLON.find(text)?.let { match ->
            return Found(match.value, speakerOf(match.groupValues[1]))
        }
        BRACKET.find(text)?.let { match ->
            return Found(match.value, speakerOf(match.groupValues[1]))
        }
        PAREN.find(text)?.let { match ->
            return Found(match.value, speakerOf(match.groupValues[1]))
        }
        return null
    }

    /** `A`, `M` and `Male` for the left, `B`, `F` and `Female` for the right. */
    private fun speakerOf(named: String): Int = when (named.uppercase()) {
        "B", "F", "FEMALE", "SINGER B" -> 1
        else -> 0
    }

    /**
     * This song's lines with every line-start marker taken off and the side it
     * named written into [LyricLine.alignment] — returned untouched unless the
     * song names both sides (see the class note).
     */
    fun List<LyricLine>.withSingerPrefixes(): List<LyricLine> {
        if (size < 2) return this
        val found = map { line -> line.text.takeIf(String::isNotBlank)?.let(::markerIn) }
        val speakers = found.filterNotNull().map(Found::speaker).toSet()
        if (speakers != setOf(0, 1)) return this
        return mapIndexed { index, line ->
            val marker = found[index] ?: return@mapIndexed line
            line.withoutPrefix(marker)
        }
    }

    private fun LyricLine.withoutPrefix(marker: Found): LyricLine {
        if (!text.startsWith(marker.prefix)) return this
        val lead = text.removePrefix(marker.prefix)
        if (lead.isBlank()) return this
        val alignment = if (marker.speaker == 1) LyricAlignment.End else LyricAlignment.Start
        // The words are only touched when they are what the marker sits in:
        // parsers that build [text] from the words always put it there, one
        // that left it in untimed text does not — and stripping it out of the
        // text alone then lines the words up on their own, which is what
        // [LyricLine.wordSpans] would do anyway.
        val joined = words.joinToString(" ") { it.text }
        val stripped = when {
            words.isEmpty() -> emptyList()
            joined.startsWith(marker.prefix) ->
                stripWords(words, marker.prefix.length) ?: words
            else -> words
        }
        return copy(
            text = lead,
            words = stripped,
            alignment = alignment,
        )
    }

    /** Drops the first [chars] worth of the words' text, or null when they don't cover it cleanly. */
    private fun stripWords(words: List<LyricWord>, chars: Int): List<LyricWord>? {
        var remaining = chars
        val kept = ArrayList<LyricWord>(words.size)
        for (word in words) {
            if (remaining <= 0) {
                kept += word
                continue
            }
            when {
                // Fully covered, and the space joining it to the next word is
                // covered too — anything other than that space means the prefix
                // ran through a word boundary that wasn't one.
                word.text.length < remaining -> {
                    remaining -= word.text.length + 1
                    if (remaining < 0) return null
                }
                word.text.length == remaining -> remaining = 0
                else -> {
                    kept += word.dropFirst(remaining) ?: return null
                    remaining = 0
                }
            }
        }
        return if (remaining == 0) kept else null
    }

    /** This word without its first [count] characters, syllables moved to cover what's left. */
    private fun LyricWord.dropFirst(count: Int): LyricWord? {
        val rest = text.drop(count)
        if (rest.isBlank()) return null
        val moved = syllables.mapNotNull { syllable ->
            val start = (syllable.startChar - count).coerceIn(0, rest.length)
            val end = (syllable.endChar - count).coerceIn(0, rest.length)
            syllable.copy(startChar = start, endChar = end)
                .takeIf { it.endChar > it.startChar }
        }
        return copy(text = rest, syllables = LyricSyllable.normalized(moved, rest.length))
    }
}
