# GlyphEyes — Nothing Glyph Toy

Playful cartoon eyes for the Nothing Phone Glyph Matrix. The eyes look left, right, and straight ahead in a loop, and occasionally blink.

## Compatibility

| Device | Matrix | Display |
|:-------|:-------|:--------|
| Phone (3) | 25x25 | two large 10x10 eyes with moving pupils |
| Phone (4a) Pro | 13x13 | two small 5x5 eyes with moving pupils |

## How it works

- `GlyphEyesService` is exported as a Glyph Toy (`com.nothing.glyph.TOY`).
- `EyesRenderer` draws two oval eyes and a pupil dot that shifts left, center, right, center.
- A blink happens every 12–32 frames.
- `MainActivity` has a live simulator and a button to open the Nothing Glyph Toys manager.
- Long-press on the Glyph triggers a blink.

## Local testing

1. Open `Nothing-GlyphMatrix/GlyphEyes` in Android Studio.
2. Let Gradle sync.
3. Run the app on any Android emulator or phone.
4. The black square shows the eyes looking around.
5. Tap **Blink** to force a blink.
6. Tap **Matrix: 25×25 / Matrix: 13×13** to switch between Phone (3) and Phone (4a) Pro resolutions.

## Run on a real Nothing phone

1. Build and install the APK.
2. Open the app and tap **Activate Glyph Toy**.
3. Add **Eyes** to your active Glyph Toy queue.

## Notes

- `aod_support=1` is set so it also works on Phone (4a) Pro as an Always-on Glyph Toy.
- The long-press event in the service forces a blink.
