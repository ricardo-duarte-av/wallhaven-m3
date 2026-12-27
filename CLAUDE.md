# Fram3

Unofficial wallhaven.cc client. Single `:app` module, Kotlin, Compose, Material 3 Expressive.

- **Do not run Gradle locally.** The development machine is short on RAM. GitHub Actions compiles and tests.
- The application ID and the Kotlin package are both `pt.aguiarvieira.fram3`, all lowercase. Google Play has it registered that way, so never change it.
- `secrets/` holds private credentials. Never commit, print or put one on a command line.
- Screens are split into `XScreen` (view model, navigation) and `XContent` (plain state and callbacks).
- **Every new screen or notable state needs a case in `ScreenshotTest`, in the same change.** These become the store screenshots.
- All text goes in `strings.xml`, with its Portuguese (Portugal) translation in `values-pt/strings.xml` in the same change. Use whole sentences with placeholders, never pieces joined in code: Google translates the rest from the English file. A new `values-*` folder also needs a line in `xml/locales_config.xml`.
- `ScreenshotTest` also runs accessibility checks. Fix what they find instead of suppressing it.
- The plan and known API quirks are in `docs/PLAN.md`; update it when a milestone moves.
- **Keep the README feature list current in the same push as the feature.** CI fills in the parts between `<!-- name:start -->` markers; don't edit those.
- CI commits to `main` after each push (README, screenshots), so pull with rebase before pushing.
