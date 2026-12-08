# Contributing to Dokuha

Thank you for your interest in contributing to **Dokuha**! Please read these
guidelines before opening an issue or submitting a pull request.

## Code of Conduct

All participants are expected to follow our [Code of Conduct](CODE_OF_CONDUCT.md).

## Project Structure

Dokuha is a Kotlin Multiplatform (KMP) + Compose Multiplatform application
targeting Android and iOS. The Gradle project lives inside `UI UX/`:

- `UI UX/composeApp/src/commonMain/` — Shared UI, repositories, readers, extension runtime, and SQLDelight schema
- `UI UX/composeApp/src/androidMain/` — Android-specific platform implementations and manifest/resources
- `UI UX/composeApp/src/iosMain/` — iOS-specific platform implementations (WebKit, BackgroundTasks, Keychain, Skia)
- `UI UX/composeApp/src/commonTest/` & `androidUnitTest/` — Unit, repository, accessibility, and screenshot tests
- `UI UX/iosApp/` — Xcode project wrapper for iOS

## Getting Started

1. Fork the repository and create a branch from `main` (never commit directly to `main`):
   ```bash
   git checkout -b fix/short-description
   ```
2. Keep changes focused on a single issue or feature. Reference the issue number
   in your commit message and PR description (e.g., `Closes #123`).

## Running Checks Locally

All Gradle commands must be run from `UI UX/`:

```bash
cd "UI UX"
./gradlew :composeApp:detekt
./gradlew :composeApp:lintDebug
./gradlew :composeApp:testDebugUnitTest
./gradlew :composeApp:assembleDebug
```

If you modify `.sq` SQLDelight schema files, also ensure migrations verify cleanly
with the `Verify SQLDelight Migrations` CI workflow.

## Coding Standards

- **Kotlin & Compose Multiplatform**: Keep shared logic in `commonMain` whenever possible and maintain parity across `androidMain` and `iosMain` `expect`/`actual` implementations.
- **Coroutines**: Always rethrow `CancellationException` when catching exceptions inside `suspend` functions.
- **UI & Accessibility**:
  - Use theme-reactive tokens (`MaterialTheme.colorScheme`, `LocalGlassTokens.current`) so both **Dark** and **White** themes maintain readable contrast.
  - Keep interactive touch targets at least `48.dp` and provide `contentDescription` on icon-only controls.
- **Security & Privacy**:
  - Never commit secrets, API keys, `.env`, or keystore files.
  - Validate external URLs and untrusted extension inputs; never disable SSL verification or bypass ATS/sandbox restrictions.

## Reporting Bugs & Security Issues

- **Bugs & Feature Requests**: Search open and closed GitHub Issues first to avoid duplicates, then open an issue with clear reproduction steps, expected vs. actual behavior, and platform/commit details.
- **Security Vulnerabilities**: Do **not** post exploit details or sensitive payloads in public issues. Report security concerns privately to the maintainer (`@sujalmallick`) or open a high-level report without exploit details.

## Pull Request Checklist

- [ ] Branched from latest `main` with no merge conflicts
- [ ] `:composeApp:detekt`, `:composeApp:lintDebug`, and `:composeApp:testDebugUnitTest` pass locally
- [ ] Unit tests added or updated for behavior changes
- [ ] No unrelated refactors, dead code, or secrets included
