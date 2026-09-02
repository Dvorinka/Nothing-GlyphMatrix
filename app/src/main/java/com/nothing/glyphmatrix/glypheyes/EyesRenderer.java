package com.nothing.glyphmatrix.glypheyes;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;

import java.util.Random;

/**
 * Renders two cute, round, filled eyes that look left, right, and straight
 * ahead in a loop. The eye whites are lit (bright) filled circles, and the
 * pupils are dark (off) spots that shift with the look direction. The eyes
 * blink periodically: a brief horizontal line replaces each circle, like a
 * closed eyelid.
 *
 * Designed to look friendly and cute rather than creepy:
 *  - Filled round eyes (not hollow outlines)
 *  - Large pupils relative to eye size (cuter proportions)
 *  - Smooth look animation (left → center → right → center)
 *  - Quick blink (one frame closed, then back to normal)
 */
public class EyesRenderer {

    private static final int FRAME_COUNT = 8;

    private final Random mRandom = new Random();

    private int mFrame = 0;
    private boolean mBlinking = false;
    private int mBlinkCountdown = 12;

    /**
     * Advance the animation by one frame.
     */
    public void advance() {
        if (mBlinking) {
            mBlinking = false;
            mBlinkCountdown = 10 + mRandom.nextInt(20);
        } else {
            mFrame = (mFrame + 1) % FRAME_COUNT;
            mBlinkCountdown--;
            if (mBlinkCountdown <= 0) {
                mBlinking = true;
            }
        }
    }

    /**
     * @param size       target bitmap size (13 or 25)
     * @param brightness 0..255
     * @return a size x size ARGB bitmap
     */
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

        // Eye geometry: two filled circles side by side, vertically centered.
        int radius, gap, pupilSize, pupilOffset;
        if (size >= 25) {
            radius = 4;          // 9px diameter eyes
            gap = 5;             // 5px between eyes
            pupilSize = 3;       // 3x3 pupils
            pupilOffset = 2;     // shift left/right by 2px
        } else {
            // 13x13: bigger eyes relative to matrix for a cute look
            radius = 2;          // 5px diameter eyes
            gap = 1;             // 1px between eyes
            pupilSize = 1;       // 1x1 pupils
            pupilOffset = 1;     // shift by 1px
        }

        int eyeDiameter = 2 * radius + 1;
        int totalW = eyeDiameter + gap + eyeDiameter;
        int leftCx = (size - totalW) / 2 + radius;
        int rightCx = leftCx + eyeDiameter + gap;
        int cy = size / 2;

        if (mBlinking) {
            // Closed eyes: a horizontal line across each eye (the eyelid).
            // Draw a slightly thicker line for a cute "happy closed" look.
            drawClosedEye(canvas, paint, leftCx, cy, radius, size);
            drawClosedEye(canvas, paint, rightCx, cy, radius, size);
            return bitmap;
        }

        float pupilXOffset;
        switch (getLookDirection()) {
            case LEFT:
                pupilXOffset = -pupilOffset;
                break;
            case RIGHT:
                pupilXOffset = pupilOffset;
                break;
            case CENTER:
            default:
                pupilXOffset = 0;
                break;
        }

        // Draw filled eye circles (lit = white/sclera).
        fillCircle(canvas, paint, leftCx, cy, radius, size);
        fillCircle(canvas, paint, rightCx, cy, radius, size);

        // Draw dark pupils (unlit = black) on top of the filled eyes.
        // We "punch out" the pupil by drawing black rectangles.
        Paint black = new Paint();
        black.setAntiAlias(false);
        black.setFilterBitmap(false);
        black.setDither(false);
        black.setColor(0xFF000000);

        drawPupil(canvas, black, leftCx + pupilXOffset, cy, pupilSize, size);
        drawPupil(canvas, black, rightCx + pupilXOffset, cy, pupilSize, size);

        return bitmap;
    }

    public Look getLookDirection() {
        switch (mFrame % 4) {
            case 0:
                return Look.LEFT;
            case 1:
                return Look.CENTER;
            case 2:
                return Look.RIGHT;
            case 3:
                return Look.CENTER;
            default:
                return Look.CENTER;
        }
    }

    public boolean isBlinking() {
        return mBlinking;
    }

    /**
     * Force the eyes to close for one frame.
     */
    public void forceBlink() {
        mBlinking = true;
    }

    /**
     * Draws a filled circle (eye white/sclera) using a distance test.
     */
    private void fillCircle(Canvas canvas, Paint paint, int cx, int cy, int r, int size) {
        for (int dy = -r; dy <= r; dy++) {
            for (int dx = -r; dx <= r; dx++) {
                if (dx * dx + dy * dy <= r * r) {
                    plot(canvas, paint, cx + dx, cy + dy, size);
                }
            }
        }
    }

    /**
     * Closed eye: a cute downward-curved line (happy closed eyes).
     * On small matrices, just a horizontal line.
     */
    private void drawClosedEye(Canvas canvas, Paint paint, int cx, int cy, int r, int size) {
        // Draw a horizontal line at the center of the eye.
        for (int dx = -r; dx <= r; dx++) {
            plot(canvas, paint, cx + dx, cy, size);
        }
        // Add a slight downward curve at the edges for a "happy" look on 25x25.
        if (size >= 25 && r >= 3) {
            plot(canvas, paint, cx - r, cy + 1, size);
            plot(canvas, paint, cx + r, cy + 1, size);
            plot(canvas, paint, cx - r + 1, cy + 1, size);
            plot(canvas, paint, cx + r - 1, cy + 1, size);
        }
    }

    /**
     * Draws a dark pupil (square) centered at (cx, cy).
     */
    private void drawPupil(Canvas canvas, Paint paint, float cx, float cy, int sz, int size) {
        int x = Math.round(cx - sz / 2.0f);
        int y = Math.round(cy - sz / 2.0f);
        for (int dy = 0; dy < sz; dy++) {
            for (int dx = 0; dx < sz; dx++) {
                plot(canvas, paint, x + dx, y + dy, size);
            }
        }
    }

    private void plot(Canvas canvas, Paint paint, int x, int y, int size) {
        if (x < 0 || y < 0 || x >= size || y >= size) return;
        canvas.drawRect(x, y, x + 1, y + 1, paint);
    }

    public enum Look { LEFT, CENTER, RIGHT }
}
