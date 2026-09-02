package com.nothing.glyphmatrix.glyphweather;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;

/**
 * Renders weather data as a dot-matrix bitmap sized to the target Glyph Matrix
 * (25x25 for Phone (3), 13x13 for Phone (4a) Pro).
 *
 * On 25x25 the display cycles through multiple "pages" of data, each shown for
 * a few seconds:
 *  Page 0: Weather icon + temperature (e.g. sun + 23°C)
 *  Page 1: Humidity icon + percentage (e.g. drop + 65%)
 *  Page 2: Wind icon + speed (e.g. arrow + 12 km/h)
 *  Page 3: UV icon + index (e.g. sun + 5)
 *  Page 4: Sun icon + sunrise/sunset times
 *
 * Icons are drawn procedurally and animated. Supports loading and error states.
 */
public class WeatherRenderer {

    // 3x5 dot patterns for 0-9 and minus.
    private static final int[][] DIGITS = {
            {0b111, 0b101, 0b101, 0b101, 0b111}, // 0
            {0b010, 0b110, 0b010, 0b010, 0b111}, // 1
            {0b111, 0b001, 0b111, 0b100, 0b111}, // 2
            {0b111, 0b001, 0b111, 0b001, 0b111}, // 3
            {0b101, 0b101, 0b111, 0b001, 0b001}, // 4
            {0b111, 0b100, 0b111, 0b001, 0b111}, // 5
            {0b111, 0b100, 0b111, 0b101, 0b111}, // 6
            {0b111, 0b001, 0b001, 0b010, 0b010}, // 7
            {0b111, 0b101, 0b111, 0b101, 0b111}, // 8
            {0b111, 0b101, 0b111, 0b001, 0b111}, // 9
            {0b000, 0b000, 0b111, 0b000, 0b000}, // - (minus)
    };

    // 3x5 letters for unit labels.
    private static final int[][] LETTER_C = {
            {0, 1, 1}, {1, 0, 0}, {1, 0, 0}, {1, 0, 0}, {0, 1, 1},
    };
    private static final int[][] LETTER_F = {
            {1, 1, 1}, {1, 0, 0}, {1, 1, 0}, {1, 0, 0}, {1, 0, 0},
    };
    private static final int[][] LETTER_H = {
            {1, 0, 1}, {1, 0, 1}, {1, 1, 1}, {1, 0, 1}, {1, 0, 1},
    };
    // "%" as a small 5x5 pattern.
    private static final int[][] PERCENT = {
            {1, 0, 0, 0, 1},
            {0, 0, 0, 1, 0},
            {0, 0, 1, 0, 0},
            {0, 1, 0, 0, 0},
            {1, 0, 0, 0, 1},
    };
    // Colon ":" for time display.
    private static final int[][] COLON = {
            {0, 0, 0},
            {0, 1, 0},
            {0, 0, 0},
            {0, 1, 0},
            {0, 0, 0},
    };

    private static final int CHAR_W = 3;
    private static final int CHAR_H = 5;
    private static final int DIGIT_GAP = 1;

    private static final int ICON_W = 11;
    private static final int ICON_H = 11;

    // How many frames per page before switching (at ~4fps that's ~3.75s per page).
    private static final int FRAMES_PER_PAGE = 15;
    private static final int PAGE_COUNT = 5;

    private boolean mUnitCelsius = true;
    private int mPage = 0;
    private int mFrameInPage = 0;

    public void setUnitCelsius(boolean celsius) {
        mUnitCelsius = celsius;
    }

    public boolean isUnitCelsius() {
        return mUnitCelsius;
    }

    /** Advance the page cycle. Call once per render tick. */
    public void advance() {
        mFrameInPage++;
        if (mFrameInPage >= FRAMES_PER_PAGE) {
            mFrameInPage = 0;
            mPage = (mPage + 1) % PAGE_COUNT;
        }
    }

    /** Get the current page index (0-based). */
    public int getPage() {
        return mPage;
    }

    public Bitmap renderWeather(WeatherData data, int size) {
        return renderWeather(data, size, 255);
    }

