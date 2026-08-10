# Contributing to Nothing Glyph

Thanks for your interest in contributing!

## How to contribute

1. Fork the repository.
2. Create a feature branch (`git checkout -b feature/my-cool-glyph`).
3. Make your changes in the relevant app module under `WattageIndicator`, `GlyphWeather`, etc.
4. Build and test on a Nothing Phone (1/2/2a) with Glyph support.
5. Commit your changes with a clear message.
6. Open a pull request.

## Code style

- Keep matrix effects crisp and centered.
- Use `Paint` with `setAntiAlias(false)`, `setFilterBitmap(false)`, `setDither(false)` unless the effect genuinely needs smoothing.
- Avoid global brightness pulsing unless the effect explicitly uses fades.
- Target both the 25x25 and 13x13 Glyph matrix layouts where possible.

## Adding a new Glyph app

1. Create a new folder next to the existing apps.
2. Copy the `WattageIndicator` structure and update `app/build.gradle.kts` package names.
3. Add `includeBuild("<YourApp>")` to the root `settings.gradle.kts`.
4. Add a `README.md` describing the app.

## Issues

Please use the issue templates when reporting bugs or requesting features.
