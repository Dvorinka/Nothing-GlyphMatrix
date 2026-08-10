# Wattage Indicator — Nothing Glyph Toy

A Glyph Toy that shows the live charging wattage on the Nothing Phone (3) and Phone (4a) Pro Glyph Matrix, with a pulsing brightness animation.

It also includes a **built-in simulator** so you can test the rendering on any Android phone or emulator without owning a Nothing device.

## Compatibility

| Device | Matrix | Display |
|:-------|:-------|:--------|
| Phone (3) | 25x25 | e.g. `30W` (large) |
| Phone (4a) Pro | 13x13 | e.g. `30W` (compact) |

## How it works

- `WattageToyService` is exported as a Glyph Toy (`com.nothing.glyph.TOY`).
- It reads `BatteryManager.EXTRA_VOLTAGE` and `BATTERY_PROPERTY_CURRENT_NOW` to compute `P = |V * I|` in watts.
- `WattageRenderer` draws the number, a small lightning bolt, and the `W` unit as a dot-matrix bitmap sized to the exact Glyph Matrix resolution (number on top, lightning on the right, `W` underneath).
- `GlyphMatrixManager` renders the bitmap frame by frame on the physical LEDs.
- `MainActivity` has a live simulator and a button to open the Nothing Glyph Toys manager.

## Local testing (no Nothing phone needed)

1. Open `Nothing-GlyphMatrix/WattageIndicator` in Android Studio.
2. Let Gradle sync (it may take a few minutes the first time).
3. Run the app on any Android emulator or phone.
4. On the main screen:
   - The black square shows the dot-matrix preview with the same animation the real Glyph Matrix would use.
   - Tap **Matrix: 25×25 / Matrix: 13×13** to switch between Phone (3) and Phone (4a) Pro resolutions.
   - Drag the slider to simulate different wattages (`0W` – `100W`).
   - Tap **Using simulation / Using real battery** to switch to live battery data.

This lets you verify the layout, font, brightness pulse, and battery math before installing it on a real Nothing phone.

## Run on a real Nothing phone

1. Open the project in Android Studio.
2. Build → install the APK on a Phone (3) or Phone (4a) Pro.
3. Open the app and tap **Activate Glyph Toy** to jump to Nothing Settings.
4. Add **Wattage** to your active Glyph Toy queue.

## Quick Android Studio walkthrough

1. **Start Android Studio** → choose **Open** (not *New Project*).
2. Navigate to `WattageIndicator` and click **OK**.
3. Wait for the bottom status bar to say **Sync finished**.
4. Click the **Device Manager** icon (or `Tools → Device Manager`):
   - If you have a real phone: enable **USB debugging** on the phone and plug it in.
   - Otherwise: click **Create Device**, pick a Pixel phone with API 33 or higher, then download the system image.
5. Click the green **Run** button (▶) next to the device selector.
6. The app installs and the simulator screen appears.

## Notes

- `aod_support=1` is declared in `AndroidManifest.xml` so the toy also works on Phone (4a) Pro as an Always-on Glyph Toy.
- When the phone is not plugged in, the toy displays `0W`.
- On an emulator, `BATTERY_PROPERTY_CURRENT_NOW` usually returns `0`, so the real-battery mode shows `0W`. Use the slider to simulate values.
