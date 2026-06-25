# Music Streaming & Guitar Chord Companion App

A production-ready, local-first multimedia Android application designed for musicians. This app functions as a high-fidelity combination of a music streaming client and an interactive chord book, allowing users to stream tracks, download audio for persistent offline use, and read perfectly aligned guitar chords completely hands-free.

## 🛠️ Tech Stack & Architecture

This application is engineered using **Modern Android Development (MAD)** practices and follows strict **Clean Architecture** patterns separated cleanly into Presentation, Domain, and Data layers.

* **UI & Presentation:** Written entirely in **Jetpack Compose** utilizing reactive state mapping via ViewModels and `StateFlow`.
* **Audio Playback Engine:** Implements the modern Google **`androidx.media3:media3-exoplayer`** and **`media3-session`** libraries wrapped within a background-compliant `MediaSessionService`.
* **Local-First Caching & Storage:** Anchored by a **Room SQLite** database for tracking metadata and a robust **OkHttp** file-streaming pipeline.
* **Dependency Injection:** Powered globally by **Hilt (Dagger)** for clean, modular interface implementation testing.
* **Build Engine:** Fully optimized using **KSP (Kotlin Symbol Processing)** for Room annotation compilation over legacy kapt.

## 🔑 Key Engineering & UI Highlights

### 1. Precision Chord Alignment & Collision Handling
* Uses a custom parsing algorithm to tokenize structured text layout formats (e.g., `"Every[C]thing is [G]awesome"`).
* Leverages Compose `TextLayoutResult` coordinate matrices to calculate absolute pixel positions of target syllable characters.
* Features custom horizontal collision checks to dynamically enforce structural safety margins, ensuring chords never overlap or misalign on varying screen physical dimensions.

### 2. Fluid Coroutine-Driven Auto-Scrolling
* Implements a frame-rate locked vertical scroll loop within Compose `LazyListState` using `withFrameNanos`.
* Seamlessly syncs text scrolling to your screen's high-refresh-rate display panel, fully adjustable in real-time via an intuitive Material 3 Slider for complete hands-free performance.

### 3. Bulletproof Audio Focus & Foreground Safety
* Robustly manages an explicit `AudioFocusRequest` system layer, ducking audio volume gracefully to `0.2f` during transient interruptions (like notification alerts) and automatically pausing/resuming during telephone state changes.
* Enforces modern Android background limits (API 34+) by only promoting the service to a foreground notification once ExoPlayer enters a confirmed `STATE_READY` or `STATE_BUFFERING` phase, completely preventing runtime crashes.

### 4. Persistent App-Internal Storage Caching
* Intercepts remote `.mp3` source streams via OkHttp and writes data securely into `context.filesDir` instead of volatile caches. 
* Guarantees that downloaded offline song files are securely shielded from accidental Android OS garbage collection passes during low internal space flags.
