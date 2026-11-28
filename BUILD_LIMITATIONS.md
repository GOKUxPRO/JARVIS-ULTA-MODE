# BUILD LIMITATIONS

**LOCAL BUILD NOT VERIFIED.** The source for Milestone 1 was written without a Gradle run, an Android SDK, or dependency downloads. Do not treat this project as compiled until GitHub Actions has run successfully.

## Not verified

1. **Dependency versions.** Versions were chosen from knowledge and not checked against Google Maven or Maven Central. Compose BOM 2024.09.00, Navigation 2.8.2, Lifecycle 2.8.6, Activity 1.9.2, Core 1.13.1, Kotlin 2.0.21, and AGP 8.5.2 are intended to be mutually compatible. Any mismatch will fail at configuration or compile time.
2. **Gradle wrapper.** `gradlew` and `gradle-wrapper.jar` are not committed. The CI workflow generates them with Gradle 8.9. A local clone needs `gradle wrapper --gradle-version 8.9` run once, or Android Studio's sync will prompt for it.
3. **Android SDK platform 34.** CI relies on the SDK preinstalled on `ubuntu-latest` and on AGP installing any missing platform automatically. This was not checked.
4. **Compose compilation.** The Compose compiler plugin is applied through `org.jetbrains.kotlin.plugin.compose`. Code was checked by reading, not by a compiler.
5. **Unit tests.** The formatter tests have not been executed.

## Known behaviour limitations

- **Reduce motion.** The option freezes the spin and breathe values, but the infinite animation clock still runs in the background. This uses some battery. A later pass should pause the transition when reduce motion is on.
- **Battery telemetry.** Values come from the sticky battery broadcast. Some devices omit temperature or voltage. Those show `--`. Charging power in watts is not computed because it is not reliably available.
- **Network telemetry.** "Link" reports the transport type of the default network. It does not confirm internet reachability.
- **Settings persistence.** Settings reset when the app process ends.
- **Voice input button.** It is disabled and labelled. It does nothing.
- **No fonts bundled.** Typography uses system sans-serif and monospace.

## Not built in Milestone 1

Onboarding, HUD B, voice engine, providers, chat, wake word, AccessibilityService, memory, macros, superpowers, Sentry Mode, Telegram. See PROJECT_STATUS.md.

## Environment

This build was written in a chat session with no shell, no filesystem, and no Android SDK. Static review was done manually. Consider the source uncompiled until the first green CI run.
