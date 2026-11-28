# J.A.R.V.I.S. PRO 3.0, Stark Edition

**Status: NOT COMPILED.** Milestone 1 source has been written but not built or tested. See [PROJECT_STATUS.md](PROJECT_STATUS.md) and [BUILD_LIMITATIONS.md](BUILD_LIMITATIONS.md).

## Overview

J.A.R.V.I.S. PRO 3.0 is a native Android assistant app written in Kotlin with Jetpack Compose. This repository is a new project built from zero. It does not reuse any JARVIS PRO 2.0 code.

Application ID: `com.jarvispro.stark`

## Milestone 1 scope

- Single-module Gradle project (Kotlin 2.0.21, AGP 8.5.2, Compose BOM 2024.09.00)
- Custom dark design system: colours, typography, shapes, spacing, glass surfaces, buttons, status indicators
- Bottom navigation: Home and Settings
- Home screen with an animated Arc Reactor (HUD A), a real battery-percentage arc, and a greeting
- Telemetry: battery level, charging state, temperature, voltage, and network link type. Values come from Android system APIs. Missing values show `--`.
- Settings: two session-only toggles (reduce motion, show telemetry). Other categories are labelled "Not yet available".
- Unit tests for telemetry formatting
- GitHub Actions workflow that runs unit tests and builds a debug APK

## Not in Milestone 1

Voice input and speech, AI providers, chat, wake word, agent mode (AccessibilityService), memory, macros, the nine Stark superpowers, Sentry Mode, Telegram, onboarding, HUD B, and persistent settings. See PROJECT_STATUS.md for the full list.

## Architecture

Single `app` module with package-level layering:

- `core/domain`: pure Kotlin models
- `core/data`: Android-backed repositories and pure formatters
- `core/designsystem`: theme and reusable Compose components
- `feature/*`: screens, ViewModels, and the HUD
- `navigation`: NavHost and bottom navigation
- `AppContainer`: manual dependency wiring

## Permissions

| Permission | Why | Status |
|---|---|---|
| `ACCESS_NETWORK_STATE` | Reads the active network link type for the telemetry tile | Declared |

No other permissions are requested in Milestone 1.

## Security

No credentials, API keys, or secrets are present in the source. The Android Keystore-backed credential store is planned for the provider milestone.

## Screenshots

None yet. Screenshots will be added after the first verified build and a physical device test.

## Building

See [SETUP.md](SETUP.md).
