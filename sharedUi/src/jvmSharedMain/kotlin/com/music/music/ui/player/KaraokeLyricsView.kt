package com.music.music.ui.player

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.music.music.data.lyrics.LyricLine
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first

/**
 * Karaoke-style lyrics: words revealed just before they're sung, like a
 * real karaoke machine. Lines ahead remain hidden with a subtle preview,
 * active line reveals words incrementally, past lines fade but stay visible.
 *
 * The reveal timing uses syllable data when available (like CLASSICAL),
 * falling back to word-level timing when syllables aren't present.
 */
@Composable
internal fun KaraokeLyricsView(
    lines: List<LyricLine>,
    /** Romanized or translated copies of [lines], drawn small under each line. */
    subLines: List<LyricLine>? = null,
    trackKey: String,
    playhead: LyricPlayhead,
    /** Whether a lookup for this track is still in flight. */
    looking: Boolean,
    isPlaying: Boolean,
    /** False while the panel is retained offscreen solely as a warm layout. */
    active: Boolean = true,
    onSeekToLine: (Long) -> Unit,
    /** Portrait-only: whether the transport controls are currently hidden. */
    controlsOpen: Boolean = true,
    onRevealControls: () -> Unit = {},
    /** Reports whether the lyric list is mid-scroll. */
    onScrollingChange: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val clock = rememberLyricClock(trackKey, playhead, isPlaying && active)
    val listState = rememberLazyListState()
    val isSynced = remember(lines) { lines.any { it.timeMs > 0L } }

    // The last line that has started, skipping instrumental gaps.
    val activeIndex by remember(lines, isSynced) {
        derivedStateOf {
            if (!isSynced) -1
            else activeLyricRows(lines, clock.longValue).firstOrNull()?.let { focus ->
                var i = focus
                while (i >= 0 && lines[i].isGap) i--
                i.takeIf { it >= 0 } ?: -1
            } ?: -1
        }
    }

    var placed by remember(trackKey) { mutableStateOf(false) }
    var browsing by remember(trackKey) { mutableStateOf(false) }

    // A user's drag suspends auto-scroll; three seconds of stillness hands control back.
    val browseWatcher = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.UserInput) browsing = true
                return Offset.Zero
            }
        }
    }

    LaunchedEffect(browsing) {
        if (browsing) {
            delay(3_000)
            browsing = false
        }
    }

    LaunchedEffect(activeIndex, browsing, active) {
        if (active && isSynced && !browsing && activeIndex >= 0) {
            snapshotFlow { listState.layoutInfo.viewportSize.height }.first { it > 0 }
            if (!placed) {
                listState.scrollToItem(activeIndex)
                placed = true
            } else {
                listState.animateScrollToItem(activeIndex)
            }
        }
    }

    LaunchedEffect(listState) {
        snapshotFlow { listState.isScrollInProgress }.collect(onScrollingChange)
    }

    if (lines.isEmpty()) {
        LyricsEmptyState(modifier, controlsOpen, onRevealControls, looking)
        return
    }

    var viewportPx by remember { mutableIntStateOf(0) }

    LazyColumn(
        state = listState,
        modifier = modifier
            .bleedHorizontally(PLAYER_GUTTER)
            .nestedScroll(browseWatcher)
            .revealLyricsControlsOnTap(!controlsOpen, onRevealControls)
            .fadingEdges()
            .onSizeChanged { viewportPx = it.height },
        contentPadding = PaddingValues(
            start = PLAYER_GUTTER,
            end = PLAYER_GUTTER,
            top = viewportPx.toDp() * 0.4f,
            bottom = viewportPx.toDp() * 0.4f,
        ),
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        itemsIndexed(lines, key = { i, _ -> "$trackKey-$i" }) { index, line ->
            val subLine = subLines?.getOrNull(index)
            KaraokeLyricLine(
                line = line,
                subLine = subLine,
                isActive = index == activeIndex,
                isPast = index < activeIndex,
                isFuture = index > activeIndex,
                clock = clock.longValue,
                onClick = { onSeekToLine(line.timeMs) },
            )
        }
    }
}

@Composable
private fun KaraokeLyricLine(
    line: LyricLine,
    subLine: LyricLine?,
    isActive: Boolean,
    isPast: Boolean,
    isFuture: Boolean,
    clock: Long,
    onClick: () -> Unit,
) {
    val revealProgress = remember { Animatable(0f) }

    // Compute word reveal progress for active line
    LaunchedEffect(isActive, line, clock) {
        if (isActive && line.words.isNotEmpty()) {
            val elapsed = clock - line.timeMs
            val duration = line.words.last().endMs - line.timeMs
            if (duration > 0) {
                val target = (elapsed.toFloat() / duration).coerceIn(0f, 1f)
                revealProgress.animateTo(target, tween(100, easing = LinearEasing))
            }
        } else if (!isActive) {
            revealProgress.snapTo(if (isPast) 1f else 0f)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Main lyric line
        Text(
            text = if (isActive) {
                buildKaraokeAnnotatedString(line, revealProgress.value)
            } else {
                AnnotatedString(line.text)
            },
            style = TextStyle(
                fontSize = when {
                    isActive -> 32.sp
                    isPast -> 26.sp
                    else -> 24.sp
                },
                fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal,
                color = when {
                    isActive -> MaterialTheme.colorScheme.onSurface
                    isPast -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                    else -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f)
                },
                textAlign = TextAlign.Center,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .alpha(if (isFuture) 0.3f else 1f)
                .padding(horizontal = 16.dp),
        )

        // Sub-line (translation/romanization)
        if (subLine != null && subLine.text.isNotBlank()) {
            Text(
                text = subLine.text,
                style = TextStyle(
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
                    textAlign = TextAlign.Center,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
            )
        }
    }
}

/**
 * Builds an AnnotatedString where words are revealed progressively based on
 * timing. Words not yet reached are dimmed or hidden.
 */
private fun buildKaraokeAnnotatedString(line: LyricLine, progress: Float): AnnotatedString {
    if (line.words.isEmpty()) return AnnotatedString(line.text)

    val duration = line.words.last().endMs - line.timeMs
    if (duration <= 0) return AnnotatedString(line.text)

    return buildAnnotatedString {
        line.words.forEachIndexed { wordIndex, word ->
            val wordStart = word.startMs - line.timeMs
            val wordProgress = if (duration > 0) wordStart.toFloat() / duration else 0f

            val isRevealed = progress >= wordProgress
            val alpha = if (isRevealed) 1f else 0.2f

            pushStyle(SpanStyle(color = Color.White.copy(alpha = alpha)))
            append(word.text)
            pop()

            // Add space between words (except last)
            if (wordIndex < line.words.size - 1) {
                append(" ")
            }
        }
    }
}

@Composable
private fun Int.toDp() = with(LocalDensity.current) { this@toDp.toDp() }
