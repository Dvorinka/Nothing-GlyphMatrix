# Dot Hub — Music Visualizer Nothing Glyph Toy

A music-reactive Glyph Toy for Nothing Phone (3) and Phone (4a) Pro. Your Matrix lights up to the beat and you can switch between three visualizer styles.

## Styles

1. **Spectrum** — vertical equalizer bars across the bottom.
2. **Wave** — a ring of dots that expands and contracts with the beat.
3. **Rain** — falling drops that spawn on the bass hits.

All three styles live in a single app. Switch styles with buttons in the app or with a long-press when the toy is active.

## Compatibility

| Device | Matrix | Notes |
|:-------|:-------|:------|
| Phone (3) | 25x25 | full bars, 12-dot wave ring, many rain drops |
| Phone (4a) Pro | 13x13 | compact bars, 8-dot wave ring, fewer drops |

## How it works

- `MusicVisualizerService` runs as a Glyph Toy (`com.nothing.glyph.TOY`).
- `AudioCapture` tries to use the Android `Visualizer` (audio session 0) to read the music mix. If that is not allowed, it falls back to a generated demo beat.
- `MusicVisualsEngine` smoothes the 8 frequency bands and renders the selected style.
- The matrix updates at ~20 fps for smooth motion.
- Long-press cycles style; the app has style and size buttons for testing.

## Permissions

- `com.nothing.ketchum.permission.ENABLE` — required by Nothing SDK.
- `RECORD_AUDIO` — required by `Visualizer` to read the audio mix.

## Local testing

1. Open `Nothing-GlyphMatrix/MusicVisualizer` in Android Studio.
2. Let Gradle sync.
3. Run the app on any emulator or phone.
4. By default it uses the **demo beat** so you see the matrix animate immediately.
5. Tap **Spectrum / Wave / Rain** to switch styles.
6. Tap **Source: demo / Source: real audio** and grant permission to react to music actually playing on the phone.

## Run on a real Nothing phone

1. Build and install the APK.
2. Open the app and grant the audio permission.
3. Tap **Activate Glyph Toy** to open Nothing Settings.
4. Add **Music Visualizer** to your active Glyph Toy queue.
5. Play music — the Glyph Matrix should animate to it.

## Notes

- The `Visualizer` can only capture audio from apps that allow audio playback capture (most music apps do, some DRM-protected apps do not).
- If no music is playing or no audio can be captured, the service uses the demo beat.
- `aod_support=1` is set so it also works on Phone (4a) Pro AOD.
