# Feature Additions — Listening Streak + Clock Card + Karaoke Lyrics

## What Was Added

### 1. Two New Replay Story Pages

**Listening Streak Card (`ReplayStoryPage.STREAK`)**
- Displays current consecutive-day listening streak with fire emoji 🔥
- Shows best streak if it differs from current
- Computed from existing `days` data in `ListeningStats`

**Listening Clock Card (`ReplayStoryPage.CLOCK`)**
- 24-hour heatmap showing hourly listening distribution
- Highlights peak listening hour
- Uses existing `hourOfDay` array from `ReplaySummary`

**Data Layer Changes:**
- `ReplaySummary` now includes `currentStreak: Int` and `longestStreak: Int`
- Streak computation added to `MergedBucket.toSummary()` — walks sorted days and counts consecutive dates
- Current streak only counts if it ends today or yesterday

**UI Changes:**
- Added `STREAK` and `CLOCK` to `ReplayStoryPage` enum (between `HABITS` and `SUMMARY`)
- New `Streak()` and `Clock()` composables in `ReplayStories.kt`
- Updated `storyHeadline()`, `storyArtwork()`, and `storyHue()` to handle new pages
- Story rotation: hue values adjusted so STREAK = 330°, CLOCK = 15°

**Strings Added (app/src/main/res/values/strings.xml):**
```xml
<string name="replay_streak_start">You\'ve been on a</string>
<string name="replay_streak_end">listening streak.</string>
<string name="replay_clock_start">You listen most around</string>
<string name="replay_clock_no_peak">all hours of the day</string>
<plurals name="replay_streak_unit">
    <item quantity="one">%1$s-day</item>
    <item quantity="other">%1$s-day</item>
</plurals>
```

---

### 2. New Lyrics Style: Karaoke

**What It Does:**
- Words are hidden until just before they're sung, then revealed progressively
- Active line is bold and large; past lines fade but stay visible
- Future lines shown dimmed as a preview
- Uses word/syllable timing data already computed by existing lyrics pipeline

**Files Created:**
- `sharedUi/src/jvmSharedMain/kotlin/com/music/music/ui/player/KaraokeLyricsView.kt`

**Files Modified:**
- `shared/src/jvmSharedMain/kotlin/com/music/music/data/settings/PlayerEnums.kt` — added `KARAOKE` to `LyricsStyle` enum
- `sharedUi/src/jvmSharedMain/kotlin/com/music/music/ui/player/NowPlayingScreen.kt` — added `KaraokeLyricsView` dispatch in both portrait and landscape views
- `sharedUi/src/jvmSharedMain/kotlin/com/music/music/ui/player/PlayerControls.kt` — added `KARAOKE` to cycle (Classic → iMessage → Duet → **Karaoke** → Classic), added `MicExternalOn` icon
- `desktopApp/src/main/kotlin/com/music/music/desktop/DesktopApp.kt` — added `KARAOKE` to desktop settings dropdown

**Strings Added (sharedUi/src/commonMain/composeResources/values/strings.xml):**
```xml
<string name="lyrics_style_karaoke">Karaoke lyrics</string>
```

**How It Works:**
- `KaraokeLyricsView` follows the same contract as `IMessageLyricsView` and `DuetLyricsView`
- Uses `rememberLyricClock()`, `activeLyricRows()`, and other helpers from `PlayerLyrics.kt`
- `buildKaraokeAnnotatedString()` computes per-word reveal progress based on timing
- Words not yet reached are drawn at 20% alpha; revealed words are full white

---

## Why These Features Fit

1. **Zero new data collection** — both use fields already tracked (`days`, `hourOfDay`)
2. **Self-contained** — no backend changes, no new dependencies
3. **Extend existing features** — Replay gets two more story pages; lyrics get a fourth style
4. **Match existing patterns** — `ReplayStoryPage` is an enum, adding values is trivial; lyrics styles are dispatched in one `when` expression
5. **Visual distinction** — streak/clock cards are behavior-focused (not tied to one record), karaoke is visually unique

---

## Testing Checklist

- [ ] Replay stories show STREAK and CLOCK cards in correct order
- [ ] Streak card displays fire emoji + number, shows "Best: X days" when appropriate
- [ ] Clock card renders 24-hour grid, highlights peak hour
- [ ] Karaoke lyrics cycle available via quick-toggle pill on player
- [ ] Karaoke lyrics reveal words progressively as track plays
- [ ] Desktop lyrics style dropdown includes Karaoke option
- [ ] Strings localize correctly (English baseline added)
- [ ] Build succeeds for `:app`, `:sharedUi`, `:desktopApp`, `:shared`

---

## Files Changed

**Android App**
- `app/src/main/res/values/strings.xml` — added replay_streak_*, replay_clock_*, replay_streak_unit
- `app/src/main/java/com/music/music/data/stats/ListeningStats.kt` — streak computation in toSummary, currentStreak/longestStreak fields in ReplaySummary
- `app/src/main/java/com/music/music/ui/replay/ReplayModel.kt` — STREAK/CLOCK enum values, storyHeadline/Artwork/Hue cases
- `app/src/main/java/com/music/music/ui/replay/ReplayStories.kt` — Streak() and Clock() composables

**Shared UI**
- `sharedUi/src/commonMain/composeResources/values/strings.xml` — lyrics_style_karaoke
- `sharedUi/src/jvmSharedMain/kotlin/com/music/music/ui/player/KaraokeLyricsView.kt` — **NEW FILE**
- `sharedUi/src/jvmSharedMain/kotlin/com/music/music/ui/player/NowPlayingScreen.kt` — KARAOKE dispatch (2 locations)
- `sharedUi/src/jvmSharedMain/kotlin/com/music/music/ui/player/PlayerControls.kt` — KARAOKE cycle + icon

**Shared**
- `shared/src/jvmSharedMain/kotlin/com/music/music/data/settings/PlayerEnums.kt` — KARAOKE enum value

**Desktop App**
- `desktopApp/src/main/kotlin/com/music/music/desktop/DesktopApp.kt` — KARAOKE in dropdown

---

## Notes

- Streak computation uses `java.time.LocalDate` parsing, already in classpath
- Current streak only counts if last day is today or yesterday (preserves streak through one missed day)
- Karaoke reveal uses `Animatable` for smooth progress, same pattern as existing lyrics animations
- Clock card uses simple bar-chart grid (not a circular clock face) to fit story card layout
- Both new Replay pages inherit mesh gradient + hue rotation from existing story infrastructure
