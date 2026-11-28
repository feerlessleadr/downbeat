# Downbeat

A simple, sleek Android app for controlling a [Music Assistant](https://music-assistant.io) server. Fewer screens and fewer options than the other apps: just what you use every day.

## What it does

- **Now playing**: artwork-first player with a queue you can reorder, jump around in, and clear; lock screen and notification controls.
- **Library and search**: albums, artists, playlists, tracks and radio, each with live counts; pick which tabs the Library shows.
- **Rooms**: choose where music plays, switch rooms on and off, set volume per room or per group; groups show as one card.
- **Make it yours**: light, dark or colours that follow the album art; choose and order the bottom bar buttons, with or without names.
- **For administrators** (kept behind Settings, shown only to admin accounts): add and edit music sources, manage users and players, run background tasks, read the log.

Not in v1: playing audio on the phone itself, creating permanent groups, editing the library, audiobooks and podcasts, Android Auto.

## Requirements

- Android 8.0 (API 26) or newer.
- A Music Assistant server (2.10 or newer) that your phone can reach, ideally over HTTPS. Sign in with your Music Assistant username and password.

## Install

Downbeat is not on Google Play. Install it from GitHub releases, ideally with [Obtainium](https://obtainium.imranr.dev) so it updates itself:

1. Install Obtainium on your phone.
2. In Obtainium choose **Add app** and paste `https://github.com/feerlessleadr/downbeat`.
3. Press **Add**, then **Install** when it shows the latest release.

Or download `downbeat-<version>.apk` from the [releases page](https://github.com/feerlessleadr/downbeat/releases) and open it. Each release also lists a SHA-256 checksum file you can compare.

Every release is signed with the same key, so updates install over the previous version.

## License

[MIT](LICENSE).

## Privacy

Downbeat talks only to your own Music Assistant server. Your sign-in token is stored encrypted on the phone, nothing is sent anywhere else, and there are no analytics. See [SECURITY.md](SECURITY.md).

## Build it yourself

You need Android Studio (or JDK 17 and the Android SDK).

```powershell
$env:JAVA_HOME='C:\Program Files\Android\Android Studio\jbr'
.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug
```

The debug build installs as a separate app (`.debug`), so it can sit beside a release. Design notes and decisions are in [docs](docs) and [DECISIONS.md](DECISIONS.md); how releases are made is in [docs/release.md](docs/release.md).
