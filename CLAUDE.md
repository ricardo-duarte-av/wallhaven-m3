# Fram3

Unofficial wallhaven.cc client. Single `:app` module, Kotlin, Compose, Material 3 Expressive.

- **Do not run Gradle locally.** The development machine is short on RAM. GitHub Actions compiles and tests.
- The application ID is `pt.aguiarvieira.Fram3` (capital F). The Kotlin package is `pt.aguiarvieira.fram3`.
- `secrets/` holds private credentials. Never commit, print or put one on a command line.
- Screens are split into `XScreen` (view model, navigation) and `XContent` (plain state and callbacks).
- **Every new screen or notable state needs a case in `ScreenshotTest`, in the same change.** These become the store screenshots.
- All text goes in `strings.xml`.
- The plan and known API quirks are in `docs/PLAN.md`; update it when a milestone moves.