    public Bitmap renderWeather(WeatherData data, int size, int brightness) {
        if (data == null) {
            data = new WeatherData(0, 20.0f);
        }

        Bitmap bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        canvas.drawColor(Color.BLACK);

        int b = Math.max(0, Math.min(255, brightness));
        Paint paint = new Paint();
        paint.setAntiAlias(false);
        paint.setFilterBitmap(false);
        paint.setDither(false);
        paint.setColor(Color.argb(255, b, b, b));

        if (data.state == WeatherData.State.LOADING) {
            drawLoading(canvas, paint, size);
            return bitmap;
        }
        if (data.state == WeatherData.State.ERROR) {
            drawErrorIcon(canvas, paint, size);
            return bitmap;
        }

        // Decide which page to show. Skip pages with no data.
        int page = mPage;
        if (size <= 13) {
            // 13x13: only show the weather icon (no room for data pages).
            int x0 = (size - ICON_W) / 2;
            int y0 = (size - ICON_H) / 2;
            drawWeatherIcon(canvas, paint, data.weatherCode, x0, y0, size);
            return bitmap;
        }

        // 25x25: cycle through data pages.
        switch (page) {
            case 0:
            default:
                drawTempPage(canvas, paint, data, size, b);
                break;
            case 1:
                if (data.hasHumidity()) {
                    drawHumidityPage(canvas, paint, data, size, b);
                } else {
                    drawTempPage(canvas, paint, data, size, b);
                }
                break;
            case 2:
                if (data.hasWind()) {
                    drawWindPage(canvas, paint, data, size, b);
                } else {
                    drawTempPage(canvas, paint, data, size, b);
                }
                break;
            case 3:
                if (data.hasUv()) {
                    drawUvPage(canvas, paint, data, size, b);
                } else {
                    drawTempPage(canvas, paint, data, size, b);
                }
                break;
            case 4:
                if (data.hasSunTimes()) {
                    drawSunTimesPage(canvas, paint, data, size, b);
                } else {
                    drawTempPage(canvas, paint, data, size, b);
                }
                break;
        }

        // Page indicator dots at the very bottom.
        drawPageDots(canvas, size, b);

        return bitmap;
    }

    public static String conditionName(int weatherCode) {
        if (weatherCode == 0) return "Clear";
        if (weatherCode == 1) return "Mainly clear";
        if (weatherCode == 2) return "Partly cloudy";
        if (weatherCode == 3) return "Overcast";
        if (weatherCode == 45 || weatherCode == 48) return "Fog";
        if (weatherCode >= 51 && weatherCode <= 57) return "Drizzle";
        if (weatherCode >= 61 && weatherCode <= 67) return "Rain";
        if (weatherCode >= 71 && weatherCode <= 77) return "Snow";
        if (weatherCode >= 80 && weatherCode <= 82) return "Showers";
        if (weatherCode >= 85 && weatherCode <= 86) return "Snow showers";
        if (weatherCode >= 95 && weatherCode <= 99) return "Thunderstorm";
        return "Unknown";
    }

    // ----- Pages -----

    /** Page 0: weather icon (top) + temperature + unit (bottom). */
    private void drawTempPage(Canvas canvas, Paint paint, WeatherData data, int size, int b) {
        int iconX0 = (size - ICON_W) / 2;
        int iconY0 = 1;
        drawWeatherIcon(canvas, paint, data.weatherCode, iconX0, iconY0, size);

        String number = formatTemperature(data.temperature);
        int scale = number.length() >= 3 ? 1 : 2;
        int numberW = number.length() * CHAR_W * scale + (number.length() - 1) * DIGIT_GAP * scale;
        int tempY = 14;
        int unitW = CHAR_W; // unit is always drawn at scale 1
        int startX = (size - (numberW + DIGIT_GAP * scale + unitW)) / 2;
        int x = startX;
        for (char c : number.toCharArray()) {
            int index = charToDigitIndex(c);
            if (index >= 0) {
                drawDigit(canvas, paint, index, x, tempY, scale);
                x += (CHAR_W + DIGIT_GAP) * scale;
            }
        }
        int[][] unit = mUnitCelsius ? LETTER_C : LETTER_F;
        drawPatternMatrix(canvas, paint, unit, x + DIGIT_GAP * scale,
                tempY + (CHAR_H * scale - CHAR_H) / 2, 1);
    }

