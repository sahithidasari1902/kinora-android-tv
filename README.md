# Reelvana — Android TV Movies & Shows

Reelvana is a native **Android TV** app for browsing movies and TV shows from **TMDB**, keeping a separate
**My List** and **viewing progress for each local profile**, and playing video with a **native Media3 player**.
It is built with Kotlin, Jetpack Compose for TV and is dark-mode only.

> Built for the Rexomi Technologies Android Application Developer assessment.

---

## Features

| Area | What it does |
|---|---|
| **Branding** | Original name (Reelvana), logo (film-reel ring + play triangle) and colours. Animated splash: the ring draws itself, the play button pops in, the letters rise one by one, then the tagline fades in. |
| **Profiles** | Create up to 6 local profiles (name + colour), no account needed. "Who's watching?" appears on **every launch**. Long-press OK on a profile to delete it (with confirmation). Each profile has its **own My List and viewing progress** (Room database, cascade delete). |
| **Home** | Featured banner, Continue Watching (with progress bars), Trending Today, Trending This Week, Latest Movies, Popular Movies, Popular TV Shows, Ongoing Shows, Airing Today, Upcoming Movies, Top Rated Movies, Top Rated TV Shows, Genres, Recommendations ("Because you watched …") and My List. Every row loads independently and has its own loading / error / retry / empty state. |
| **Discovery** | Search movies and TV with filters for type, genre, year, minimum rating and sort order. Genre pages. Details page with backdrop, tagline, synopsis, rating, votes, **full release / first-air date**, runtime, status, genres, cast, seasons, episodes (with air dates) and "More Like This" recommendations. |
| **Playback** | Native **Media3 ExoPlayer** (no WebView anywhere) playing the real MP4 from the URL. Play/pause, seek bar, 10 s rewind / fast-forward, full-screen, **resume prompt** ("Resume from 0:12" / "Start over"), progress saved every 5 s and on exit, **audio-track selection** in the player's settings menu, error screen with retry. |
| **TV experience** | Full D-pad / remote navigation, focus scaling and accent borders, landscape layout, large TV typography, **dark theme only** (no light theme exists in the code). Appears in the Android TV launcher (Leanback launcher + banner). |

## Screenshots

Screenshots are in [`/screenshots`](screenshots) (taken on the Android TV emulator, 1080p):

| Splash | Profiles | Home |
|---|---|---|
| ![](screenshots/01_splash.png) | ![](screenshots/02_profiles.png) | ![](screenshots/03_home.png) |

| Details | Search & filters | Player |
|---|---|---|
| ![](screenshots/04_details.png) | ![](screenshots/05_search.png) | ![](screenshots/06_player.png) |

## Technology stack

- **Kotlin 2.0.21**, Android Gradle Plugin 8.7.3, Gradle 8.9, JDK 17
- **Jetpack Compose** (BOM 2024.10.01) + **Compose for TV** (`androidx.tv:tv-material:1.0.0`)
- **Navigation Compose** 2.8.4, Lifecycle ViewModel 2.8.7, Kotlin Coroutines & Flow
- **Retrofit 2.11 + Gson + OkHttp 4.12** for the TMDB REST API
- **Room 2.6.1** (KSP) for profiles, watchlists and viewing progress
- **Media3 ExoPlayer / UI 1.4.1** for native playback
- **Coil 2.7** for posters, backdrops and cast photos
- minSdk 24, target/compile SDK 35

## Project structure

