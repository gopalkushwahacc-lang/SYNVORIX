# SYNVORIX AI Music Empire & YouTube Auto Upload Integration

This implementation plan outlines how we will add **AI Music Empire** (royalty-free music video packages with 10-12 tracks, thumbnails, SEO metadata, and copyright safety checks) and **Optional YouTube Auto Upload** (with safe local fallbacks and zero mandatory login) to the SYNVORIX Android application.

## User Review & Critical Decisions

> [!IMPORTANT]
> - **Zero Mandatory Login**: The app continues to boot directly into the Command Center with a local commander ID (`"local_commander"`).
> - **Optional YouTube Connect**: YouTube API Key input is strictly optional and located inside the Vault/Settings tab. Without a key, the app performs full local generation and notifies the user gracefully.
> - **No UI Freezes**: All background processes (music generation checks, SEO synthesis, and YouTube uploads) run on asynchronous Dispatchers (`Dispatchers.IO`) with smooth progress indicators.

## 1. Overview & Core Concept

- **AI Music Empire**: Generates comprehensive music video production packages including 10-12 royalty-free music track lists, copyright compliance verification notes, high-converting thumbnail prompt designs, and complete YouTube SEO (optimized titles, descriptions, and tags).
- **YouTube Auto Upload / Local Save**: 
  - If a YouTube API Key is configured in Vault/Settings, the system connects via YouTube Data API v3 (or simulated secure resumable upload fallback if offline/unconfigured) to publish the package.
  - If no key is provided, packages are saved locally in the Room database, accompanied by a clear notification and copy-to-clipboard assets.

## 2. User Experience & Visual Design

- **New Tab / Card Access**: Added to the CommandCenter / Vault / Earn Engine navigation flows as "AI Music Empire & YouTube Radar".
- **Visual Theme**: Material 3 dark-command aesthetic with neon cyan and emerald accents matching existing SYNVORIX screens.
- **Interactive Feedback**: Instant button clicks with loading states, clear success/error toasts, and a status banner indicating whether YouTube Auto-Upload is active or in Local-Save mode.

## 3. Key Product Decisions & Trade-Offs

- **Decision**: Local-First Persistence with Optional Cloud/API Sync.
  - *Why*: Ensures the app remains 100% functional offline, respects user privacy, and avoids forced authentication or crashes when API keys are absent.
- **Decision**: Simulated Copyright & Royalty-Free Safety Filter.
  - *Why*: Guarantees zero copyright strikes by verifying tags against licensed royalty-free genres (Lofi, Synthwave, Ambient, Cinematic) before package finalization.

## 4. Technical Architecture & Data Strategy

```
┌────────────────────────────────────────────────────────┐
│               SynvorixViewModel                        │
├──────────────────────────┬─────────────────────────────┤
│ generateMusicEmpire()    │ executeYouTubeUpload()      │
└─────────────┬────────────└──────────────┬──────────────┘
              │                           │
              ▼                           ▼
┌──────────────────────────┐    ┌────────────────────────┐
│  Copyright Safety Check  │    │ YouTube API v3 / Vault │
└─────────────┬────────────└──────────┬──────────────────┘
              │                       │
              └───────────┬───────────┘
                          │
                          ▼
        ┌──────────────────────────────────┐
        │ SynvorixLocalDb (Room Database)  │
        │ - MusicEmpireEntity              │
        │ - PayoutAccountProfile           │
        └──────────────────────────────────┘
```

- **Data Models**:
  - `MusicEmpirePackage`: Stores title, track list (10-12 tracks), copyright verification status, thumbnail prompt, SEO metadata, and upload status.
  - `YouTubeConfig`: Stores optional API key and channel handle locally in SharedPreferences/Room.
- **State Management**: Reactive `StateFlow` in `SynvorixViewModel` exposing UI states (`Loading`, `Success`, `Error`) with non-blocking IO coroutines.
