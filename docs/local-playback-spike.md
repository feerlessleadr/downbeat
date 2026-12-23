# Local playback spike: results so far (2026-12-21)

Question: can Downbeat also play straight from Emby on the phone, with rooms still going through Music Assistant? Background: `docs/symfonium-study.md` and the 2026-12-21 entry in `DECISIONS.md`. This spike is throwaway except for `local/PlayQueue.kt`, which is written to be kept.

All server checks ran against a throwaway Emby 4.10.1.0 profile (97 songs, 13 albums, 2 playlists), signed in as a test user.

## 1. Emby can feed an audio player (server side: passed)
- `GET /Audio/{id}/universal` (with a container list and a transcoding fallback) and `GET /Audio/{id}/stream?static=true` both answered `206 Partial Content` with `audio/mpeg` and a correct `Content-Range` when asked for bytes 0-99. Range support is what a player needs for seeking and the offline downloader needs for resuming.
- **Media3 plays it (passed, 2026-12-21).** Media3 ExoPlayer 1.8.0, a debug-only `SpikePlayActivity`, the `universal` URL on the emulator: buffering, ready (duration 1044 ms), playing, ended, with no errors. The test track is only about one second long, so seeking and long playback were not exercised.
- **Finding: plain http needs an explicit allowance.** The first attempt failed with `ERROR_CODE_IO_CLEARTEXT_NOT_PERMITTED`, because the release app allows https only. A VPN address is often plain http, so phone mode needs a deliberate, visible setting (cleartext allowed only for addresses the user typed), not a blanket manifest flag. The spike uses a debug-only config for the emulator host.
- Also note: the emulator had lost its network (`Network is unreachable`) and showed as `ERROR_CODE_IO_NETWORK_CONNECTION_FAILED`; reconnecting Wi-Fi fixed it.

## 2. A very large shuffle (logic: passed; player: not yet)
`app/src/main/java/com/feerlessleadr/downbeat/local/PlayQueue.kt` keeps the queue as a plain list of ids, shuffles the whole list in one Fisher-Yates pass, and hands the player only a small window around the current song. `PlayQueueTest` (11 tests, all pass):
- A 20,000-song shuffled queue plays every song exactly once and then ends, and not before.
- Over 50 shuffles of 20,000, the first 200 songs came from the first quarter of the list 23 to 27 percent of the time (25 percent is fair).
- Over 20,000 shuffles of 100 songs, each position was first between 130 and 270 times (expected 200).
- A chosen start song goes first and the rest are shuffled across the whole list.
- Window stays inside the list, repeat all re-shuffles and avoids the same song twice at the seam, repeat one, shuffle off and on keeps the current song, play next and add to queue, empty queue.

## 3. Automatic library updates (passed, with one trade-off)
- **Delta query works.** `GET /Users/{id}/Items?IncludeItemTypes=Audio&Recursive=true&MinDateLastSaved=<time>` returned exactly the two newly added songs for a time just before they were added, nothing for a time in the future, and everything for an old time. (The `DateLastSaved` field itself came back empty, but the filter works.) The Emby reference text for this filter looks mis-documented, so this test was needed.
- **Id-only pass is cheap.** All 97 song ids came back in 44 ms. Used to detect removals and to build a full shuffle.
- **Playlist paging works.** `GET /Playlists/{id}/Items?StartIndex=&Limit=` gave 40 + 40 + 15 of 95 with `TotalRecordCount=95`.
- **Server-side random order works** (`SortBy=Random`, two pulls differed), though Downbeat shuffles the full id list itself.
- **Websocket events work only with the token in the URL.** With the token only in a header, the socket received nothing in 150 seconds. With `?api_key=` in the URL it received `RefreshProgress` immediately and `LibraryChanged` about 40 seconds after a scan finished, listing `ItemsAdded`, `ItemsUpdated` and `ItemsRemoved` ids (adding and removing a file both worked). This matches the workspace note that Emby links a socket to a session only through the URL.
- **Trade-off and decision to make:** the project rule is tokens only in headers, never in URLs, and a reverse proxy usually logs URLs. Options: (a) poll the delta query every 30 to 60 seconds while the app is open (one tiny request, no token in a URL) plus a check on app open and on reconnect; (b) use the websocket with the token in the URL over HTTPS and accept the log exposure; (c) both. Recommendation: (a) first, since it is simple and robust, and add (b) only if the delay matters.

## 4. Emby id to Music Assistant id (not done: needs the owner)
Music Assistant has an Emby provider (`docs/music-assistant-api-verified.md`), so its items should carry the Emby id in their provider mappings. To verify against the real server, the owner runs a small read-only script (as with the earlier samples) that lists a few tracks with their mappings. Not written yet.

## 5. Android Auto (not done: needs the owner)
Needs a debug build with a media browser service, installed on a phone, plus Android Auto's developer option "Unknown sources" (belief, to be checked) or the Desktop Head Unit. Not started.

## Still open in this spike
- Seeking, a longer track, and the queue window driving the real player (one-song test only so far).
- A queue of 20,000 fake items driven through the real player (the logic part is proven).
- Items 4 and 5 above.