    /** Page 1: humidity drop icon (top) + percentage (bottom). */
    private void drawHumidityPage(Canvas canvas, Paint paint, WeatherData data, int size, int b) {
        // Water drop icon centered top.
        drawDropIcon(canvas, paint, (size - ICON_W) / 2, 1, size);

        int humidity = data.humidity;
        String num = String.valueOf(humidity);
        int scale = num.length() >= 3 ? 1 : 2;
        int numW = num.length() * CHAR_W * scale + (num.length() - 1) * DIGIT_GAP * scale;
        int pctW = 5; // % at 1x
        int totalW = numW + DIGIT_GAP * scale + pctW;
        int startX = (size - totalW) / 2;
        int y = 14;

        int x = startX;
        for (char c : num.toCharArray()) {
            int index = c - '0';
            if (index >= 0 && index <= 9) {
                drawDigit(canvas, paint, index, x, y, scale);
                x += (CHAR_W + DIGIT_GAP) * scale;
            }
        }
        // % sign at 1x, vertically centered with the digits.
        drawPatternMatrix(canvas, paint, PERCENT, x + DIGIT_GAP * scale,
                y + (CHAR_H * scale - 5) / 2, 1);
    }

    /** Page 2: wind arrow icon (top) + speed number (bottom). */
    private void drawWindPage(Canvas canvas, Paint paint, WeatherData data, int size, int b) {
        drawWindIcon(canvas, paint, (size - ICON_W) / 2, 1, size, data.windDirection);

        String num = String.valueOf(Math.round(data.windSpeed));
        int scale = 2;
        int numW = num.length() * CHAR_W * scale + (num.length() - 1) * DIGIT_GAP * scale;
        int startX = (size - numW) / 2;
        int y = 14;
        int x = startX;
        for (char c : num.toCharArray()) {
            int index = c - '0';
            if (index >= 0 && index <= 9) {
                drawDigit(canvas, paint, index, x, y, scale);
                x += (CHAR_W + DIGIT_GAP) * scale;
            }
        }
    }

    /** Page 3: UV sun icon (top) + UV index number (bottom). */
    private void drawUvPage(Canvas canvas, Paint paint, WeatherData data, int size, int b) {
        drawUvIcon(canvas, paint, (size - ICON_W) / 2, 1, size);

        String num = String.valueOf(Math.round(data.uvIndexMax));
        int scale = 2;
        int numW = num.length() * CHAR_W * scale + (num.length() - 1) * DIGIT_GAP * scale;
        int startX = (size - numW) / 2;
        int y = 14;
        int x = startX;
        for (char c : num.toCharArray()) {
            int index = c - '0';
            if (index >= 0 && index <= 9) {
                drawDigit(canvas, paint, index, x, y, scale);
                x += (CHAR_W + DIGIT_GAP) * scale;
            }
        }
    }

    /** Page 4: sunrise/sunset icon + times (HH:MM). */
    private void drawSunTimesPage(Canvas canvas, Paint paint, WeatherData data, int size, int b) {
        // Sun horizon icon centered top.
        drawSunHorizonIcon(canvas, paint, (size - ICON_W) / 2, 1, size);

        // Stack sunrise and sunset vertically at 1x scale.
        String sunrise = formatTimeShort(data.sunrise);
        String sunset = formatTimeShort(data.sunset);

        int srW = timeStringWidth(sunrise, 1);
        int ssW = timeStringWidth(sunset, 1);
        int lineH = CHAR_H + 1;
        int y1 = 13;
        int y2 = y1 + lineH;

        drawTimeString(canvas, paint, sunrise, (size - srW) / 2, y1, 1);
        drawTimeString(canvas, paint, sunset, (size - ssW) / 2, y2, 1);
    }

    /** Compute the rendered width of a time string at given scale. */
    private int timeStringWidth(String time, int scale) {
        int w = 0;
        for (int i = 0; i < time.length(); i++) {
            char c = time.charAt(i);
            if (c == ':') {
                w += 3 * scale;
            } else if (c >= '0' && c <= '9') {
                w += (CHAR_W + DIGIT_GAP) * scale;
            }
        }
        // Remove trailing gap.
        if (w > 0) w -= DIGIT_GAP * scale;
        return w;
    }

    // ----- Page indicator dots -----