The Kotlin package is still `com.sahithi.kinora` (the project's early working title); the app's name is Reelvana.

```
app/src/main/java/com/sahithi/kinora/
├── KinoraApp.kt, ServiceLocator.kt      # app class + small manual DI container
├── MainActivity.kt                      # full-screen activity + navigation graph
├── data/
│   ├── remote/   TmdbApi, TmdbClient (auth + image URLs), DTOs
│   ├── local/    Room entities, DAOs, database
│   └── repo/     MediaRepository (TMDB + error handling), LibraryRepository (profiles, My List, progress), models
└── ui/
    ├── theme/    dark-only TV theme
    ├── components/ cards, rows, buttons, top bar, loading/error/empty states
    ├── splash/ profiles/ home/ search/ details/ genre/ mylist/ player/
```

Architecture: **MVVM** — screens observe `StateFlow`s from ViewModels; ViewModels call repositories;
repositories wrap every TMDB call in a `Result` with a readable error message (missing key, 401, 404, 429, no internet).

## Prerequisites

- Android Studio Ladybug (2024.2) or newer
- JDK 17 (bundled with Android Studio)
- An **Android TV emulator** (Device Manager → Create device → TV → *Television (1080p)* → API 34 image) or a physical Android TV / Google TV device
- A free TMDB account for the API key

## TMDB API key (for developers)

1. Create an account at <https://www.themoviedb.org/signup>.
2. Go to **Settings → API → Create → Developer**, fill the form and copy either the **API Key (v3)** or the **API Read Access Token (v4)** — both work.
3. Open `local.properties` in the project root (Android Studio creates it; it is git-ignored) and add:

   ```properties
   TMDB_API_KEY=your_key_here
   ```

   You can also pass it as `-PTMDB_API_KEY=...` or an environment variable `TMDB_API_KEY`.
4. Rebuild. The key is compiled into `BuildConfig`, so **people who install the APK never need to obtain or enter a key** — the app works out of the box.

If the key is missing or wrong, the app shows a clear message on the Home screen instead of crashing.

## Build and install

```bash
git clone https://github.com/sahithidasari1902/reelvana-android-tv.git
cd reelvana-android-tv
# add TMDB_API_KEY to local.properties (see above)
./gradlew assembleDebug          # Windows: gradlew.bat assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Or open the folder in Android Studio, wait for Gradle sync, choose the TV emulator and press **Run ▶**.

## Running the unit tests

```bash
./gradlew test          # Windows: gradlew.bat test
```

`app/src/test/.../ModelsTest.kt` checks the TMDB-to-UI mapping: date formatting, movie/TV type detection,
skipping "person" search results and default values for missing ratings.

### Remote / emulator controls

| Key | Action |
|---|---|
| D-pad / arrow keys | move focus |
| OK / Enter | select |
| Long-press OK on a profile | delete profile |
| Back / Esc | go back (in player: saves progress and exits) |
| In player: OK | show controls; use the seek bar, ⏪ / ⏩ or the ⚙ settings menu (audio track, speed) |

## Network note (DNS-over-HTTPS)

Some internet providers block or redirect `api.themoviedb.org` at the DNS level (seen during testing in India:
the emulator had internet but every TMDB call failed). Reelvana therefore resolves hosts through **DNS-over-HTTPS**
(Google, then Cloudflare, then the system DNS) for the TMDB API, poster images and the sample video, so it works
out of the box on those networks too.

## Known limitations and unverified features

- **Video source:** TMDB provides metadata only, not video files. As required, every title plays the reference MP4
  `https://samplelib.com/mp4/sample-30s.mp4`.
  Progress is still tracked separately per profile, per movie and per episode.
- **Audio selection:** implemented through Media3's track selection in the player settings menu. The sample MP4
  contains a **single audio track**, so the menu only offers that one; switching between multiple tracks could not be
  verified with this media source.
- **Subtitles:** the subtitle button is enabled, but the sample MP4 has no subtitle tracks.
- **Search filters with a text query:** TMDB's `/search` endpoint does not accept genre/rating filters, so these are applied
  to the returned page of results on the device. Without a text query, filters are sent to TMDB `/discover`.
- **Profiles** are stored only on the device (by design: no accounts), so they are not synced between devices.
- Tested on: Android TV emulator (Television 1080p, Android 16, API 36). No physical TV device was available.

## Credits

This product uses the TMDB API but is not endorsed or certified by TMDB.
Sample video courtesy of samplelib.com.
