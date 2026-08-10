# GlyphMorse — Nothing Glyph Toy

A Glyph Toy that flashes a short text message in Morse code on the Nothing Phone (3) and Phone (4a) Pro Glyph Matrix.

- Package: `com.nothing.glyphmatrix.glyphmorse`
- App name: **GlyphMorse**
- Toy name: **Morse**

It also includes a **built-in simulator** so you can test the Morse rendering on any Android phone or emulator without owning a Nothing device.

## Compatibility

| Device | Matrix | Dot size | Dash length |
|:-------|:-------|:---------|:------------|
| Phone (3) | 25x25 | 3x3 | 9 pixels |
| Phone (4a) Pro | 13x13 | 1x1 | 5 pixels |

## Morse timing

The service advances one Morse "unit" per update:

- dot = 1 unit
- dash = 3 units
- gap within a letter = 1 unit
- gap between letters = 3 units
- gap between words = 7 units

Speed:

- fast = 150 ms per unit
- slow = 300 ms per unit

Long-press the Glyph Toy to toggle between fast and slow.

## How it works

- `MorseToyService` is exported as a Glyph Toy (`com.nothing.glyph.TOY`).
- On bind it reads the stored message and speed from `SharedPreferences`, builds a per-unit Morse symbol list with `MorseMapper`, and starts the flashing loop.
- `MorseRenderer` draws the current symbol (dot, dash, or blank) as a dot-matrix bitmap at the exact Glyph Matrix resolution.
- `GlyphMatrixManager` renders the bitmap frame on the physical LEDs.
- `MainActivity` has a live simulator, message input, speed toggle, play/pause, size toggle, and a button to open the Nothing Glyph Toys manager.

## Local testing (no Nothing phone needed)

1. Open `Nothing-GlyphMatrix/GlyphMorse` in Android Studio.
2. Let Gradle sync (it may take a few minutes the first time).
3. Run the app on any Android emulator or phone.
4. On the main screen:
   - Enter a message in the text field (default is `TD`).
   - Tap **Play** / **Pause** to control the simulator.
   - Tap **Speed: fast** / **Speed: slow** to change the Morse speed.
   - Tap **Matrix: 25×25 / Matrix: 13×13** to switch between Phone (3) and Phone (4a) Pro resolutions.

This lets you verify the dot/dash sizes, spacing, and timing before installing it on a real Nothing phone.

## Run on a real Nothing phone

1. Open the project in Android Studio.
2. Build and install the APK on a Phone (3) or Phone (4a) Pro.
3. Open the app and tap **Activate Glyph Toy** to jump to Nothing Settings.
4. Add **Morse** to your active Glyph Toy queue.

## Quick Android Studio walkthrough

1. **Start Android Studio** → choose **Open** (not *New Project*).
2. Navigate to `GlyphMorse` and click **OK**.
3. Wait for the bottom status bar to say **Sync finished**.
4. Click the **Device Manager** icon (or `Tools → Device Manager`):
   - If you have a real phone: enable **USB debugging** on the phone and plug it in.
   - Otherwise: click **Create Device**, pick a Pixel phone with API 33 or higher, then download the system image.
5. Click the green **Run** button (▶) next to the device selector.
6. The app installs and the simulator screen appears.

## Notes

- The default message is `TD`. Change it in the app and the Glyph Toy will use the new message on its next bind.
- `aod_support=1` is declared in `AndroidManifest.xml`, so the toy can also work as an Always-on Glyph Toy with a 60-second AOD update interval.
- Long-pressing the toy toggles the speed between fast and slow.