    private void drawPageDots(Canvas canvas, int size, int b) {
        int dotSize = 1;
        int gap = 1;
        int totalW = PAGE_COUNT * dotSize + (PAGE_COUNT - 1) * gap;
        int x = (size - totalW) / 2;
        int y = size - 1;
        for (int i = 0; i < PAGE_COUNT; i++) {
            int level = (i == mPage) ? b : (b * 25 / 100);
            Paint p = new Paint();
            p.setAntiAlias(false);
            p.setDither(false);
            p.setFilterBitmap(false);
            p.setColor(Color.argb(255, level, level, level));
            canvas.drawRect(x, y, x + dotSize, y + dotSize, p);
            x += dotSize + gap;
        }
    }

    // ----- Icons -----

    private void drawWeatherIcon(Canvas canvas, Paint paint, int code, int x0, int y0, int size) {
        if (code == 0 || code == 1) {
            drawSun(canvas, paint, x0, y0, size);
        } else if (code == 2) {
            drawPartlyCloudy(canvas, paint, x0, y0, size);
        } else if (code == 3) {
            drawCloud(canvas, paint, x0, y0, size, 0.85f);
        } else if (code == 45 || code == 48) {
            drawFog(canvas, paint, x0, y0, size);
        } else if ((code >= 51 && code <= 67) || (code >= 80 && code <= 82)) {
            drawRain(canvas, paint, x0, y0, size);
        } else if ((code >= 71 && code <= 77) || (code >= 85 && code <= 86)) {
            drawSnow(canvas, paint, x0, y0, size);
        } else if (code >= 95 && code <= 99) {
            drawThunder(canvas, paint, x0, y0, size);
        } else {
            drawCloud(canvas, paint, x0, y0, size, 0.85f);
        }
    }

    private void drawSun(Canvas canvas, Paint paint, int x0, int y0, int size) {
        long t = System.currentTimeMillis();
        float progress = (t % 8000L) / 8000f;
        int cx = 5, cy = 5;
        fillCircle(canvas, paint, x0 + cx, y0 + cy, 2, size);
        double base = progress * 2 * Math.PI;
        for (int i = 0; i < 8; i++) {
            double theta = base + i * (Math.PI / 4);
            int rx = (int) Math.round(cx + 4 * Math.cos(theta));
            int ry = (int) Math.round(cy + 4 * Math.sin(theta));
            plot(canvas, paint, x0 + rx, y0 + ry, size);
            int rx2 = (int) Math.round(cx + 5 * Math.cos(theta));
            int ry2 = (int) Math.round(cy + 5 * Math.sin(theta));
            if (Math.abs(rx - cx) > 3 || Math.abs(ry - cy) > 3) {
                plot(canvas, paint, x0 + rx2, y0 + ry2, size);
            }
        }
    }

    private void drawPartlyCloudy(Canvas canvas, Paint paint, int x0, int y0, int size) {
        long t = System.currentTimeMillis();
        float progress = (t % 6000L) / 6000f;
        int drift = size <= 13 ? 0 : (int) Math.round(1.5 * Math.sin(progress * 2 * Math.PI));
        int scx = 3, scy = 3;
        fillCircle(canvas, paint, x0 + scx, y0 + scy, 1, size);
        plot(canvas, paint, x0 + scx - 2, y0 + scy, size);
        plot(canvas, paint, x0 + scx + 2, y0 + scy, size);
        plot(canvas, paint, x0 + scx, y0 + scy - 2, size);
        plot(canvas, paint, x0 + scx, y0 + scy + 2, size);
        drawCloudBody(canvas, paint, x0 + 1 + drift, y0 + 2, size, 0.9f);
    }

    private void drawCloud(Canvas canvas, Paint paint, int x0, int y0, int size, float intensity) {
        long t = System.currentTimeMillis();
        float progress = (t % 6000L) / 6000f;
        int drift = size <= 13 ? 0 : (int) Math.round(1.5 * Math.sin(progress * 2 * Math.PI));
        drawCloudBody(canvas, paint, x0 + drift, y0, size, intensity);
    }

    private void drawCloudBody(Canvas canvas, Paint paint, int x0, int y0, int size, float intensity) {
        int base = Color.red(paint.getColor());
        int b = Math.max(0, Math.min(255, (int) (base * intensity)));
        Paint p = new Paint();
        p.setAntiAlias(false);
        p.setFilterBitmap(false);
        p.setDither(false);
        p.setColor(Color.argb(255, b, b, b));
        fillCircle(canvas, p, x0 + 3, y0 + 6, 2, size);
        fillCircle(canvas, p, x0 + 5, y0 + 5, 2, size);
        fillCircle(canvas, p, x0 + 7, y0 + 6, 2, size);
        fillCircle(canvas, p, x0 + 8, y0 + 7, 2, size);
        for (int x = 1; x <= 9; x++) {
            plot(canvas, p, x0 + x, y0 + 8, size);
        }
    }

