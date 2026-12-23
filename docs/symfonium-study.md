# Symfonium study (started 2026-12-20, version 16.0.0)

Purpose: learn what a good "phone plays straight from Emby" mode needs, by observing Symfonium (the owner's current app) in a throwaway emulator against a throwaway Emby profile. Behaviour was observed only. The APK was not decompiled and no code, text or artwork is copied (see `DECISIONS.md`, 2026-12-21). Screenshots stay out of the repo.

Method: Android emulator, Symfonium installed from the developer's own repo (hash and signer checked), signed in to a test Emby with about 95 songs, 13 albums, two playlists (one of 95 tracks, one of 20) and some `.lrc` lyric files. Status of each finding: **seen** means observed in the app, **not tested** means the setting exists but its behaviour was not exercised.

## Screens and navigation (seen)
- Bottom bar of four: Home, Library, Search, Settings (configurable, labels optional; landscape uses a rail).
- Home: a banner, three shortcut buttons (Track mix, Album mix, Decade mix), a top row of three icons (source filter, queues, play on a device), then rows such as "Recently added albums" and "Rediscover albums". The owner's theme export lists many more row kinds, each shown or hidden (continue listening, favorite playlists/albums/songs/artists/radios, recent, last played, random, most played, resume, 5-star songs, rediscover, recent releases).
- Library: a grid of entries (Albums, Album artists, Genres, Tracks, Playlists, Files, Internet radios, Composers, All artists, Compilations, Years, Record labels). Entries and their order are configurable.
- Lists: sort, filter, display mode (list or grid), multi-select, search. Track rows show duration or rating; swipe right queues, swipe left plays next (both configurable); optional favorite and offline overlays.
- Playlist page: Play, Shuffle, "Personal mix", Favorite, and a More menu with: Sync, Change to offline first, Sort content, Remove missing, Remove duplicates, Rename, Tags, Hide playlist, Add to favorites, change thumbnail, Create shortcut, Add to home page, Export, Offline cache and download, Configure auto offline cache, Delete.
- Now Playing: large rounded cover, title, artist, album, favorite and more buttons, a dotted waveform seek bar with a quality chip ("High Quality"), repeat, previous, a big pause button, next, shuffle, and a bottom row: sleep timer, a "smart" action, speed, queue, lyrics, equalizer, cast. Lyrics read from the `.lrc` files Emby serves and showed time-synced lines. Cover colours tint the screen (the theme can follow the artwork).
- Settings sections: Interface (style presets, catalog, import and save of a style; theme, navigation, media lists, now playing screens, per-page settings), Playback, Offline cache and download, Android Auto, Advanced, Manage media providers.

## Playlists and sync (seen)
- Emby playlists are not shown automatically. Library > Playlists > Import lists the server's playlists, with options **Online first** (auto sync, edits need the server), **Offline first** (manual sync, offline edits allowed), **Read-only** (auto sync, not editable) and **Skip duplicates**. A provider setting "Automatic playlist import" can import after each sync.
- A playlist with no items on the server was silently left out of "Import all" (the test playlist was empty at that moment, which is my setup mistake, but it shows that empty or failed results are skipped without a message). After adding items it imported fine, as 20 tracks.
- Smart playlists: Symfonium has its own rule-based ones ("Create smart playlist", "Default smart playlists", "Exported smart playlist"). The owner uses only SmartLists-plugin playlists made on Emby, which arrive as ordinary playlists.
- Provider page options: "Automatic media offline cache" and "Automatic image cache" after sync, "Automatic playlist import", "Sync collections", Wi-Fi only, "Report playback status" (now playing, progress), exclude libraries. A "secondary connection" can be added to a provider (the owner needs this: VPN and external address).
- Database settings include "Disable library auto sync" (so auto sync exists and is the default, and it was left on) and "Manual syncs are still possible from the filter menu".
- **Measured, new music (seen 2026-12-21):** a new track was added to the study server and Emby had it within about 30 seconds. Symfonium did not show it (searched for it every minute) for 12 minutes with the app open in the foreground, and not after a cold restart either. Tapping Sync in the Home source filter (then "Sync manager") found it immediately: "97 tracks in 1 second". Caveat: Symfonium may run a slower background sync (hours) that I could not observe; a foreground wait of 12 minutes is what I measured. So the owner's complaint reproduces: nothing picks up new music in a reasonable time without a manual sync. A full sync of 97 tracks took 1 second, which says a delta sync in Downbeat can be cheap.
- **Measured, playlist changes:** the playlist list kept showing the old count (20) about two minutes after three tracks were removed on the server; opening the playlist refreshed it to 17 within seconds (online-first behaviour). So playlist contents refresh on open, but list counts and the library do not refresh by themselves.

## Offline and auto offline (seen, partly not tested)
- Per item (a playlist, album, artist and so on): the More menu has "Offline cache and download" and "Configure auto offline cache". The auto rule sheet has an **Enabled** switch and a **Quality** choice (Original or transcoded). The rule is attached to that one item, and the item then keeps itself cached.
- Global (Settings > Offline, cache, and download): cache storage location, a rolling cache with a size cap (off by default, oldest removed first), "Automatic offline mode" tied to Wi-Fi state, Wi-Fi-only downloads, one default offline quality, **automatic caching of favorite tracks, favorite albums and favorite artists**, up to N simultaneous downloads (default 2), force HTTP/1.1, a separate playback cache (off by default; helps flaky networks, is not offline playback), image cache options (persistent, Wi-Fi only, high quality).
- Mobile and Wi-Fi maximum bitrate for streaming (default Original); metered Wi-Fi and VPN can be treated as mobile.
- **Measured (2026-12-21):** the playlist's sheet shows a status line: "Not cached", later "Fully cached". With the auto rule switched on and the emulator reporting a mobile connection, the status was still "Not cached" about 50 minutes later, and playing with the server stopped did not start. After the emulator was moved onto Wi-Fi and I tapped "Add to permanent cache" by hand, the status changed to "Fully cached" within about a minute, and with the server stopped the playlist played normally (position 0:02 to 0:32 over 21 seconds, read from the Now Playing screen). I cannot say whether the rule alone would have downloaded on Wi-Fi, because I did both at once. Takeaways for Downbeat: show a clear per-item cache status, say why nothing is downloading (waiting for Wi-Fi, no space, rule off), and let the owner see download progress.
- No offline overlay on track rows by default (the setting exists, off), so it is hard to see what is cached.
- Not tested: whether the favorites playlist rule re-downloads when tracks are added, storage accounting, real airplane mode, the "favorite tracks" global rule.

## Playback features (seen as settings, not tested unless noted)
- Played in the emulator: tapped Shuffle on a 95-track playlist and it played. Position moved, notification not checked.
- Output settings are per output device (phone, remote): ReplayGain and DSP separately.
- Queue rules: previous button rewinds first, circular queue, "when the queue ends" (clear queue), preserve "Play next" order, retain shuffle and repeat between plays, "Smart flow" (adds suggested tracks, default max 12).
- **"Disable weighted shuffle: use standard random shuffle instead of reduced repetitions"** exists in Interface > Navigation. So by default the shuffle is weighted, not a uniform random order. This is a plausible cause of the owner's "shuffle feels biased" complaint, and it is only a hypothesis.
- Transitions: fade in, fade out, crossfade, smart fades (needs waveform analysis), fade curves.
- Automatic actions: pause at zero volume, headphone and Bluetooth auto play, keep paused on skips, headset button mapping (single, double, triple click), notification buttons (two skip buttons plus three configurable actions such as favorite, repeat, shuffle), thumbs quick rating.
- Equalizer: graphic, parametric and an AutoEQ database, expert mode, USB DAC exclusive mode.
- Sleep timer, speed and pitch control, audiobook resume points, scrobbling flags.
- Android Auto: own page layout (tabs Home, Recent, Library, Favorites; configurable rows and display styles), voice commands (per the developer's description).
- Settings PIN, search box inside Settings, "Restore defaults" on every page.
- **Miscellaneous** (a collapsed header at the bottom of Settings, which my first pass missed; the owner pointed me to it): Manage media providers, Sync manager, Manage storage, Backup & restore, Translations. **Backup & restore**: choose a backup destination (default "Symfonium private storage"), create a backup, or pick one to restore. Backups are encrypted with a password because they hold provider passwords; a forgotten password means no restore. **Manage storage** shows total app data and a breakdown (offline files, generated files, persistent image cache, image cache, database, transcoding cache, playback cache, other) with free space; after caching the 17-track playlist it showed 140.8 MB of offline files. Styles (themes) have their own separate Import, Save and Catalog.
- Caution on completeness: many Symfonium settings headers are collapsed by default, and my first crawl only read expanded ones, so some entries may still be missing from this inventory. The spec for each feature we build will be re-checked against the app first.

## The owner's own style (from their exported theme, imported into the emulator and viewed 2026-12-21)
These are the owner's choices, so they are the target look for a phone mode (adapted, not pixel copied; the shapes and icons in Symfonium are its own).
- Colours (sampled from screenshots): background cream `#FFF6F0`, cards and tiles peach `#F9DECD`, accent red `#E22628` (section chevrons, active tab pill is a deeper red, toggles, play button, seek bar, small headings in Settings). Black text.
- Home: a pill at the top right with a filter icon and a cast icon (no logo, no banner); three large peach tiles (Track mix, Album mix, Decade mix) with red icons; a bold section title "Continue listening" with a red chevron and a wide card (cover, "1 / 17 . track", playlist name, a small play button); "Favorite tracks" as plain rows (square thumbnail, title, a filled heart, a three-dot menu). Home rows and which ones are hidden are in the theme file (`home.rows`, `home.rows.hidden`). Faint album-disc circles sit behind the bottom bar.
- Bottom bar: five items (Home, Library, Search, Queue, Settings), no labels; the active one is a filled red pill. A mini player card sits above it (cover, number and title, artist, play and stop buttons).
- Now Playing: a large peach rounded cover card with a heart (top left), a cast button (top right) and a lyrics button (bottom left); a thin red seek line with a vertical handle; below it three chips (elapsed time, "Speed: 1x", remaining time); a bold title with the track number, then album, then artist, then a faint "up next" line; controls in one row: stop, back 10 s, a large red round play button, forward 30 s, next; a bottom row of five round peach buttons: favorite, shuffle, queue, repeat, more.
- Settings pages: very large bold page titles, red sub-headings with collapse chevrons, peach rounded setting cards with a chevron, switches with a red outline.

## Owner-reported faults and the rule each gives Downbeat
| Fault | Rule for Downbeat |
|---|---|
| Playlists go blank until a resync | Never replace good data with an empty or failed result; show the error; playlists load from Emby on open with the cache shown first |
| Very large playlists never show | Page the playlist (`/Playlists/{id}/Items` with `StartIndex` and `Limit`); never import in one piece |
| Shuffle stops after a fraction of the list | The queue is the full id list and is the source of truth; the player holds a small window; the list end is the end |
| Shuffle stays near the top of a big list | Fetch all ids first, shuffle all of them uniformly (a Fisher-Yates pass); test with 20,000 items for coverage and spread |
| New music needs a manual sync | Update by itself: delta query on app open and reconnect, Emby websocket `LibraryChanged` while open (can be late or missing), periodic background check, a cheap id pass for removals; a manual refresh stays as a fallback |
| "I wish it just read Emby" | Cache is only a speed-up; screens open from the cache and refresh quietly |

## Proposed scope for Downbeat phone mode (draft, for the owner's decision)
1. Spike (throwaway): Media3 playing one Emby track; a 20,000-item fake playlist shuffled and played through; a delta query against the study server; Emby id to Music Assistant id mapping from a real item; a sideloaded debug build visible in Android Auto.
2. Emby sign-in with several addresses tried in order (external HTTPS, VPN), library cache, browse (albums, artists, playlists, genres, search), lyrics from Emby.
3. Local player service (Media3) behind a "player backend" interface shared with the Music Assistant room backend; queue of ids; gapless; ReplayGain later.
4. Offline: per-item auto rules (playlist, album, artist) plus global "favorites" rules, quality choice, Wi-Fi only, storage cap, a visible status per item.
5. Handoff: move the queue and position between the phone and the rooms.
6. Android Auto browse tree; control of rooms from the car.
7. Later: equalizer, sleep timer, crossfade, backup and restore of Downbeat's own settings and rules.

## Open items (to finish in the study)
- (Answered above: no automatic pickup of new library items within 12 minutes.)
- Offline: does the favorites-style rule download the tracks, and where is its status shown?
- Owner's answers (2026-12-21): backup and restore is under Settings > Miscellaneous (found, recorded above). The only auto-offline rules in use are per-playlist ones: the favorites playlist plus several other playlists (not only one), so Downbeat needs the same per-playlist rule, settable on any number of playlists. Only SmartLists-plugin playlists made on Emby are used; Symfonium's own smart playlists do not matter and are out of scope.
- Still to test: whether rule-based downloads follow a playlist when tracks are added or removed, and the real airplane-mode case. (The global "cache favorite tracks" rule is unused by the owner.)
