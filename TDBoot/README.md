# TD Boot — Nothing Glyph Toy

A polished developer-themed boot sequence for the Nothing Glyph Matrix. It is also a subtle branded "business card" for **tdvorak.dev**.

## Animation sequence

1. **Cursor blink** — a blinking prompt cursor.
2. **Type `T`** — the letter `T` appears.
3. **Type `D`** — `TD` is now visible.
4. **Wrap in braces** — becomes `{TD}` (25×25 only; 13×13 stays on `TD`).
5. **Loading** — a progress bar fills and a spinner rotates.
6. **Ready** — the logo pulses and an "OK" dot appears.
7. **Reboot** — a soft fade-out, then the loop restarts.

On the **25×25** matrix a subtle code-rain falls in the background while the boot runs.

## Compatibility

| Device | Matrix | Display |
|:-------|:-------|:--------|
| Phone (3) | 25×25 | full `{TD}` + rain + progress bar |
| Phone (4a) Pro | 13×13 | compact `TD` + progress bar + OK dot |

## Local testing

1. Open `Nothing-GlyphMatrix/TDBoot` in Android Studio.
2. Let Gradle sync.
3. Run the app on any Android emulator or phone.
4. The preview will cycle through the boot sequence.
5. Tap **Restart** to reset the sequence.
6. Tap **Matrix: 25×25 / Matrix: 13×13** to see both form factors.

## Run on a real Nothing phone

1. Build and install the APK.
2. Open the app and tap **Activate Glyph Toy**.
3. Add **TD Boot** to your active Glyph Toy queue.
4. Long-press the Glyph button to restart the boot sequence.
