# Nothing Glyph

A collection of **Glyph Toys / mini apps** for Nothing phones, all sharing the official Nothing Glyph Matrix SDK in a single workspace.

> **Note:** These apps are independent toy projects bundled with a local copy of the official `glyph-matrix-sdk-2.0.aar` for easy building.

## Apps

| App | Description |
|-----|-------------|
| `WattageIndicator` | Live charging wattage display with a lightning icon. |
| `GlyphCallStatus` | Incoming call animation that transitions to a BUSY sign. |
| `MusicVisualizer` | Music-reactive visualizer with Spectrum, Wave, and Rain styles. |
| `GlyphEyes` | Playful cartoon eyes that look left, right, and blink. |
| `TDBoot` | Developer-style boot sequence with `{TD}` logo and code rain. |
| `GlyphWeather` | Live weather icon and temperature from Open-Meteo. |
| `GlyphMorse` | Flashes a stored message in Morse code. |
| `GlyphBreathing` | Meditation breathing ring with inhale/exhale rhythm. |
| `MatrixWaterfall` | Matrix-style falling dot rain. |
| `GlyphStocks` | Stock ticker with symbol and price on the Glyph Matrix. |

## Project structure

```
Nothing-GlyphMatrix/
├── sdk/                        # Shared Nothing Glyph Matrix SDK (AAR)
├── WattageIndicator/           # Composite Gradle build for each app
├── GlyphCallStatus/
├── GlyphEyes/
├── GlyphMorse/
├── GlyphStocks/
├── GlyphWeather/
├── GlyphBreathing/
├── MatrixWaterfall/
├── MusicVisualizer/
├── TDBoot/
├── settings.gradle.kts         # Root composite workspace
├── build.gradle.kts
├── gradlew / gradlew.bat
└── README.md
```

## Requirements

- Android Studio (Koala or newer recommended)
- JDK 17 or 21
- A Nothing Phone with Glyph Matrix support (or use the in-app simulators)
- Android SDK API 33+

## Build

From the root workspace:

```bash
./gradlew :<AppName>:app:assembleDebug
```

For example:

```bash
./gradlew :WattageIndicator:app:assembleDebug
```

Each app is an `includeBuild` (composite build), so you can also open an individual app folder in Android Studio.

## Add a new app

1. Create a new folder under the workspace.
2. Copy the `WattageIndicator` project structure.
3. Reference the SDK in `app/build.gradle.kts`:
   ```kotlin
   implementation(files("${rootProject.projectDir.parentFile}/sdk/glyph-matrix-sdk-2.0.aar"))
   ```
4. Add `includeBuild("<YourApp>")` to the root `settings.gradle.kts`.

## License

This project is licensed under the MIT License — see [LICENSE](LICENSE) for details.

## Disclaimer

`sdk/glyph-matrix-sdk-2.0.aar` is a copy of the official Nothing Glyph Matrix SDK. It is included here only to make the project build out of the box; all rights to the SDK remain with Nothing Technology Limited.