    private void drawRain(Canvas canvas, Paint paint, int x0, int y0, int size) {
        drawCloudBody(canvas, paint, x0, y0, size, 0.9f);
        long t = System.currentTimeMillis();
        float progress = (t % 1200L) / 1200f;
        int[] xs = {2, 5, 8};
        for (int i = 0; i < xs.length; i++) {
            int phase = (i * 2) % 3;
            float fp = (progress + phase / 3f) % 1f;
            int y = y0 + 9 + (int) (fp * 2);
            if (y <= y0 + 10) {
                plot(canvas, paint, x0 + xs[i], y, size);
            }
            int y2 = y - 1;
            if (y2 >= y0 + 9) {
                plotDim(canvas, paint, x0 + xs[i], y2, size, 0.4f);
            }
        }
    }

    private void drawSnow(Canvas canvas, Paint paint, int x0, int y0, int size) {
        drawCloudBody(canvas, paint, x0, y0, size, 0.9f);
        long t = System.currentTimeMillis();
        float progress = (t % 3000L) / 3000f;
        int[] xs = {2, 5, 8};
        for (int i = 0; i < xs.length; i++) {
            int phase = i % 3;
            float fp = (progress + phase / 3f) % 1f;
            int y = y0 + 9 + (int) (fp * 2);
            if (y <= y0 + 10) {
                plot(canvas, paint, x0 + xs[i], y, size);
            }
        }
    }

    private void drawThunder(Canvas canvas, Paint paint, int x0, int y0, int size) {
        drawCloudBody(canvas, paint, x0, y0, size, 0.9f);
        long t = System.currentTimeMillis();
        float progress = (t % 1000L) / 1000f;
        if (progress < 0.7f) {
            int[][] bolt = {
                    {0, 1, 0},
                    {0, 0, 1},
                    {0, 1, 1},
                    {1, 1, 0},
                    {0, 1, 0},
            };
            for (int row = 0; row < bolt.length; row++) {
                for (int col = 0; col < bolt[row].length; col++) {
                    if (bolt[row][col] == 1) {
                        plot(canvas, paint, x0 + 4 + col, y0 + 6 + row, size);
                    }
                }
            }
        }
    }

    private void drawFog(Canvas canvas, Paint paint, int x0, int y0, int size) {
        long t = System.currentTimeMillis();
        int[] rows = {2, 4, 6, 8};
        for (int i = 0; i < rows.length; i++) {
            float progress = ((t % (5000L - i * 800L)) / (5000f - i * 800f));
            int shift = (int) Math.round(2 * Math.sin(progress * 2 * Math.PI));
            int len = 7;
            int start = 1 + shift;
            for (int x = 0; x < len; x++) {
                int px = start + x;
                if (px >= 0 && px <= 10) {
                    plot(canvas, paint, x0 + px, y0 + rows[i], size);
                }
            }
        }
    }

    // ----- Page-specific icons -----

    /** Water drop icon for humidity page. */
    private void drawDropIcon(Canvas canvas, Paint paint, int x0, int y0, int size) {
        // Teardrop shape: pointed top, round bottom. Offset by 2 to center the tip.
        x0 += 2;
        int[][] drop = {
                {0, 0, 0, 1, 0, 0, 0, 0, 0, 0, 0},
                {0, 0, 1, 1, 1, 0, 0, 0, 0, 0, 0},
                {0, 1, 1, 1, 1, 1, 0, 0, 0, 0, 0},
                {1, 1, 1, 1, 1, 1, 1, 0, 0, 0, 0},
                {1, 1, 1, 1, 1, 1, 1, 1, 0, 0, 0},
                {1, 1, 1, 1, 1, 1, 1, 1, 1, 0, 0},
                {1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 0},
                {0, 1, 1, 1, 1, 1, 1, 1, 1, 1, 0},
                {0, 0, 1, 1, 1, 1, 1, 1, 1, 0, 0},
                {0, 0, 0, 1, 1, 1, 1, 1, 0, 0, 0},
                {0, 0, 0, 0, 1, 1, 1, 0, 0, 0, 0},
        };
        drawBitmapPattern(canvas, paint, drop, x0, y0, size);
    }

