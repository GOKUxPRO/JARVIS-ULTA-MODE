# PROJECT STATUS

**Overall: NOT COMPILED.** Milestone 2 source is written but not built. Nothing here is verified until a GitHub Actions run is green.

Status vocabulary: IMPLEMENTED AND TESTED · IMPLEMENTED BUT NOT TESTED · PARTIALLY IMPLEMENTED · NOT IMPLEMENTED · BLOCKED BY ENVIRONMENT · REQUIRES PHYSICAL DEVICE TESTING

## Milestone 2: Secure AI foundation

| Item | Status | Notes |
|---|---|---|
| SecureKeyStore (Keystore AES-256-GCM) | IMPLEMENTED BUT NOT TESTED | Keystore behaviour requires REQUIRES PHYSICAL DEVICE TESTING. Blob codec has JVM tests. |
| AiProvider interface and error model | IMPLEMENTED BUT NOT TESTED | Extensible for future providers. |
| GroqProvider: list models / connection test | IMPLEMENTED BUT NOT TESTED | Endpoint `GET /openai/v1/models`. Not verified against live Groq docs in this build. |
| GroqProvider: single completion | IMPLEMENTED BUT NOT TESTED | Endpoint `POST /openai/v1/chat/completions`, stream=false. Not verified live. |
| GroqProvider: SSE streaming | IMPLEMENTED BUT NOT TESTED | Parsing is unit tested. Live stream requires REQUIRES PHYSICAL DEVICE TESTING. |
| HTTP error mapping (401/403/429/4xx/5xx) | IMPLEMENTED AND TESTED | Pure function tests in CI once the run is green. Not yet run. |
| Timeouts and network failures | IMPLEMENTED BUT NOT TESTED | Connect 15s, read 60s, write 15s. Mapped to user messages. |
| Settings: Groq key save / delete (masked) | IMPLEMENTED BUT NOT TESTED | Key never returned to UI state. |
| Settings: model ID and selection from list | IMPLEMENTED BUT NOT TESTED | No model ID is hardcoded. |
| Settings: connection test with loading / success / failure | IMPLEMENTED BUT NOT TESTED | Uses the saved key. |
| Chat screen wired to streaming | NOT IMPLEMENTED | Placeholder. `stream()` is ready for it. |
| Model screen (separate tab) | NOT IMPLEMENTED | Placeholder. Groq config currently lives in Settings. |
| Compose UI tests | NOT IMPLEMENTED | |

## Step 1: Navigation and UI redesign (carried over)

| Item | Status | Notes |
|---|---|---|
| Four-tab bottom navigation (HOME, CHAT, MODEL, SETTINGS) | IMPLEMENTED BUT NOT TESTED | Custom bar with selection glow. |
| Home HUD redesign | IMPLEMENTED BUT NOT TESTED | Visual quality requires REQUIRES PHYSICAL DEVICE TESTING. |
| Permission and battery status display | IMPLEMENTED BUT NOT TESTED | Read-only. Microphone is not requested yet. |
| Settings persistence (session toggles) | NOT IMPLEMENTED | Planned. |

## Milestone 1 (carried over)

Gradle project, manifest, application entry point, design system, Arc Reactor HUD A, telemetry formatter, GitHub Actions debug APK workflow. CI has not yet been confirmed green.

## Dependency changes in Milestone 2

- Added `com.squareup.okhttp3:okhttp:4.12.0` (implementation).
- Added `org.json:json:20240303` (testImplementation only).

## Decisions

- **OkHttp over Ktor.** Smaller surface; streaming reads via the OkHttp body source.
- **No hardcoded model IDs.** Connection test lists IDs from the provider.
- **Keys never in UI state.** The Settings screen only knows whether a key is saved.
- **Model ID stored in plain preferences.** It is not secret.
- **Chat UI deferred.** The provider streams; the screen is wired in the next step.

## Next step

1. Confirm Step 1 CI is green.
2. Confirm Milestone 2 CI is green.
3. Install on a device and test: save key, connection test, model list, delete key.
4. Then wire ChatScreen to `stream()`.

## Change log

- Milestone 2 source written (not compiled).
- Step 1: four-tab navigation, Home redesign, Settings redesign, Chat and Model placeholders (not compiled).
- Milestone 1 source written (not compiled).