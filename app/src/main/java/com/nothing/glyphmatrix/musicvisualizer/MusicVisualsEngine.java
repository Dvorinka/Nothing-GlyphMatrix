package com.nothing.glyphmatrix.musicvisualizer;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

/**
 * Renders music-reactive dot-matrix scenes for 25x25 and 13x13 Glyph Matrices.
 *
 * Supported styles:
 *  - SPECTRUM: vertical equalizer bars across the bottom.
 *  - WAVE: a ring of dots that expands and contracts with the beat.
 *  - RAIN: falling drops that spawn on the beat.
 */
public class MusicVisualsEngine {

    public enum Style { SPECTRUM, WAVE, RAIN }

    private static final int BAND_COUNT = 8;
    private static final float SMOOTHING = 0.35f;

    private Style mStyle = Style.SPECTRUM;
    private final float[] mBands = new float[BAND_COUNT];
    private final float[] mSmoothBands = new float[BAND_COUNT];
    private float mBeat;
    private float mSmoothBeat;

    private final List<Drop> mDrops = new ArrayList<>();
    private final Random mRandom = new Random();
    private long mLastDropTime;

    public void setStyle(Style style) {
        mStyle = style;
    }

    public Style getStyle() {
        return mStyle;
    }

    public void update(float[] bands, long timeMs) {
        if (bands != null) {
            int len = Math.min(bands.length, BAND_COUNT);
            for (int i = 0; i < len; i++) {
                mBands[i] = Math.max(0.0f, Math.min(1.0f, bands[i]));
            }
            for (int i = len; i < BAND_COUNT; i++) {
                mBands[i] = 0.0f;
            }
        }

        for (int i = 0; i < BAND_COUNT; i++) {
            mSmoothBands[i] += (mBands[i] - mSmoothBands[i]) * SMOOTHING;
        }

        // Beat is mostly the lowest (bass) band.
        mBeat = mSmoothBands[0];
        mSmoothBeat += (mBeat - mSmoothBeat) * SMOOTHING;

        if (mStyle == Style.RAIN) {
            updateRain(timeMs);
        }
    }

    public Bitmap render(int size, int brightness) {
        Bitmap bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        canvas.drawColor(0xFF000000);

        int b = Math.max(0, Math.min(255, brightness));
        Paint paint = new Paint();
        paint.setAntiAlias(false);
        paint.setFilterBitmap(false);
        paint.setDither(false);
        paint.setColor(Color.argb(255, b, b, b));

        switch (mStyle) {
            case SPECTRUM:
                renderSpectrum(canvas, paint, size);
                break;
            case WAVE:
                renderWave(canvas, paint, size);
                break;
            case RAIN:
                renderRain(canvas, paint, size);
                break;
        }

        return bitmap;
    }

    private void renderSpectrum(Canvas canvas, Paint paint, int size) {
        int bars = size >= 25 ? 6 : 3;
        int barW = size / bars;
        int totalW = bars * barW;
        int startX = (size - totalW) / 2;

        for (int i = 0; i < bars; i++) {
            float band = mSmoothBands[mapBand(i, bars)];
            // Boost so even moderate levels read as bright.
            float boosted = Math.min(1.0f, 0.15f + band * 1.1f);
            int h = (int) (boosted * size);
            if (h < 1) continue;

            int x = startX + i * barW;
            int y = size - h;
            canvas.drawRect(x, y, x + barW, size, paint);
        }
    }

