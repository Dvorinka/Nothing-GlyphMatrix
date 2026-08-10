package com.nothing.glyphmatrix.wattage;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;

import java.util.Locale;

/**
 * Renders a wattage value as a square dot-matrix bitmap that fits the target
 * Glyph Matrix size (25x25 for Phone (3), 13x13 for Phone (4a) Pro).
 *
 * Layout: number on the top left, small lightning bolt to the right of the
 * number, and a small "W" centered underneath the number.
 *
 * The lightning bolt animates by painting out from top to bottom, then
 * painting back in. The number and the "W" are always solid.
 */
public class WattageRenderer {

    // 3x5 dot patterns for 0-9.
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
    };

    private static final int CHAR_W = 3;
    private static final int CHAR_H = 5;
    private static final int DIGIT_GAP = 1;

    // Small 5x3 dot pattern for the "W" unit.
    private static final int[][] W_PATTERN = {
            {1, 0, 0, 0, 1},
            {1, 0, 1, 0, 1},
            {0, 1, 0, 1, 0},
    };

    private static final int W_W = 5;
    private static final int W_H = 3;

    // 7x11 classic lightning bolt: starts top-right, zigzags down-left to a
    // middle kink, then down-right to the bottom point. Filled body makes it
    // read clearly as a lightning bolt at small sizes.
    private static final int[][] LIGHTNING_PATTERN = {
            {0, 0, 0, 1, 1, 0, 0},
            {0, 0, 0, 1, 1, 1, 0},
            {0, 0, 0, 0, 1, 1, 0},
            {0, 0, 0, 0, 1, 1, 0},
            {1, 1, 1, 1, 1, 0, 0},
            {1, 1, 1, 0, 0, 0, 0},
            {0, 1, 1, 0, 0, 0, 0},
            {0, 0, 1, 1, 0, 0, 0},
            {0, 0, 0, 1, 1, 0, 0},
            {0, 0, 0, 0, 1, 1, 0},
            {0, 0, 0, 0, 1, 0, 0},
    };

    private static final int LIGHTNING_W = 7;
    private static final int LIGHTNING_H = 11;

    // One blank pixel column between the number and the lightning, and between rows.
    private static final int GAP_CELLS = 1;

    private int mLightningFrame = 0;
    private static final int LIGHTNING_CYCLE = 16;

    /**
     * Call once per update tick to advance the lightning animation. The bolt
     * "strikes" from top to bottom over a few frames, then stays fully lit for
     * the rest of the cycle so it remains clearly recognizable.
     */
    public void advance() {
        mLightningFrame = (mLightningFrame + 1) % LIGHTNING_CYCLE;
    }

    /**
     * @param watts     charging wattage to render
     * @param size      target bitmap size (matrix length)
     * @param brightness 0-255, rendered as a grayscale pixel level
     * @return a size x size ARGB bitmap
     */
    public Bitmap renderWattage(double watts, int size, int brightness) {
        Bitmap bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        canvas.drawColor(0xFF000000);

        String number = formatWatts(watts, size);
        int digitCount = number.length();

        // Layout: lightning bolt on the left (big, recognizable), number + W
        // on the right. The bolt is the tallest element and drives the scale.
        int numberWidthCells = digitCount * CHAR_W + (digitCount - 1) * DIGIT_GAP;
        int totalWidthCells = LIGHTNING_W + GAP_CELLS + numberWidthCells;
        int totalHeightCells = LIGHTNING_H + GAP_CELLS + W_H;

        int maxScaleW = totalWidthCells > 0 ? size / totalWidthCells : 1;
        int maxScaleH = totalHeightCells > 0 ? size / totalHeightCells : 1;
        int scale = Math.max(1, Math.min(maxScaleW, maxScaleH));

        int totalW = totalWidthCells * scale;
        int totalH = totalHeightCells * scale;
        int startX = (size - totalW) / 2;
        int startY = (size - totalH) / 2;

        int b = Math.max(0, Math.min(255, brightness));
        Paint paint = new Paint();
        paint.setAntiAlias(false);
        paint.setDither(false);
        paint.setFilterBitmap(false);
        paint.setColor(Color.argb(255, b, b, b));

        // Draw the lightning bolt on the left, vertically centered in the full layout.
        int lightningX = startX;
        int lightningY = startY;
        drawLightning(canvas, paint, lightningX, lightningY, scale);

        // Draw the number to the right of the bolt, vertically centered with the bolt.
        int numberX = startX + (LIGHTNING_W + GAP_CELLS) * scale;
        int numberY = startY + ((LIGHTNING_H - CHAR_H) / 2) * scale;
        int x = numberX;
        for (char c : number.toCharArray()) {
            if (c >= '0' && c <= '9') {
                drawDigit(canvas, paint, c - '0', x, numberY, scale);
                x += (CHAR_W + DIGIT_GAP) * scale;
            }
        }

        // Center the small "W" underneath the number.
        int wX = numberX + (numberWidthCells * scale - W_W * scale) / 2;
        if (wX < numberX) wX = numberX;
        int wY = startY + (LIGHTNING_H + GAP_CELLS) * scale;
        drawW(canvas, paint, wX, wY, scale);

        return bitmap;
    }

    public Bitmap renderWattage(double watts, int size) {
        return renderWattage(watts, size, 255);
    }

    private String formatWatts(double watts, int size) {
        if (watts < 0) watts = 0;
        int maxWatts = size >= 25 ? 999 : 99;
        if (watts > maxWatts) watts = maxWatts;
        return String.format(Locale.US, "%.0f", watts);
    }

    private void drawDigit(Canvas canvas, Paint paint, int d, int x, int y, int scale) {
        int[] pattern = DIGITS[d];
        for (int row = 0; row < pattern.length; row++) {
            int bits = pattern[row];
            for (int col = 0; col < CHAR_W; col++) {
                if (((bits >> (CHAR_W - 1 - col)) & 1) == 1) {
                    canvas.drawRect(
                            x + col * scale,
                            y + row * scale,
                            x + (col + 1) * scale,
                            y + (row + 1) * scale,
                            paint
                    );
                }
            }
        }
    }

    private void drawW(Canvas canvas, Paint paint, int x, int y, int scale) {
        for (int row = 0; row < W_PATTERN.length; row++) {
            for (int col = 0; col < W_PATTERN[row].length; col++) {
                if (W_PATTERN[row][col] == 1) {
                    canvas.drawRect(
                            x + col * scale,
                            y + row * scale,
                            x + (col + 1) * scale,
                            y + (row + 1) * scale,
                            paint
                    );
                }
            }
        }
    }

    private void drawLightning(Canvas canvas, Paint paint, int x, int y, int scale) {
        // The bolt "strikes" from top to bottom quickly (two rows per frame over
        // the first few frames), then stays fully lit for the rest of the cycle
        // so it remains clearly recognizable the large majority of the time.
        int rowsToShow;
        if (mLightningFrame < 3) {
            rowsToShow = (mLightningFrame + 1) * 2;
            if (rowsToShow > LIGHTNING_H) rowsToShow = LIGHTNING_H;
        } else {
            rowsToShow = LIGHTNING_H;
        }

        for (int row = 0; row < rowsToShow; row++) {
            int[] patternRow = LIGHTNING_PATTERN[row];
            for (int col = 0; col < patternRow.length; col++) {
                if (patternRow[col] == 1) {
                    canvas.drawRect(
                            x + col * scale,
                            y + row * scale,
                            x + (col + 1) * scale,
                            y + (row + 1) * scale,
                            paint
                    );
                }
            }
        }
    }
}
