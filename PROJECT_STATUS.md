# J.A.R.V.I.S. PRO 3.0 — Project status

**Not compiled in this environment.** A build is only confirmed when the GitHub Actions run is green.

## Milestones
- M1 Navigation, design system, Home HUD, Settings, telemetry — written; CI green not yet confirmed.
- M2 SecureKeyStore (Android Keystore, AES-256-GCM), AiProvider, OpenAI-compatible streaming
  (Groq, Gemini, OpenAI, OpenRouter, DeepSeek, Custom), multi-model accounts with primary and backup routing,
  fallback only for RateLimited / Timeout / NetworkUnavailable / ServerError and never after partial output,
  voice provider settings (ElevenLabs-style base URL, key, voice ID) with a connection test — written; CI not yet confirmed.
- M3 Voice playback — not started.
- M4 Permission pages on launch (microphone, files, notifications) — not started.
- M5 Memory of user facts — not started.

## Security rules
- No API keys in source, logs, or error messages. Keys live only in SecureKeyStore (Keystore-backed AES-GCM).
- Account metadata (names, URLs, model IDs) lives in plain SharedPreferences and contains no secrets.
- Unit tests live under app/src/test only.

## Known gaps
- Provider endpoints for Gemini, OpenAI, OpenRouter, DeepSeek and ElevenLabs are not verified against live services.
- The original Groq card in Settings uses its own key slot and is separate from Models. To be merged.
- Crash on "Test connection" (earlier) has no logcat yet; generic error handling was added.
- Job for Jem (childhood friend) is unclarified and has no implementation.

## Build
- Gradle 8.9, AGP 8.5.2, Kotlin 2.0.21, Java 17, minSdk 26, compileSdk 34.
- CI: gradle wrapper generation, testDebugUnitTest, assembleDebug.