    private void renderWave(Canvas canvas, Paint paint, int size) {
        // Styled oscilloscope waveform:
        //  - Bright 2px-thick primary wave (sine + harmonic) that breathes with beat
        //  - Dim center reference line
        //  - Dim mirrored reflection for depth
        //  - Brightness varies along the wave (peaks are brightest)
        //  - Beat-reactive "glow" dots at the zero-crossings
        int b = Color.red(paint.getColor());
        int cy = size / 2;
        float maxAmp = size / 2.0f - 3.0f;
        float amp = maxAmp * (0.15f + 0.85f * mSmoothBeat);
        float k = (float) (2.0 * Math.PI / size) * 2.0f;
        float phase = ((System.currentTimeMillis() % 60000) / 1000.0f) * 3.0f;

        // Dim center reference line (brightness-scaled).
        Paint linePaint = new Paint();
        linePaint.setAntiAlias(false);
        linePaint.setFilterBitmap(false);
        linePaint.setDither(false);
        int lineLevel = b * 40 / 255;
        linePaint.setColor(Color.argb(255, lineLevel, lineLevel, lineLevel));
        canvas.drawRect(0, cy, size, cy + 1, linePaint);

        // Dim reflection paint (brightness-scaled).
        Paint dim = new Paint();
        dim.setAntiAlias(false);
        dim.setFilterBitmap(false);
        dim.setDither(false);
        int dimLevel = b * 60 / 255;
        dim.setColor(Color.argb(255, dimLevel, dimLevel, dimLevel));

        // Mid-brightness paint for wave body (brightness-scaled).
        Paint mid = new Paint();
        mid.setAntiAlias(false);
        mid.setFilterBitmap(false);
        mid.setDither(false);
        int midLevel = b * 120 / 255;
        mid.setColor(Color.argb(255, midLevel, midLevel, midLevel));

        int thickness = size >= 25 ? 2 : 1;

        for (int x = 0; x < size; x++) {
            float s = (float) Math.sin(x * k + phase)
                    + 0.3f * (float) Math.sin(2.0 * x * k + phase * 1.3f);
            float yf = cy + amp * s;
            int y = Math.round(yf);

            // Dim mirrored reflection (drawn first so primary wave overdraws it).
            int y2 = Math.round(cy - amp * s);
            if (y2 != y) {
                plotClamped(canvas, dim, x, y2, size);
            }

            // Bright primary wave (2px thick on 25x25).
            plotClamped(canvas, paint, x, y, size);
            if (thickness > 1) {
                plotClamped(canvas, mid, x, y - 1, size);
                plotClamped(canvas, mid, x, y + 1, size);
            }
        }

        // Beat-reactive glow dots at wave peaks (brightness-scaled).
        if (mSmoothBeat > 0.3f) {
            int glowLevel = Math.min(255, (int) (b * mSmoothBeat));
            Paint glow = new Paint();
            glow.setAntiAlias(false);
            glow.setFilterBitmap(false);
            glow.setDither(false);
            glow.setColor(Color.argb(255, glowLevel, glowLevel, glowLevel));
            int glowSize = size >= 25 ? 2 : 1;
            // Place glow dots at ~1/4 and ~3/4 of the wave (near the peaks).
            for (int p = 0; p < 2; p++) {
                float xPos = size * (0.25f + 0.5f * p);
                float s = (float) Math.sin(xPos * k + phase)
                        + 0.3f * (float) Math.sin(2.0 * xPos * k + phase * 1.3f);
                int gy = Math.round(cy + amp * s);
                int gx = Math.round(xPos);
                for (int dy = -glowSize; dy <= glowSize; dy++) {
                    for (int dx = -glowSize; dx <= glowSize; dx++) {
                        if (dx * dx + dy * dy <= glowSize * glowSize) {
                            plotClamped(canvas, glow, gx + dx, gy + dy, size);
                        }
                    }
                }
            }
        }
    }

    private void renderRain(Canvas canvas, Paint paint, int size) {
        float scale = size / 25.0f;
        int b = Color.red(paint.getColor());
        // Bright heads with a dim trailing streak (brightness-scaled).
        Paint trail = new Paint();
        trail.setAntiAlias(false);
        trail.setFilterBitmap(false);
        trail.setDither(false);
        int trailLevel = b * 80 / 255;
        trail.setColor(Color.argb(255, trailLevel, trailLevel, trailLevel));

        for (Drop drop : mDrops) {
            int ds = Math.max(1, (int) (drop.size * scale));
            int x = Math.max(0, Math.min(size - ds, (int) (drop.x * scale) - ds / 2));
            int y = (int) (drop.y * scale);
            // Trail above the head.
            for (int i = 1; i <= drop.length; i++) {
                int ty = y - i;
                if (ty >= 0 && ty < size) {
                    canvas.drawRect(x, ty, x + ds, ty + ds, trail);
                }
            }
            // Bright head.
            if (y >= 0 && y < size) {
                canvas.drawRect(x, y, x + ds, y + ds, paint);
            }
        }
    }

    private void updateRain(long timeMs) {
        Iterator<Drop> it = mDrops.iterator();
        while (it.hasNext()) {
            Drop d = it.next();
            d.y += d.speed;
            if (d.y >= 25) { // drops fall through the abstract 25-unit grid
                it.remove();
            }
        }

        // Steady spawn keeps rain lively even between beats; beats add bursts.
        if ((timeMs - mLastDropTime) > 90) {
            int dropsToSpawn = 1 + (int) (mSmoothBeat * 3);
            for (int i = 0; i < dropsToSpawn; i++) {
                Drop d = new Drop();
                d.x = mRandom.nextInt(25);
                d.y = 0;
                d.speed = 0.6f + mRandom.nextFloat() * 1.6f + mSmoothBeat;
                d.size = 1 + mRandom.nextInt(2);
                d.length = 2 + mRandom.nextInt(4);
                mDrops.add(d);
            }
            mLastDropTime = timeMs;
        }

        // Cap the number of drops so it does not get too crowded on 13x13.
        while (mDrops.size() > 40) {
            mDrops.remove(0);
        }
    }

    private void plotClamped(Canvas canvas, Paint paint, int x, int y, int size) {
        if (x < 0 || y < 0 || x >= size || y >= size) return;
        canvas.drawRect(x, y, x + 1, y + 1, paint);
    }

    private int mapBand(int bar, int barCount) {
        if (barCount <= 1) return 0;
        // Spread the 8 frequency bands across the available bars.
        return (bar * (BAND_COUNT - 1)) / (barCount - 1);
    }

    private static class Drop {
        float x, y, speed, size;
        int length;
    }
}
