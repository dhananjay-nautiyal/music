<div align="center">

<br/>
<br/>

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="Logo.png">
  <img src="Logo-light.png" alt="Music logo" width="200" />
</picture>

# Music

### Aesthetic music player for YouTube Music, local files and more

<br/>

[![Latest release](https://img.shields.io/github/v/release/dhananjay-nautiyal/music?style=for-the-badge&labelColor=0d1117)](https://github.com/dhananjay-nautiyal/music/releases)
[![License](https://img.shields.io/github/license/dhananjay-nautiyal/music?style=for-the-badge&labelColor=0d1117)](https://github.com/dhananjay-nautiyal/music/blob/main/LICENSE)
[![Downloads](https://img.shields.io/github/downloads/dhananjay-nautiyal/music/total?style=for-the-badge&labelColor=0d1117)](https://github.com/dhananjay-nautiyal/music/releases)


<br/>

[**What's new**](#whats-new) · [**Download**](#download) · [**Features**](#features) · [**Contributing**](#contributing) · [**Disclaimer**](#disclaimer)

<br/>


</div>

> [!IMPORTANT]
> Music is not affiliated with, endorsed by, or connected to YouTube or Google in any way. Use it at your own discretion.

---

## What's new

| Release | Highlights |
| --- | --- |
| **1.3.2** | The player's quick-toggle pill now uses the same clear glass as the rest of the deck, instead of a dark panel over bright artwork. |
| **1.3.1** | Fixes the Android crash when opening the full player from the mini player. |
| **1.3.0** | Four lyrics styles — Classic, iMessage bubbles, Duet and Karaoke — with word/syllable-level timing and duet singer labels. Replay gains a listening-streak card and a 24-hour listening-clock card. |
| **1.2.0** | Live audio visualiser with spectrum bars on the player, and an accent-colour picker with eight selectable accents across Android and desktop. |
| **1.1.3** | A hardening release, with no new features. Third-party modules no longer have their arguments spliced into executable JavaScript, get a 30-second deadline and a capped, filtered fetch, and can no longer wedge an engine pool; the Last.fm secret, scrobbler tokens and share passwords move into encrypted storage. Android releases now publish signed APKs on their own and the updater reads both asset naming schemes, so an in-app update is possible for the first time, and the desktop build stops reporting an upstream version that made its own update check never fire. |
| **1.1.2** | The Android launcher icon now uses the same mark as the README: a navy tile with the glass note filling the mask, instead of a padded bitmap inside a black ring. Themed (monochrome) icons are supported too. |
| **1.1.1** | A new liquid-glass mark and a refreshed banner. The README logo now follows your GitHub theme, and the desktop packages finally ship the app's real artwork instead of a stray icon. |
| **1.1.0** | Offline lyrics cache · scrobble retry queue · local playlists carried through backup and restore · local artwork (embedded pictures or folder covers). |

[**All releases →**](https://github.com/dhananjay-nautiyal/music/releases)

---

<div align="center">

<img src="Banner.png" alt="Music banner" width="100%" />

<h1><a id="features"></a>Features</h1>

<table>
  <tr>
    <td width="50%" valign="top">

#### Playback
- **Search, browse and play** anything available on YouTube Music.
- **Hi-Res lossless audio** — FLAC/ALAC from a configured module source, with YouTube Music as fallback.
- **Gapless playback with true crossfade**, adjustable 0–12s.
- **Automix [Beta]** — DJ-style transitions with beat-matching and tempo-stretching.
- **Offline downloads** — save tracks with embedded metadata.
- **Local music library** integration — embedded artwork or folder covers, and local playlists included in backup/restore.
- **Background playback** via a proper foreground media session.
- **Apple-like lyrics animation** — credit to [binimum](https://github.com/binimum/am-lyrics).

#### Connectivity & Accounts
- **Sign in with your Google account** for personalized content.
- **Spotify integration** — connect your account to play your playlists and Liked Songs.
- **Apple Music integration** — search the catalog and import your playlists; previews only, since FairPlay blocks full playback in third-party players.
- **Discord Rich Presence** — in-app login, live track/artist/album and progress.
- **Scrobbling** to Last.fm and ListenBrainz, with a pending queue that retries listens which failed to send.
- **Pluggable sources** — add, edit, test and health-check module sources.

    </td>
    <td width="50%" valign="top">

#### Experience
- **Brand-blue theme** — navy-tinted dark mode with blue accents, plus an **AMOLED black** option for OLED screens.
- **Liquid theme** — translucent glass cards across Settings (or the solid Normal look).
- **Animated album canvas** — motion artwork on the now-playing screen.
- **Four lyrics styles** — Classic, iMessage bubbles, Duet and Karaoke, with word/syllable-level highlighting, duet singer labels, and offline caching.
- **Replay** — month, year and all-time listening recaps with shareable story cards, including a listening streak and a 24-hour listening clock.
- **Lyrics providers** — credit to [lrc.red](https://lrc.red), [BiniLyrics](https://github.com/binimum), [BetterLyrics](https://github.com/better-lyrics/better-lyrics), [PaxSenix](https://lyrics.paxsenix.org), [LyricsPlus](https://github.com/ibratabian17/YouLyPlus), [SimpMusic](https://github.com/maxrave-dev/SimpMusic), [Unison](https://unison.boidu.dev), [Megalobiz](https://www.megalobiz.com), [KuGou](https://www.kugou.com), [LRCLIB](https://lrclib.net), [Musixmatch](https://www.musixmatch.com) and [Genius](https://genius.com).
- **Dynamic, artwork-driven theming** — Material palette extracted from album art.
- **Frosted-glass UI** — Telegram-style translucent bars via Haze, Material 3 theming.
- **Liquid-glass icon** — frosted squircle launcher icon with a glass double-beamed note.

#### Controls & Tweaks
- **In-app updates** — an Update / Later popup on launch; downloads the APK built for your device.
- **Incognito listening** — one toggle stops recording search history, listening stats, YouTube history and scrobbles.
- **Per-network audio quality** — separate quality ceilings for Wi-Fi and mobile data.
- **Playback speed control** (0.5×–2.0×) and **skip silence**.
- **Sleep timer** — fixed presets or "stop after this track".
- **System equalizer** integration.
- **Stats for nerds** — codec, bit depth, sample rate, and more on the now-playing screen.

    </td>
  </tr>
</table>

</div>

---

<div align="center">

<h1><a id="download"></a>Download</h1>

<a href="https://github.com/dhananjay-nautiyal/music/releases" target="_blank" rel="noopener noreferrer"><img src="https://cdn.jsdelivr.net/gh/JMcrafter26/badges@main/src/assets/supported/android/cozy.svg" alt="Download for Android" height="55"/></a>
<a href="https://github.com/dhananjay-nautiyal/music/releases" target="_blank" rel="noopener noreferrer"><img src="https://cdn.jsdelivr.net/gh/JMcrafter26/badges@main/src/assets/supported/windows/cozy.svg" alt="Download for Windows" height="55"/></a>

Runs on **Android 8.0+**, **Windows 10/11**, **Linux**, and **macOS on Apple Silicon**.

Grab the latest signed APK from the [Releases](https://github.com/dhananjay-nautiyal/music/releases) page — pick the build for your device (`arm64-v8a` for most phones, universal fits all). Sideloading requires enabling "Install unknown apps" for whichever app you download it with.

Desktop builds for Windows, Linux and macOS ship in the same release. [DESKTOP.md](DESKTOP.md) explains which file to pick and how to run it.

> [!NOTE]
> Intel macOS builds are not currently produced. The beat-detection model fails to load under ONNX Runtime on that runner, which fails the test stage before packaging; Apple Silicon builds are unaffected.

</div>

---

<div align="center">

<h1><a id="contributing"></a>Contributing</h1>

We welcome contributions to Music! Please review our [Contributing Guide](CONTRIBUTING.md) and [Code of Conduct](CODE_OF_CONDUCT.md) before submitting a Pull Request.

[**Contributing Guide**](CONTRIBUTING.md) · [**Code of Conduct**](CODE_OF_CONDUCT.md) · [**Maintainers**](MAINTAINERS.md) · [**Additional Docs**](ADDITIONAL.md)

### Thanks to all contributors ❤

<a href="https://github.com/dhananjay-nautiyal/music/graphs/contributors">
  <img src="https://raw.githubusercontent.com/dhananjay-nautiyal/music/contributors/contributors.svg" />
</a>

</div>

---

<div align="center">

<h1><a id="disclaimer"></a>Disclaimer & Legal Notice</h1>

Music is an independent, community-driven third-party audio player and client. It is **not** associated with Google LLC, YouTube Music, Deezer, Telegram, or any of their parent companies.

* **No Media Hosting:** Music does not host, upload, or store copyrighted music files. It operates strictly as an interface to scan local device storage or stream media directly from public, public-facing, or user-authenticated APIs.
* **Fair Use & API Usage:** This software is created solely for personal research, educational, and fair-use purposes. The user is entirely responsible for ensuring their usage aligns with their local copyright laws and YouTube Terms of Service.
* **No Ad-Blocking Guarantee:** While Music focuses on providing a clean listening environment, it does not guarantee permanent bypasses or modifications to commercial third-party platform conditions.
* **Copyleft:** Music is free software under the GPLv3. The license does not let anyone forbid others from selling or redistributing copies, but any distribution must come with the Corresponding Source under the same license.

</div>

---

<div align="center">

<h1><a id="license"></a>License</h1>

This project is licensed under the **GNU General Public License v3.0 (GPLv3)**. See the [LICENSE](LICENSE) file for details.

</div>
