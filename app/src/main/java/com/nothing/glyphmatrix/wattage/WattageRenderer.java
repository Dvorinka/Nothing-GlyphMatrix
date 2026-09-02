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
 * Layout: a clean classic lightning bolt on the left, the wattage number on
 * the right. The bolt animates by "striking" from top to bottom over a few
 * frames, then stays fully lit. No unit label — the bolt itself communicates
 * "charging/power".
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

    // Classic lightning bolt, 5 wide x 11 tall.
    // Top-right corner down to a kink in the middle, then sharp angle to
    // bottom-left point. Filled so it reads clearly at small sizes.
    //        ##
    //       ###
    //      ####
    //     ####
    //    ####
    //   #######
    //   ####
    //  ###
    //  ##
    // #
    //#
    private static final int[][] BOLT = {
            {0, 0, 0, 1, 1},
            {0, 0, 1, 1, 1},
            {0, 1, 1, 1, 1},
            {0, 1, 1, 1, 0},
            {1, 1, 1, 1, 0},
            {1, 1, 1, 1, 1},
            {1, 1, 1, 1, 0},
            {1, 1, 1, 0, 0},
            {1, 1, 0, 0, 0},
            {1, 0, 0, 0, 0},
            {0, 0, 0, 0, 0},
    };
    private static final int BOLT_W = 5;
    private static final int BOLT_H = 11;

    // One blank pixel column between the number and the bolt.
    private static final int GAP_CELLS = 1;

    private int mBoltFrame = 0;
    private static final int BOLT_CYCLE = 16;

    /**
     * Call once per update tick to advance the bolt animation. The bolt
     * "strikes" from top to bottom over a few frames, then stays fully lit
     * for the rest of the cycle so it remains clearly recognizable.
     */
    public void advance() {
        mBoltFrame = (mBoltFrame + 1) % BOLT_CYCLE;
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

        int b = Math.max(0, Math.min(255, brightness));
        Paint paint = new Paint();
        paint.setAntiAlias(false);
        paint.setDither(false);
        paint.setFilterBitmap(false);
        paint.setColor(Color.argb(255, b, b, b));

        renderLayout(canvas, paint, number, digitCount, size);

        return bitmap;
    }

    public Bitmap renderWattage(double watts, int size) {
        return renderWattage(watts, size, 255);
    }

    /**
     * Unified layout for both 25x25 and 13x13: bolt on the left, number on
     * the right, vertically centered. The scale is computed to fit both
     * dimensions. On 13x13 the bolt is naturally smaller.
     */
    private void renderLayout(Canvas canvas, Paint paint, String number,
                              int digitCount, int size) {
        int numberWidthCells = digitCount * CHAR_W + (digitCount - 1) * DIGIT_GAP;
        int totalWidthCells = BOLT_W + GAP_CELLS + numberWidthCells;
        int totalHeightCells = Math.max(BOLT_H, CHAR_H);

        // Scale to fit both width and height.
        int scale = Math.max(1, Math.min(size / totalWidthCells, size / totalHeightCells));

        // If the layout doesn't fit at scale 1, drop trailing digits from the
        // number (rare on 13x13 with 3-digit wattage).
        while (scale < 1 && digitCount > 1) {
            digitCount--;
            number = number.substring(0, digitCount);
            numberWidthCells = digitCount * CHAR_W + (digitCount - 1) * DIGIT_GAP;
            totalWidthCells = BOLT_W + GAP_CELLS + numberWidthCells;
            scale = Math.max(1, Math.min(size / totalWidthCells, size / totalHeightCells));
        }

        int totalW = totalWidthCells * scale;
        int totalH = totalHeightCells * scale;
        int startX = (size - totalW) / 2;
        int startY = (size - totalH) / 2;

        // Draw bolt on the left, vertically centered in the layout.
        int boltY = startY + ((totalHeightCells - BOLT_H) / 2) * scale;
        drawBolt(canvas, paint, startX, boltY, scale);

        // Draw number to the right of bolt, vertically centered.
        int numberX = startX + (BOLT_W + GAP_CELLS) * scale;
        int numberY = startY + ((totalHeightCells - CHAR_H) / 2) * scale;
        int x = numberX;
        for (int i = 0; i < digitCount; i++) {
            char c = number.charAt(i);
            if (c >= '0' && c <= '9') {
                drawDigit(canvas, paint, c - '0', x, numberY, scale);
                x += (CHAR_W + DIGIT_GAP) * scale;
            }
        }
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

    private void drawBolt(Canvas canvas, Paint paint, int x, int y, int scale) {
        // The bolt "strikes" from top to bottom quickly (a few rows per frame
        // over the first 3 frames), then stays fully lit for the rest of the
        // cycle so it remains clearly recognizable the large majority of the
        // time.
        int rowsToShow;
        if (mBoltFrame < 3) {
            rowsToShow = (mBoltFrame + 1) * 4;
            if (rowsToShow > BOLT_H) rowsToShow = BOLT_H;
        } else {
            rowsToShow = BOLT_H;
        }

        for (int row = 0; row < rowsToShow; row++) {
            int[] patternRow = BOLT[row];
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
