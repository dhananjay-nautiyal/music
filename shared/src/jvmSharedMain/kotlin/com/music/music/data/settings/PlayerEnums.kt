package com.music.music.data.settings

/**
 * Stream bitrate ceiling on the YouTube fallback path — MEDIUM, HIGH and
 * LOSSLESS all mean "whatever the best available Opus format is" there; what
 * actually tells them apart is which other sources are allowed to answer
 * *before* YouTube gets asked. That part is [permits], and the rungs read:
 *
 * - [LOSSLESS] — the user's own addons and JioSaavn both asked.
 * - [HIGH] — the addons skipped, JioSaavn asked.
 * - [MEDIUM] and [LOW] — both skipped; YouTube's own Opus ladder is all there
 *   is, capped at [maxKbps].
 *
 * [hourly] is what the ceiling costs in data over an hour of listening, which
 * is the only part of this a user actually cares about on a metered plan.
 */
enum class AudioQuality(
    val maxKbps: Int,
    val label: String,
    val detail: String,
    val hourly: String,
) {
    LOW(64, "Low", "~64 kbps · smallest download", "29 MB/hr"),
    MEDIUM(Int.MAX_VALUE, "Medium", "Best available · ~171 kbps Opus", "77 MB/hr"),
    HIGH(Int.MAX_VALUE, "High", "JioSaavn up to 320kbps, YouTube fallback", "144 MB/hr"),
    LOSSLESS(Int.MAX_VALUE, "Lossless", "Your addons + JioSaavn, bit-exact where available", "300+ MB/hr"),
    ;
}

/** The surface that was last open inside the expanded player. */
enum class LastPlayerScreen {
    MAIN,
    LYRICS,
    QUEUE,
}

/** How the player renders synced lyrics. */
enum class LyricsStyle {
    /** The big Apple-style panel that has always been there. */
    CLASSICAL,
    /** Chat bubbles: one line per bubble, the playing line filled in. */
    IMESSAGE,
    /** Two voices on two sides of the panel, one bubble per line. */
    DUET,
    /** Karaoke-style: words revealed just before they're sung. */
    KARAOKE,
}

/** What the ambient edge glow takes its color from. */
enum class EdgeGlowColorMode {
    /** The current artwork's palette, drifting with each track. */
    ARTWORK,
    /** The theme accent color, steady. */
    ACCENT,
    /** A hue that sweeps with the music. */
    SPECTRUM,
}
