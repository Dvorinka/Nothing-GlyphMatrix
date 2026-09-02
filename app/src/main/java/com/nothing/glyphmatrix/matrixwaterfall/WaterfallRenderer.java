package com.nothing.glyphmatrix.matrixwaterfall;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Renders a Matrix-style digital rain on a square Glyph Matrix bitmap.
 *
 * Each drop has a bright head and a fading trail of dimmer pixels. The number
 * of simultaneous streams depends on the matrix size and the selected density.
 */
public class WaterfallRenderer {

    private static final int MAX_HEAD_BRIGHTNESS = 255;
    // Trail starts bright (close to the head) and fades sharply toward the tail,
    // so heads pop while still leaving a visible streak behind.
    private static final int TRAIL_START_BRIGHTNESS = 230;
    private static final int TRAIL_END_BRIGHTNESS = 18;
    private static final float MIN_SPEED = 0.15f;
    private static final float MAX_SPEED = 0.8f;

    public static final int DENSITY_LOW = 0;
    public static final int DENSITY_MEDIUM = 1;
    public static final int DENSITY_HIGH = 2;

    private final Random mRandom = new Random();
    private final List<Drop> mDrops = new ArrayList<>();

    private int mSize = -1;
    private int mDensity = DENSITY_MEDIUM;

    /**
     * Render the next animation frame.
     *
     * @param size   target bitmap width/height in pixels (matrix length)
     * @param density one of DENSITY_LOW, DENSITY_MEDIUM, DENSITY_HIGH
     * @return a size x size ARGB bitmap
     */
    public Bitmap renderFrame(int size, int density) {
        if (size <= 0) return null;

        if (size != mSize || density != mDensity) {
            mSize = size;
            mDensity = density;
            initDrops();
        }

        Bitmap bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        canvas.drawColor(Color.BLACK);

        Paint paint = new Paint();
        paint.setAntiAlias(false);
        paint.setDither(false);
        paint.setFilterBitmap(false);

        for (Drop drop : mDrops) {
            drop.y += drop.speed;

            // Reset to the top once the entire drop has fallen past the bottom.
            if (drop.y - drop.length >= mSize) {
                respawn(drop);
            }

            int headY = (int) Math.floor(drop.y);

            // Draw the head: bright white, scaled by the drop's own intensity so
            // some streams are punchier than others.
            int headB = (int) (MAX_HEAD_BRIGHTNESS * drop.intensity);
            if (headY >= 0 && headY < mSize) {
                paint.setColor(Color.argb(255, headB, headB, headB));
                canvas.drawRect(drop.x, headY, drop.x + 1, headY + 1, paint);
            }

            // Draw the fading trail below the head. The fade is non-linear so the
            // portion just behind the head stays bright and the tail drops off
            // sharply, making heads pop while keeping a crisp streak.
            int startB = (int) (TRAIL_START_BRIGHTNESS * drop.intensity);
            int endB = (int) (TRAIL_END_BRIGHTNESS * drop.intensity);
            for (int i = 1; i <= drop.length; i++) {
                int py = headY - i;
                if (py < 0 || py >= mSize) continue;

                float t = i / (float) drop.length;
                float curve = (1f - t);
                curve *= curve; // quadratic: bright near head, sharp tail falloff
                int b = endB + (int) ((startB - endB) * curve);
                paint.setColor(Color.argb(255, b, b, b));
                canvas.drawRect(drop.x, py, drop.x + 1, py + 1, paint);
            }
        }

        return bitmap;
    }

    public Bitmap renderFrame(int size) {
        return renderFrame(size, mDensity);
    }

    public void setDensity(int density) {
        if (density < DENSITY_LOW) density = DENSITY_LOW;
        if (density > DENSITY_HIGH) density = DENSITY_HIGH;
        mDensity = density;
        // Force a re-init on the next frame.
        mSize = -1;
    }

    public int getDensity() {
        return mDensity;
    }

    public static String densityName(int density) {
        switch (density) {
            case DENSITY_LOW: return "Low";
            case DENSITY_HIGH: return "High";
            default: return "Medium";
        }
    }

    private void initDrops() {
        mDrops.clear();
        int count = getTargetDropCount();
        for (int i = 0; i < count; i++) {
            Drop drop = new Drop();
            respawn(drop);
            // Scatter drops initially so they are not all bunched at the top.
            drop.y = mRandom.nextInt(mSize + drop.length) - drop.length;
            mDrops.add(drop);
        }
    }

    private void respawn(Drop drop) {
        drop.x = mRandom.nextInt(mSize);
        drop.y = -mRandom.nextInt(3); // start just above the top
        drop.speed = MIN_SPEED + mRandom.nextFloat() * (MAX_SPEED - MIN_SPEED);

        // Wider length range gives visible variation between streams. Longer
        // trails on the large matrix, shorter on the small one so the 13x13
        // still reads as a waterfall.
        int minLength, maxLength;
        if (mSize >= 25) {
            minLength = 3;
            maxLength = 12;
        } else {
            minLength = 2;
            maxLength = 6;
        }
        drop.length = minLength + mRandom.nextInt(maxLength - minLength + 1);

        // Per-stream intensity: most drops are fairly bright, a few are dim
        // "background" streams and a few are extra punchy, adding variation so
        // the field looks less uniform.
        float r = mRandom.nextFloat();
        if (r < 0.18f) {
            drop.intensity = 0.55f + mRandom.nextFloat() * 0.2f; // dim stream
        } else if (r < 0.32f) {
            drop.intensity = 0.95f + mRandom.nextFloat() * 0.05f; // punchy stream
        } else {
            drop.intensity = 0.8f + mRandom.nextFloat() * 0.15f; // normal
        }
    }

    private int getTargetDropCount() {
        boolean large = mSize >= 25;
        switch (mDensity) {
            case DENSITY_LOW: return large ? 9 : 3;
            case DENSITY_HIGH: return large ? 16 : 6;
            default: return large ? 12 : 4;
        }
    }

    private static class Drop {
        int x;
        float y;
        float speed;
        int length;
        float intensity;
    }
}
