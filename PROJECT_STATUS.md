# PROJECT STATUS

**Overall: NOT COMPILED.** No build or test has been verified. The status of GitHub Actions is unknown until the first workflow run completes.

Status vocabulary: IMPLEMENTED AND TESTED · IMPLEMENTED BUT NOT TESTED · PARTIALLY IMPLEMENTED · NOT IMPLEMENTED · BLOCKED BY ENVIRONMENT · REQUIRES PHYSICAL DEVICE TESTING

## Milestone 1: Foundation and Premium UI

| Item | Status | Notes |
|---|---|---|
| Gradle project structure (settings, root, app) | IMPLEMENTED BUT NOT TESTED | Versions chosen from knowledge, not verified against Maven. |
| Gradle wrapper | BLOCKED BY ENVIRONMENT | Not committed. CI generates it with `gradle wrapper --gradle-version 8.9`. |
| AndroidManifest and application entry point | IMPLEMENTED BUT NOT TESTED | Single launcher activity. |
| Launcher icon (adaptive vector) | IMPLEMENTED BUT NOT TESTED | Vector drawable, no raster assets. |
| Design system (colours, type, shapes, spacing, theme) | IMPLEMENTED BUT NOT TESTED | |
| Reusable components (glass surface, button, icon button, status indicator, section header) | IMPLEMENTED BUT NOT TESTED | `JarvisIconButton` is defined but not used yet. |
| Navigation (Home and Settings bottom bar) | IMPLEMENTED BUT NOT TESTED | String routes. Type-safe routes are deferred. |
| Arc Reactor HUD A | IMPLEMENTED BUT NOT TESTED | Visual quality requires REQUIRES PHYSICAL DEVICE TESTING. Touch and drag interaction and the audio spectrum are not implemented. |
| Battery telemetry (system broadcast, no permission) | IMPLEMENTED BUT NOT TESTED | Live behaviour requires REQUIRES PHYSICAL DEVICE TESTING. |
| Network link telemetry | IMPLEMENTED BUT NOT TESTED | Reports link type only, not validated internet access. |
| Home screen | IMPLEMENTED BUT NOT TESTED | |
| Settings screen | PARTIALLY IMPLEMENTED | Two toggles, session-only. Other categories are labelled unavailable. |
| Settings persistence | NOT IMPLEMENTED | Planned with DataStore. |
| Telemetry formatter unit tests | IMPLEMENTED BUT NOT TESTED | Runs in CI only. |
| GitHub Actions debug APK workflow | IMPLEMENTED BUT NOT TESTED | First run pending. |
| Onboarding | NOT IMPLEMENTED | Listed in Milestone 1 of the spec but deferred to keep this build verifiable. |
| HUD B (Iron Suit hologram) | NOT IMPLEMENTED | Original artwork not yet created. |
| Compose UI tests | NOT IMPLEMENTED | |

## Decisions

- **Single Gradle module.** The spec's `core/*` and `feature/*` modules are packages inside `app` for now. Splitting into modules adds build complexity before any code needs isolation.
- **Manual DI via `AppContainer`.** Koin is deferred until more dependencies exist.
- **Settings held in memory.** The spec requires persistence. It is deferred so that the first build contains no storage code that could fail.
- **Greeting uses device local time only.** No location is read.

## Next milestone (Milestone 2): AI system

Provider interface, Groq first, Keystore-backed key storage, real connection test, model selection, streaming chat. Start only after this milestone builds in GitHub Actions and the APK installs on a device.

## Change log

- Milestone 1 source written (not compiled).
