# Nothing Glyph

A unified Android app that bundles **10 Glyph Toys** for Nothing phones with Glyph Matrix support (Phone 3, Phone 4a Pro, etc.). Each toy has a built-in simulator so you can preview it on any phone — no Nothing device required.

## Toys

| Toy | Description |
|-----|-------------|
| **Wattage** | Live charging wattage with a lightning bolt icon. |
| **Call Status** | Calling phone animation that transitions to a BUSY sign. Reacts to real call state. |
| **Music Visualizer** | Music-reactive visualizer with Spectrum, Wave, and Rain styles. |
| **Eyes** | Playful cartoon eyes that look left, right, and blink. |
| **TD Boot** | Developer-style boot sequence with `{TD}` logo and code rain. |
| **Weather** | Live weather icon and temperature from Open-Meteo. |
| **Morse** | Flashes a stored message in Morse code. |
| **Breathing** | Meditation breathing ring with inhale/exhale rhythm (4-4 or 2-2). |
| **Waterfall** | Matrix-style falling dot rain with adjustable density. |
| **Stocks** | Top 10 stock tickers with live prices and up/down arrows. |

## Project structure

```
Nothing-GlyphMatrix/
├── app/                        # Unified Android application
│   ├── src/main/java/com/nothing/glyphmatrix/
│   │   ├── MainActivity.java              # Toy selector launcher
│   │   ├── common/MatrixSimulationView.java
│   │   ├── wattage/                       # Wattage toy + simulator
│   │   ├── callstatus/                    # Call Status toy + simulator
│   │   ├── musicvisualizer/               # Music Visualizer toy + simulator
│   │   ├── glypheyes/                     # Eyes toy + simulator
│   │   ├── tdboot/                        # TD Boot toy + simulator
│   │   ├── glyphweather/                  # Weather toy + simulator
│   │   ├── glyphmorse/                    # Morse toy + simulator
│   │   ├── glyphbreathing/                # Breathing toy + simulator
│   │   ├── matrixwaterfall/               # Waterfall toy + simulator
│   │   └── glyphstocks/                   # Stocks toy + simulator
│   ├── libs/                              # Glyph Matrix SDK (AAR)
│   └── build.gradle.kts
├── sdk/                        # Original SDK copy
├── .github/workflows/          # CI/CD: builds APK on push
├── settings.gradle.kts
├── build.gradle.kts
├── gradlew / gradlew.bat
└── README.md
```

## Download the APK

1. Go to the [Actions tab](../../actions) of this repository.
2. Click the latest **Build APK** workflow run.
3. Scroll down to **Artifacts** and download `nothing-glyph-debug-apk`.
4. Transfer the `app-debug.apk` to your phone and install it.

Alternatively, push a tag (`v1.0`) to create a GitHub Release with the APK attached.

## Build from source

### Requirements

- JDK 17
- Android SDK with platform android-35 and build-tools 35.x
- Gradle 8.13+ (the wrapper is included)

### Steps

```bash
# Set ANDROID_HOME if not already set
export ANDROID_HOME=/path/to/Android/Sdk

# Build the debug APK
./gradlew assembleDebug
```

The APK will be at `app/build/outputs/apk/debug/app-debug.apk`.

## How to use on Nothing Phone 3

### Install the app

1. Download the `app-debug.apk` (from CI artifacts or a local build).
2. On your Nothing Phone 3, open **Settings → Apps → Special app access → Install unknown apps** and allow your browser/file manager to install APKs.
3. Open the APK file and tap **Install**.

### Preview toys in the app

1. Open **Nothing Glyph** from your app drawer.
2. You'll see a list of all 10 toys. Tap any toy to open its simulator.
3. Each simulator shows a live preview of what the Glyph Matrix would display.
4. Use the on-screen buttons to change size (25×25 / 13×13), toggle modes, or adjust parameters.
5. Some toys require permissions:
   - **Call Status**: `READ_PHONE_STATE` to react to real calls.
   - **Music Visualizer**: `RECORD_AUDIO` to react to playing music.
   - **Weather / Stocks**: `INTERNET` (granted automatically) to fetch live data.

### Activate toys on the Glyph Matrix

1. Open **Settings → Glyph Interface → Glyph Toys** on your Nothing Phone 3.
   - Alternatively, tap the **"Activate Glyph Toys"** button in the app.
2. You'll see all 10 toys listed with their icons and summaries.
3. Toggle on any toy you want to activate.
4. The toy will now run on the Glyph Matrix:
   - **Long-press the Glyph button** (the dot at the top-right of the phone's back) to interact with the active toy:
     - **Wattage**: No interaction (shows live charging wattage when charging).
     - **Call Status**: Toggle between calling and busy animation.
     - **Music Visualizer**: Cycle through Spectrum / Wave / Rain styles.
     - **Eyes**: Trigger a blink.
     - **TD Boot**: Restart the boot sequence.
     - **Weather**: No interaction (cycles through weather pages automatically).
     - **Morse**: Toggle between fast and slow Morse speed.
     - **Breathing**: Toggle between 4-4 (slow) and 2-2 (fast) breathing rhythm.
     - **Waterfall**: Cycle through Low / Medium / High rain density.
     - **Stocks**: Skip to the next stock ticker.
   - Toys support **Always-on Display (AOD)** mode for reduced battery usage.

### Tips

- Only one toy can be active on the Glyph Matrix at a time.
- The simulator in the app is for preview only — it doesn't control the actual LEDs.
- **Weather**: Set your location in the Weather simulator screen (latitude/longitude) before activating. Default is London.
- **Morse**: Type your message in the Morse simulator screen before activating. Default is "HELLO".
- **Music Visualizer**: Play music on your phone (Spotify, YouTube Music, etc.) and the toy will react to it. If no permission is granted, it uses a demo beat.
- **Stocks**: Fetches top 10 US tech stocks (AAPL, MSFT, GOOGL, etc.) every 5 minutes using the Yahoo Finance API.

## CI/CD

The GitHub Actions workflow (`.github/workflows/build-apk.yml`) automatically builds a debug APK on every push to `main`/`master` and on pull requests. Pushing a tag (`v*`) creates a GitHub Release with the APK attached.

## License

The project's original source code is licensed under the MIT License — see [LICENSE](LICENSE).

This license does **not** cover the proprietary Nothing Glyph Matrix SDK (`sdk/glyph-matrix-sdk-2.0.aar` and `app/libs/glyph-matrix-sdk-2.0.aar`). Those files are © Nothing Technology Limited and are governed by Nothing's Glyph SDK End User License Agreement (see upstream [LICENSE.md](https://github.com/Nothing-Developer-Programme/GlyphMatrix-Developer-Kit/blob/main/LICENSE.md)), which restricts redistribution and commercial use without Nothing's prior written permission. No rights to the SDK are granted by this repository's MIT license.

## Disclaimer

`sdk/glyph-matrix-sdk-2.0.aar` and `app/libs/glyph-matrix-sdk-2.0.aar` are unmodified copies of the official Nothing Glyph Matrix SDK, committed only so the project builds out of the box. Every APK built from this repository includes the SDK. Do not distribute such APKs unless Nothing has given you written permission that covers redistribution.
