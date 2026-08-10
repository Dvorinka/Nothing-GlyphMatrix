package com.nothing.glyphmatrix.glyphbreathing;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;

/**
 * Renders a meditative breathing ring as a square dot-matrix bitmap.
 *
 * The ring is drawn cell-by-cell with the midpoint circle algorithm so every
 * lit pixel is a crisp, equally-thick cell (no anti-aliasing / gradient). The
 * ring expands/contracts and brightens/dims with the current breathing phase,
 * reaching solid white at the peak of the inhale.
 *
 * Four small corner dots frame the matrix and breathe in step with the ring,
 * so they feel like part of the design instead of static dark markers.
 */
public class BreathingRenderer {

    private static final int MAX_BRIGHTNESS = 255;

    private final Paint mPaint = new Paint();

    public BreathingRenderer() {
        mPaint.setAntiAlias(false);
        mPaint.setDither(false);
        mPaint.setFilterBitmap(false);
        mPaint.setStyle(Paint.Style.FILL);
    }

    /**
     * @param expansion 0.0 (smallest ring) to 1.0 (largest ring)
     * @param size      target bitmap size in pixels (13 or 25)
     * @param brightness 0-255, rendered as a grayscale pixel level
     * @return a size x size ARGB bitmap
     */
    public Bitmap render(float expansion, int size, int brightness) {
        Bitmap bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        canvas.drawColor(0xFF000000);

        int b = Math.max(0, Math.min(MAX_BRIGHTNESS, brightness));

        float minRadius;
        float maxRadius;
        if (size >= 25) {
            minRadius = 3.5f;
            maxRadius = 10.5f;
        } else {
            minRadius = 1.5f;
            maxRadius = 4.5f;
        }

        float clampedExpansion = Math.max(0.0f, Math.min(1.0f, expansion));
        float radius = minRadius + clampedExpansion * (maxRadius - minRadius);
        int center = (size - 1) / 2;
        int r = Math.round(radius);

        // Crisp 1-cell-thick ring.
        drawPixelCircle(canvas, center, center, r, b);

        // Corner dots breathe with the ring (slightly dimmer so the ring stays
        // the focal point) and are drawn as crisp single cells.
        int dotB = Math.max(0, Math.min(MAX_BRIGHTNESS, (int) (b * 0.7f)));
        if (size >= 25) {
            int off = 2;
            plot(canvas, off, off, dotB);
            plot(canvas, size - 1 - off, off, dotB);
            plot(canvas, off, size - 1 - off, dotB);
            plot(canvas, size - 1 - off, size - 1 - off, dotB);
        } else {
            int off = 1;
            plot(canvas, off, off, dotB);
            plot(canvas, size - 1 - off, off, dotB);
            plot(canvas, off, size - 1 - off, dotB);
            plot(canvas, size - 1 - off, size - 1 - off, dotB);
        }

        return bitmap;
    }

    /**
     * Midpoint circle algorithm: plots a crisp, 1-cell-thick ring of pixels.
     */
    private void drawPixelCircle(Canvas canvas, int cx, int cy, int r, int brightness) {
        if (r < 0) return;
        if (r == 0) {
            plot(canvas, cx, cy, brightness);
            return;
        }

        int x = r;
        int y = 0;
        int err = 1 - r;

        while (x >= y) {
            plot(canvas, cx + x, cy + y, brightness);
            plot(canvas, cx - x, cy + y, brightness);
            plot(canvas, cx + x, cy - y, brightness);
            plot(canvas, cx - x, cy - y, brightness);
            plot(canvas, cx + y, cy + x, brightness);
            plot(canvas, cx - y, cy + x, brightness);
            plot(canvas, cx + y, cy - x, brightness);
            plot(canvas, cx - y, cy - x, brightness);

            y++;
            if (err < 0) {
                err += 2 * y + 1;
            } else {
                x--;
                err += 2 * (y - x) + 1;
            }
        }
    }

    private void plot(Canvas canvas, int x, int y, int brightness) {
        int b = Math.max(0, Math.min(MAX_BRIGHTNESS, brightness));
        if (x < 0 || y < 0 || x >= canvas.getWidth() || y >= canvas.getHeight()) return;
        mPaint.setColor(Color.argb(255, b, b, b));
        canvas.drawRect(x, y, x + 1, y + 1, mPaint);
    }
}
