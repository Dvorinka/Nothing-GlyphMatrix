# GlyphWeather — Nothing Glyph Toy

Live local weather on the Nothing Phone Glyph Matrix. It fetches current conditions from Open-Meteo and shows a weather icon plus the temperature.

## Compatibility

| Device | Matrix | Display |
|:-------|:-------|:--------|
| Phone (3) | 25×25 | weather icon + two-digit temperature |
| Phone (4a) Pro | 13×13 | weather icon only |

## How it works

- `WeatherToyService` is exported as a Glyph Toy (`com.nothing.glyph.TOY`).
- It fetches current weather from the free [Open-Meteo API](https://open-meteo.com) on bind and then every 15 minutes.
- `WeatherRenderer` picks a sun, cloud, rain, snow, thunder, or fog icon based on the WMO weather code and draws the temperature in a 3×5 dot font.
- `MainActivity` has a built-in simulator, lets you enter latitude/longitude, save a location, and fetch weather manually.
- Long press can later be wired to toggle display modes.

## Permissions

- `com.nothing.ketchum.permission.ENABLE` — required by the Nothing SDK.
- `INTERNET` and `ACCESS_NETWORK_STATE` — needed to call Open-Meteo.

## Local testing

1. Open `Nothing-GlyphMatrix/GlyphWeather` in Android Studio.
2. Let Gradle sync.
3. Run the app on any emulator or phone.
4. Enter coordinates (default is London, 51.5 / -0.1) and tap **Save location**.
5. Tap **Fetch now** to see the icon and temperature on the simulator.
6. Tap **Matrix: 25×25 / Matrix: 13×13** to switch sizes.

## Run on a real Nothing phone

1. Build and install the APK.
2. Open the app, set your coordinates, and tap **Save location**.
3. Tap **Activate Glyph Toy** to open Nothing Settings.
4. Add **Weather** to your active Glyph Toy queue.

## Notes

- If the network call fails, the toy falls back to a sunny 20 °C display.
- Open-Meteo does not require an API key.
- `aod_support=1` is set so the toy also works on Phone (4a) Pro AOD.
