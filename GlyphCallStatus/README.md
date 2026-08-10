# Glyph Call Status — Nothing Glyph Toy

A Glyph Toy for Nothing Phone (3) and Phone (4a) Pro that shows a **calling phone** animation and transitions to a **BUSY** sign — a fun way to shush people when you're on a call.

## Compatibility

| Device | Matrix | Display |
|:-------|:-------|:--------|
| Phone (3) | 25x25 | phone + radiating dots, then full `BUSY` text |
| Phone (4a) Pro | 13x13 | compact phone + dots, then `BUSY` in a 2x2 grid |

## How it works

- `CallStatusToyService` is exported as a Glyph Toy (`com.nothing.glyph.TOY`).
- With `READ_PHONE_STATE` permission it listens to the phone's call state:
  - **Ringing** → calling phone animation.
  - **Off-hook** (in a call) → `BUSY` sign.
  - **Idle** → dim phone.
- If the permission is not granted, the toy still works in demo mode, auto-cycling between calling and BUSY.
- `CallStatusRenderer` draws a 5×5 phone handset, pulsing wave dots, and 3×5 `BUSY` letters.
- `MainActivity` has a live simulator with buttons for **Idle / Calling / Busy**, a 25×25 / 13×13 toggle, and a permission button.

## Local testing (no Nothing phone needed)

1. Open `Nothing-GlyphMatrix/GlyphCallStatus` in Android Studio.
2. Let Gradle sync.
3. Run the app on any Android emulator or phone.
4. On the main screen:
   - Tap **Idle / Calling / Busy** to preview each state.
   - Tap **Matrix: 25×25 / Matrix: 13×13** to switch between Phone (3) and Phone (4a) Pro resolutions.
   - Tap **Using simulation / Using real call state** to make the preview react to the phone's actual call state.

The simulator cycles through calling → BUSY → calling automatically unless real call state is enabled.

## Run on a real Nothing phone

1. Open the project in Android Studio.
2. Build → install the APK on a Phone (3) or Phone (4a) Pro.
3. Open the app and grant the phone-state permission.
4. Tap **Activate Glyph Toy** to jump to Nothing Settings.
5. Add **Call Status** to your active Glyph Toy queue.

## Quick Android Studio walkthrough

1. **Start Android Studio** → choose **Open**.
2. Navigate to `GlyphCallStatus` and click **OK**.
3. Wait for the bottom status bar to say **Sync finished**.
4. Click the **Device Manager** icon (or `Tools → Device Manager`):
   - If you have a real phone: enable **USB debugging** and plug it in.
   - Otherwise: click **Create Device**, pick a Pixel phone with API 33 or higher, then download the system image.
5. Click the green **Run** button (▶) next to the device selector.

## Notes

- `aod_support=1` is declared in `AndroidManifest.xml` so the toy also works on Phone (4a) Pro as an Always-on Glyph Toy.
- On an emulator there is no real call state, so the real-call-state mode behaves like idle. Use the buttons or the auto-cycle demo.
- The long-press event in the toy service toggles between calling and BUSY manually.