    /** Wind arrow icon for wind page. Points in the direction the wind blows TO. */
    private void drawWindIcon(Canvas canvas, Paint paint, int x0, int y0, int size, int dirDegrees) {
        // Draw horizontal wind lines with an arrowhead.
        // We keep it simple: 3 horizontal lines of varying length + arrow.
        int[][] wind = {
                {0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0},
                {1, 1, 1, 1, 1, 1, 1, 1, 0, 1, 0},
                {0, 0, 0, 0, 0, 0, 0, 0, 1, 1, 1},
                {0, 0, 0, 0, 0, 0, 0, 0, 0, 1, 0},
                {0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0},
                {1, 1, 1, 1, 1, 1, 0, 0, 0, 0, 0},
                {0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0},
                {1, 1, 1, 1, 1, 1, 1, 1, 0, 1, 0},
                {0, 0, 0, 0, 0, 0, 0, 0, 1, 1, 1},
                {0, 0, 0, 0, 0, 0, 0, 0, 0, 1, 0},
                {0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0},
        };
        drawBitmapPattern(canvas, paint, wind, x0, y0, size);
    }

    /** UV icon: sun with radiating rays and "UV" feel. */
    private void drawUvIcon(Canvas canvas, Paint paint, int x0, int y0, int size) {
        long t = System.currentTimeMillis();
        float progress = (t % 4000L) / 4000f;
        int cx = 5, cy = 5;
        fillCircle(canvas, paint, x0 + cx, y0 + cy, 3, size);
        double base = progress * 2 * Math.PI;
        for (int i = 0; i < 8; i++) {
            double theta = base + i * (Math.PI / 4);
            int rx = (int) Math.round(cx + 5 * Math.cos(theta));
            int ry = (int) Math.round(cy + 5 * Math.sin(theta));
            plot(canvas, paint, x0 + rx, y0 + ry, size);
        }
    }

    /** Sun rising/setting over horizon icon for sun times page. */
    private void drawSunHorizonIcon(Canvas canvas, Paint paint, int x0, int y0, int size) {
        long t = System.currentTimeMillis();
        float progress = (t % 6000L) / 6000f;
        // Sun half-circle rising from the horizon line.
        int cx = 5, cy = 7;
        for (int dy = -3; dy <= 0; dy++) {
            for (int dx = -3; dx <= 3; dx++) {
                if (dx * dx + dy * dy <= 9) {
                    plot(canvas, paint, x0 + cx + dx, y0 + cy + dy, size);
                }
            }
        }
        // Horizon line.
        for (int x = 0; x < 11; x++) {
            plot(canvas, paint, x0 + x, y0 + 8, size);
        }
        // Rays above the sun.
        double base = progress * 2 * Math.PI;
        for (int i = 0; i < 5; i++) {
            double theta = base + i * (Math.PI / 4) - Math.PI / 2;
            int dx = (int) Math.round(4 * Math.cos(theta));
            int dy = (int) Math.round(4 * Math.sin(theta));
            if (dy < 0) {
                plot(canvas, paint, x0 + cx + dx, y0 + cy + dy, size);
            }
        }
    }

    // ----- Loading / Error -----

    private void drawLoading(Canvas canvas, Paint paint, int size) {
        long t = System.currentTimeMillis();
        float progress = (t % 1000L) / 1000f;
        int cx = size / 2, cy = size / 2;
        int r = size >= 25 ? 6 : 3;
        for (int i = 0; i < 8; i++) {
            double theta = progress * 2 * Math.PI + i * (Math.PI / 4);
            int x = (int) Math.round(cx + r * Math.cos(theta));
            int y = (int) Math.round(cy + r * Math.sin(theta));
            float intensity = 1f - (i / 8f);
            if (intensity < 0.2f) intensity = 0.2f;
            plotDim(canvas, paint, x, y, size, intensity);
        }
    }

