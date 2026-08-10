# GlyphBreathing — Nothing Glyph Toy

A calming breathing Glyph Toy for the Nothing Phone (3) and Phone (4a) Pro Glyph Matrix.

It draws a slow, expanding and contracting ring to guide inhales and exhales. The default rhythm is a relaxing **4-4 cycle** (4 seconds inhale, 4 seconds exhale). A **long press** on the Glyph Interface toggles to a faster **2-2 cycle**.

It also includes a **built-in simulator** so you can test the animation on any Android phone or emulator without owning a Nothing device.

## Compatibility

| Device | Matrix | Display |
|:-------|:-------|:--------|
| Phone (3) | 25x25 | full ring + 4 fading corner guide dots |
| Phone (4a) Pro | 13x13 | compact ring |

## How it works

- `BreathingToyService` is exported as a Glyph Toy (`com.nothing.glyph.TOY`).
- It updates the Glyph Matrix every **50 ms** for smooth animation.
- In Always-on Glyph (AOD) mode, the display updates once every **60 seconds**.
- The 8-second default cycle is split into:
  - **Inhale (4 s):** ring expands and brightens.
  - **Exhale (4 s):** ring contracts and dims.
- `BreathingRenderer` draws an unfilled ring on a bitmap sized to the exact Glyph Matrix resolution.
  - On the 25x25 matrix, four small corner guide dots are also drawn at a lower brightness.
- `MainActivity` runs a local matrix simulator, shows the current phase (`Inhale` / `Exhale`), lets you toggle 25x25 / 13x13, and opens the Glyph Toys manager.

## Local testing (no Nothing phone needed)

1. Open `Nothing-GlyphMatrix/GlyphBreathing` in Android Studio.
2. Let Gradle sync (it may take a few minutes the first time).
3. Run the app on any Android emulator or phone.
4. On the main screen:
   - The black square shows the dot-matrix preview.
   - Tap **Matrix: 25×25 / Matrix: 13×13** to switch between Phone (3) and Phone (4a) Pro resolutions.
   - Watch the ring expand on `Inhale` and contract on `Exhale`.
   - **Long-press** the preview to toggle between **4-4** and **2-2** rhythm.

This lets you verify the ring rendering, fading corner dots, brightness ramp, and rhythm toggle before installing it on a real Nothing phone.

## Run on a real Nothing phone

1. Open the project in Android Studio.
2. Build → install the APK on a Phone (3) or Phone (4a) Pro.
3. Open the app and tap **Activate Glyph Toy** to jump to Nothing Settings.
4. Add **Breathe** to your active Glyph Toy queue.
5. Long-press the Glyph Interface while the toy is running to toggle between the slow and fast rhythm.

## Quick Android Studio walkthrough

1. **Start Android Studio** → choose **Open** (not *New Project*).
2. Navigate to `GlyphBreathing` and click **OK**.
3. Wait for the bottom status bar to say **Sync finished**.
4. Click the **Device Manager** icon (or `Tools → Device Manager`):
   - If you have a real phone: enable **USB debugging** on the phone and plug it in.
   - Otherwise: click **Create Device**, pick a Pixel phone with API 33 or higher, then download the system image.
5. Click the green **Run** button (▶) next to the device selector.
6. The app installs and the simulator screen appears.

## Notes

- `aod_support=1` is declared in `AndroidManifest.xml` so the toy also works on Phone (4a) Pro as an Always-on Glyph Toy.
- The rhythm preference is shared between `MainActivity` and `BreathingToyService`, so the simulator and the actual Glyph Toy stay in sync.
