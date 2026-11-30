package com.music.music.ui.player

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.music.music.data.lyrics.DuetOverrides
import com.music.music.data.lyrics.LyricLine
import com.music.music.data.lyrics.hasSingerData
import com.music.music.sharedui.resources.Res
import com.music.music.sharedui.resources.lyrics_style_duet
import com.music.music.sharedui.resources.move_to_left
import com.music.music.sharedui.resources.move_to_right
import com.music.music.sharedui.resources.no_lyrics_for_track
import com.music.music.sharedui.resources.no_singer_info
import com.music.music.sharedui.resources.reset_singers
import com.music.music.sharedui.resources.singer_a
import com.music.music.sharedui.resources.singer_b
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import org.jetbrains.compose.resources.stringResource

/**
 * Duet lyrics: two voices, two sides of the panel.
 *
 * Line sung by the first voice sits left as a neutral glass bubble, the
 * second voice's sit right tinted with the accent, and the voice is named —
 * "Singer A" / "Singer B" — only where it changes, so the stack reads as a
 * conversation rather than a label per line. The answering vocal hangs under
 * the line it answers, smaller and dimmer, on the same side.
 *
 * Which side each line is on comes from [DuetOverrides.apply]: whatever the
 * markers and agents said, a side the listener moved by long-pressing a line
 * is the side it draws on. A song with no singer data at all draws every line
 * on one side and says so in a chip, rather than inventing a second singer —
 * until somebody moves a line by hand, which is the point of the menu.
 *
 * The contract matches [LyricsPanel] and [IMessageLyricsView] where they
 * overlap — same playhead, same seek-on-tap, same empty/looking states — so
 * the player can swap between styles on the same inputs.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun DuetLyricsView(
    lines: List<LyricLine>,
    /** Romanized or translated copies of [lines], drawn small under each bubble. */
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
    /** Reports whether the lyric list is mid-scroll, as [LyricsPanel] does. */
    onScrollingChange: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val clock = rememberLyricClock(trackKey, playhead, isPlaying && active)
    val listState = rememberLazyListState()

    // The listener's own picks over whatever detection found — the same list
    // [DuetOverrides] just applied, observed so a move redraws the panel.
    val picked by DuetOverrides.overrides.collectAsStateWithLifecycle()
    val shown = remember(lines, trackKey, picked) { DuetOverrides.apply(lines, trackKey) }
    // A song nobody split sits entirely on one side; it draws as one lane and
    // says why, instead of a second lane nothing is sung in.
    val duet = remember(shown) { shown.hasSingerData }
    val singerLabels by PlayerSettings.singerLabels.collectAsStateWithLifecycle()
    // The chip is a list item above the lyrics, so every scroll target below
    // has to know about it.
    val hintRows = if (duet) 0 else 1

    val isSynced = remember(shown) { shown.any { it.timeMs > 0L } }

    // The last line that has started, skipping instrumental gaps, so the
    // bubble stays on the last thing actually sung through a break.
    val activeIndex by remember(shown, isSynced) {
        derivedStateOf {
            if (!isSynced) -1
            else activeLyricRows(shown, clock.longValue).firstOrNull()?.let { focus ->
                var i = focus
                while (i >= 0 && shown[i].isGap) i--
                i.takeIf { it >= 0 } ?: -1
            } ?: -1
        }
    }

    var placed by remember(trackKey) { mutableStateOf(false) }
    var browsing by remember(trackKey) { mutableStateOf(false) }
    /** Which line's move menu is open, or -1 for none. */
    var menuLine by remember(trackKey) { mutableIntStateOf(-1) }

    // A user's drag suspends the follow so the reader can look ahead; three
    // seconds of stillness hands the list back to the song — the same bargain
    // [LyricsPanel] and [IMessageLyricsView] make with their own timers.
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
                listState.scrollToItem(activeIndex + hintRows)
                placed = true
            } else {
                listState.animateScrollToItem(activeIndex + hintRows)
            }
        }
    }

    LaunchedEffect(listState) {
        snapshotFlow { listState.isScrollInProgress }.collect(onScrollingChange)
    }

    if (shown.isEmpty()) {
        val empty = modifier.revealLyricsControlsOnTap(!controlsOpen, onRevealControls)
        if (looking) {
            LyricsSkeleton(empty)
        } else {
            Box(empty, contentAlignment = Alignment.Center) {
                Text(
                    text = stringResource(Res.string.no_lyrics_for_track),
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White.copy(alpha = 0.6f),
                )
            }
        }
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
            top = 40.dp,
            bottom = with(LocalDensity.current) { (viewportPx * 0.55f).toDp() },
            start = PLAYER_GUTTER,
            end = PLAYER_GUTTER,
        ),
        verticalArrangement = Arrangement.spacedBy(9.dp),
    ) {
        if (!duet) {
            item(key = "$trackKey-hint") {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 2.dp),
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Text(
                        text = stringResource(Res.string.no_singer_info),
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.5f),
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Color.White.copy(alpha = 0.07f))
                            .padding(horizontal = 13.dp, vertical = 5.dp),
                    )
                }
            }
        }
        itemsIndexed(shown, key = { index, _ -> "$trackKey-$index" }) { index, line ->
            if (line.isGap) return@itemsIndexed
            val isCurrent = index == activeIndex
            val sung = isSynced && activeIndex >= 0 && index < activeIndex
            val alpha = when {
                isCurrent -> 1f
                sung -> 0.32f
                else -> 0.55f
            }
            val side = line.speaker
            // The label appears at the first line and then wherever the voice
            // changes — never on every line, which would be noise rather than
            // a name.
            val changesHere = if (duet && singerLabels) {
                var previous = index - 1
                while (previous >= 0 && shown[previous].isGap) previous--
                previous < 0 || shown[previous].speaker != side
            } else {
                false
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = if (side == 0) Arrangement.Start else Arrangement.End,
            ) {
                Column(modifier = Modifier.weight(1f, fill = false)) {
                    if (changesHere) {
                        Text(
                            text = if (side == 0) {
                                stringResource(Res.string.singer_a)
                            } else {
                                stringResource(Res.string.singer_b)
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.45f),
                            modifier = Modifier.padding(
                                start = if (side == 0) 4.dp else 0.dp,
                                end = if (side == 0) 0.dp else 4.dp,
                                bottom = 2.dp,
                            ),
                        )
                    }
                    DuetBubble(
                        text = {
                            if (isCurrent && line.isWordSynced) {
                                // Read here rather than in a draw block: the
                                // wipe is an AnnotatedString, which can only be
                                // rebuilt in composition, and only this one
                                // bubble pays for it.
                                Text(
                                    text = sungUpTo(line, clock.longValue),
                                    style = CurrentDuetStyle,
                                    color = Color.White.copy(alpha = 0.45f),
                                )
                            } else {
                                Text(
                                    text = line.text,
                                    style = if (isCurrent) CurrentDuetStyle else DuetBubbleStyle,
                                    color = Color.White.copy(alpha = alpha),
                                )
                            }
                            subLines?.getOrNull(index)?.text
                                ?.takeIf { it.isNotBlank() && it != line.text }
                                ?.let { sub ->
                                    Text(
                                        text = sub,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = if (isCurrent) 0.75f else 0.4f),
                                        modifier = Modifier.padding(top = 3.dp),
                                    )
                                }
                        },
                        side = side,
                        current = isCurrent,
                        onClick = {
                            if (isSynced && line.timeMs > 0L) onSeekToLine(line.timeMs)
                        },
                        onLongClick = { menuLine = index },
                    )
                    // The answering vocal: under the line it answers, on the
                    // same side, smaller and dimmer so it reads as an echo
                    // rather than a second lead.
                    line.background?.let { background ->
                        DuetBubble(
                            text = {
                                // Both branches have to be one type for a
                                // single Text call, and the wipe is an
                                // AnnotatedString — so the plain branch becomes
                                // one too rather than losing the highlight.
                                val words: AnnotatedString = if (isCurrent && background.isWordSynced) {
                                    sungUpTo(background, clock.longValue)
                                } else {
                                    AnnotatedString(background.text)
                                }
                                Text(
                                    text = words,
                                    style = BackgroundDuetStyle,
                                    color = Color.White.copy(alpha = if (isCurrent) 0.55f else 0.32f),
                                )
                            },
                            side = side,
                            current = false,
                            background = true,
                            onClick = {},
                            onLongClick = {},
                        )
                    }
                    if (menuLine == index) {
                        val hasPicks = picked[trackKey]?.isNotEmpty() == true
                        DropdownMenu(
                            expanded = true,
                            onDismissRequest = { menuLine = -1 },
                        ) {
                            DropdownMenuItem(
                                text = { Text(stringResource(Res.string.move_to_left)) },
                                onClick = {
                                    DuetOverrides.set(trackKey, index, 0)
                                    menuLine = -1
                                },
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(Res.string.move_to_right)) },
                                onClick = {
                                    DuetOverrides.set(trackKey, index, 1)
                                    menuLine = -1
                                },
                            )
                            if (hasPicks) {
                                HorizontalDivider()
                                DropdownMenuItem(
                                    text = { Text(stringResource(Res.string.reset_singers)) },
                                    onClick = {
                                        DuetOverrides.reset(trackKey)
                                        menuLine = -1
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * One bubble: glass for the left voice, accent for the right, both tailing
 * towards the side they sit on — and the [background] variant shrunk to an
 * echo under the lead.
 */
@Composable
private fun DuetBubble(
    text: @Composable () -> Unit,
    side: Int,
    current: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
    background: Boolean = false,
) {
    val shape = if (background) {
        if (side == 0) {
            RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp, bottomStart = 4.dp, bottomEnd = 12.dp)
        } else {
            RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp, bottomStart = 12.dp, bottomEnd = 4.dp)
        }
    } else if (side == 0) {
        RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 4.dp, bottomEnd = 18.dp)
    } else {
        RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 18.dp, bottomEnd = 4.dp)
    }
    val fill = when {
        side == 0 && current -> Color.White.copy(alpha = 0.16f)
        side == 0 -> Color.White.copy(alpha = 0.09f)
        current -> MaterialTheme.colorScheme.primary.copy(alpha = 0.92f)
        else -> MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
    }
    Box(
        // The row above already puts this bubble on its side with the right
        // arrangement, so no BoxScope align here — the modifier is built
        // outside the Box's content lambda, where align does not exist.
        modifier = modifier
            .padding(top = if (background) 3.dp else 0.dp)
            .clip(shape)
            .background(
                if (background) {
                    if (side == 0) Color.White.copy(alpha = 0.05f)
                    else MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)
                } else {
                    fill
                },
            )
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(horizontal = if (background) 10.dp else 14.dp, vertical = if (background) 5.dp else 9.dp),
    ) {
        text()
    }
}

private val CurrentDuetStyle = TextStyle(
    fontSize = 17.sp,
    lineHeight = 22.sp,
    fontWeight = FontWeight.Medium,
)

private val DuetBubbleStyle = TextStyle(
    fontSize = 15.sp,
    lineHeight = 20.sp,
)

private val BackgroundDuetStyle = TextStyle(
    fontSize = 13.sp,
    lineHeight = 17.sp,
)