    private void drawErrorIcon(Canvas canvas, Paint paint, int size) {
        int x0 = (size - ICON_W) / 2;
        int y0 = (size - ICON_H) / 2;
        drawCloudBody(canvas, paint, x0, y0, size, 0.7f);
        int exX = size / 2;
        int exY = y0 + 11;
        for (int i = 0; i < 3; i++) {
            plot(canvas, paint, exX, exY - i, size);
        }
        if (exY + 1 < size) {
            plot(canvas, paint, exX, exY + 1, size);
        }
    }

    // ----- Drawing helpers -----

    private void fillCircle(Canvas canvas, Paint paint, int cx, int cy, int r, int size) {
        for (int dy = -r; dy <= r; dy++) {
            for (int dx = -r; dx <= r; dx++) {
                if (dx * dx + dy * dy <= r * r) {
                    plot(canvas, paint, cx + dx, cy + dy, size);
                }
            }
        }
    }

    private void plot(Canvas canvas, Paint paint, int x, int y, int size) {
        if (x < 0 || y < 0 || x >= size || y >= size) return;
        canvas.drawRect(x, y, x + 1, y + 1, paint);
    }

    private void plotDim(Canvas canvas, Paint paint, int x, int y, int size, float intensity) {
        if (x < 0 || y < 0 || x >= size || y >= size) return;
        int base = Color.red(paint.getColor());
        int b = Math.max(0, Math.min(255, (int) (base * intensity)));
        Paint p = new Paint();
        p.setAntiAlias(false);
        p.setFilterBitmap(false);
        p.setDither(false);
        p.setColor(Color.argb(255, b, b, b));
        canvas.drawRect(x, y, x + 1, y + 1, p);
    }

    private void drawBitmapPattern(Canvas canvas, Paint paint, int[][] pattern, int x0, int y0, int size) {
        for (int row = 0; row < pattern.length; row++) {
            for (int col = 0; col < pattern[row].length; col++) {
                if (pattern[row][col] == 1) {
                    plot(canvas, paint, x0 + col, y0 + row, size);
                }
            }
        }
    }

    private String formatTemperature(float temperature) {
        int t = Math.round(temperature);
        if (t < -99) t = -99;
        if (t > 99) t = 99;
        return String.valueOf(t);
    }

    /** Extracts HH:MM from an ISO 8601 string like "2024-01-15T07:32". */
    private String formatTimeShort(String iso) {
        if (iso == null || iso.isEmpty()) return "00:00";
        int t = iso.indexOf('T');
        if (t >= 0 && t + 6 <= iso.length()) {
            return iso.substring(t + 1, t + 6);
        }
        return iso.length() >= 5 ? iso.substring(0, 5) : "00:00";
    }

    private int charToDigitIndex(char c) {
        if (c >= '0' && c <= '9') return c - '0';
        if (c == '-') return 10;
        return -1;
    }

    private void drawPatternMatrix(Canvas canvas, Paint paint, int[][] pattern,
                                   int x, int y, int scale) {
        for (int row = 0; row < pattern.length; row++) {
            for (int col = 0; col < pattern[row].length; col++) {
                if (pattern[row][col] == 1) {
                    canvas.drawRect(x + col * scale, y + row * scale,
                            x + (col + 1) * scale, y + (row + 1) * scale, paint);
                }
            }
        }
    }

    private void drawDigit(Canvas canvas, Paint paint, int index, int x, int y, int scale) {
        int[] pattern = DIGITS[index];
        for (int row = 0; row < CHAR_H; row++) {
            int bits = pattern[row];
            for (int col = 0; col < CHAR_W; col++) {
                if (((bits >> (CHAR_W - 1 - col)) & 1) == 1) {
                    canvas.drawRect(x + col * scale, y + row * scale,
                            x + (col + 1) * scale, y + (row + 1) * scale, paint);
                }
            }
        }
    }

    /** Draws a time string "HH:MM" at position (x, y) with given scale. Returns the x after drawing. */
    private int drawTimeString(Canvas canvas, Paint paint, String time, int x, int y, int scale) {
        for (int i = 0; i < time.length(); i++) {
            char c = time.charAt(i);
            if (c == ':') {
                drawPatternMatrix(canvas, paint, COLON, x, y, scale);
                x += 3 * scale;
            } else if (c >= '0' && c <= '9') {
                drawDigit(canvas, paint, c - '0', x, y, scale);
                x += (CHAR_W + DIGIT_GAP) * scale;
            }
        }
        return x;
    }
}
