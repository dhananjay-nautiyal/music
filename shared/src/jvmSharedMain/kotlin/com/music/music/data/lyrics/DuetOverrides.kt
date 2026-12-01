package com.music.music.data.lyrics

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File

/**
 * The listener's own answer for a track, laid over whatever detection found.
 *
 * Detection guesses from markers and agents; a listener knows. Long-pressing
 * a line in the duet view moves it to the other side, that pick is stored
 * here against the track, and from then on [apply] puts the line where they
 * put it whatever the lyrics say — including moving a line on a song that had
 * no singer data at all, which is how a song detection couldn't split becomes
 * splittable by hand.
 *
 * One small JSON file in the same directory as [LyricsCache]'s own, keyed by
 * track, line index → side (0 left, 1 right). Index rather than stamp because
 * the lines this is asked about come from the same cached answer the pick was
 * made on; a different provider's lyrics are a different set of lines and its
 * own detection is the better guess for them anyway.
 */
object DuetOverrides {

    private val state = MutableStateFlow(emptyMap<String, Map<Int, Int>>())

    /** Every track that has at least one manual pick, as line index → side. */
    val overrides: StateFlow<Map<String, Map<Int, Int>>> = state

    /** Set once at startup, beside the lyrics cache; null keeps every pick in memory only. */
    var directory: File? = null
        set(value) {
            field = value
            val file = value ?: return
            runCatching {
                if (!file.isFile) return@runCatching
                state.value = json.decodeFromString(Store.serializer(), file.readText()).sides
            }
        }

    /** The side the listener chose for one line, or null when they never chose. */
    fun sideFor(trackKey: String, index: Int): Int? = state.value[trackKey]?.get(index)

    /** Whether [trackKey] has any pick to undo — what "Reset singers" is for. */
    fun hasOverrides(trackKey: String): Boolean = trackKey in state.value

    /**
     * [lines] with every manually-chosen side applied over the detected one.
     * Untouched lines keep their detection — the override is per line, not a
     * mode the whole track falls into.
     */
    fun apply(lines: List<LyricLine>, trackKey: String): List<LyricLine> {
        val picks = state.value[trackKey] ?: return lines
        return lines.mapIndexed { index, line ->
            val side = picks[index] ?: return@mapIndexed line
            line.copy(alignment = if (side == 1) LyricAlignment.End else LyricAlignment.Start)
        }
    }

    /** Puts line [index] of [trackKey] on side [side], and writes the store. */
    fun set(trackKey: String, index: Int, side: Int) {
        val current = state.value
        val track = current[trackKey].orEmpty() + (index to side)
        state.value = current + (trackKey to track)
        persist()
    }

    /** Forgets every manual pick on [trackKey]; detection speaks for it again. */
    fun reset(trackKey: String) {
        if (trackKey !in state.value) return
        state.value = state.value - trackKey
        persist()
    }

    /** In-memory only, so a test can start from a clean store. */
    internal fun clearForTest() {
        state.value = emptyMap()
    }

    private fun persist() {
        val target = directory ?: return
        val snapshot = state.value
        scope.launch {
            runCatching {
                if (!target.isDirectory && !target.mkdirs()) return@runCatching
                val body = json.encodeToString(Store.serializer(), snapshot.toStore())
                // Written beside and moved into place, so a crash mid-write
                // can't leave half a JSON behind to fail every read after it.
                val temporary = File(target, "$FILE.tmp")
                temporary.writeText(body)
                if (!temporary.renameTo(File(target, FILE))) {
                    temporary.copyTo(File(target, FILE), overwrite = true)
                    temporary.delete()
                }
            }
        }
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val json = Json { ignoreUnknownKeys = true }

    private const val FILE = "duet_overrides.json"

    /**
     * The shape on disk: sides are keyed by their line index as text, because
     * that is how [Json] writes a map key it wasn't told is anything else.
     */
    @Serializable
    private data class Store(val tracks: Map<String, Map<String, Int>> = emptyMap())

    private fun Map<String, Map<Int, Int>>.toStore() = Store(
        mapValues { (_, sides) -> sides.mapKeys { (index, _) -> index.toString() } },
    )

    private val Store.sides: Map<String, Map<Int, Int>>
        get() = tracks.mapValues { (_, sides) ->
            sides.mapNotNull { (index, side) -> index.toIntOrNull()?.let { it to side } }.toMap()
        }
}
