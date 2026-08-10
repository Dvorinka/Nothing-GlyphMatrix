# Matrix Waterfall — Nothing Glyph Toy

A Glyph Toy that displays a Matrix-style digital rain on the Nothing Phone (3) and Phone (4a) Pro Glyph Matrix.

It also includes a **built-in simulator** so you can test the rendering on any Android phone or emulator without owning a Nothing device.

## Compatibility

| Device | Matrix | Streams |
|:-------|:-------|:--------|
| Phone (3) | 25x25 | 8–12 drops of length 2–6 |
| Phone (4a) Pro | 13x13 | 3–5 drops of length 2–6 |

## How it works

- `WaterfallToyService` is exported as a Glyph Toy (`com.nothing.glyph.TOY`).
- `WaterfallRenderer` animates white drops that fall from the top of the matrix, each with a bright head and a fading trail of dimmer pixels.
- Drops spawn with random `x`, speed and length, and reset to the top once they pass the bottom.
- `GlyphMatrixManager` renders the bitmap frame by frame on the physical LEDs.
- `MainActivity` has a live simulator and a button to open the Nothing Glyph Toys manager.

## Controls

- **Density toggle / long press** — cycles through Low, Medium and High stream density.
  - 25x25: Low = 8, Medium = 10, High = 12 simultaneous streams.
  - 13x13: Low = 3, Medium = 4, High = 5 simultaneous streams.
- **Size toggle** — switches between Phone (3) 25×25 and Phone (4a) Pro 13×13 resolutions.
- **Activate Glyph Toy** — opens Nothing Settings → Glyph Interface → Glyph Toys.

## Local testing (no Nothing phone needed)

1. Open `Nothing-GlyphMatrix/MatrixWaterfall` in Android Studio.
2. Let Gradle sync (it may take a few minutes the first time).
3. Run the app on any Android emulator or phone.
4. On the main screen:
   - The black square shows the dot-matrix preview with the same animation the real Glyph Matrix would use.
   - Tap **Density: Low / Medium / High** to change rain density.
   - Tap **Matrix: 25×25 / Matrix: 13×13** to switch resolution.
   - Long press the preview to cycle density.

This lets you verify the layout, falling speed and density before installing it on a real Nothing phone.

## Run on a real Nothing phone

1. Open the project in Android Studio.
2. Build → install the APK on a Phone (3) or Phone (4a) Pro.
3. Open the app and tap **Activate Glyph Toy** to jump to Nothing Settings.
4. Add **Waterfall** to your active Glyph Toy queue.

## Quick Android Studio walkthrough

1. **Start Android Studio** → choose **Open** (not *New Project*).
2. Navigate to `MatrixWaterfall` and click **OK**.
3. Wait for the bottom status bar to say **Sync finished**.
4. Click the **Device Manager** icon (or `Tools → Device Manager`):
   - If you have a real phone: enable **USB debugging** on the phone and plug it in.
   - Otherwise: click **Create Device**, pick a Pixel phone with API 33 or higher, then download the system image.
5. Click the green **Run** button (▶) next to the device selector.
6. The app installs and the simulator screen appears.

## Notes

- `aod_support=1` is declared in `AndroidManifest.xml` so the toy also works on Phone (4a) Pro as an Always-on Glyph Toy.
- Service update interval is **80 ms** for smooth falling animation; AOD update interval is **60 s**.
- Long press on the Glyph button cycles density when the toy is active.
