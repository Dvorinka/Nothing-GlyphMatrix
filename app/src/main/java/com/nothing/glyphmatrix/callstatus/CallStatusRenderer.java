package com.nothing.glyphmatrix.callstatus;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;

/**
 * Renders Glyph Matrix scenes for the Call Status toy:
 *  - IDLE: a solid, clearly recognizable phone handset.
 *  - CALLING: the handset with radiating wave arcs (a sonar-style pulse) to
 *    the right, conveying an outgoing call.
 *  - BUSY: the word BUSY, with a brief build-up animation for transitions.
 *
 * Both 25x25 (Phone 3) and 13x13 (Phone 4a Pro) are supported.
 */
public class CallStatusRenderer {

    // 3x5 letter patterns for B, U, S, Y.
    private static final int[][] LETTERS = {
        {0b110, 0b101, 0b110, 0b101, 0b110}, // B
        {0b101, 0b101, 0b101, 0b101, 0b110}, // U
        {0b011, 0b100, 0b010, 0b001, 0b110}, // S
        {0b101, 0b101, 0b010, 0b010, 0b010}, // Y
    };

    private static final int CHAR_W = 3;
    private static final int CHAR_H = 5;

    // 7x10 classic telephone handset shape: earpiece (top-right), mouthpiece
    // (bottom-left), connected by a curved handle. This reads clearly as a
    // phone handset at both matrix sizes.
    private static final int[][] PHONE = {
        {0, 0, 1, 1, 1, 0, 0},
        {0, 1, 1, 1, 1, 1, 0},
        {1, 1, 1, 1, 1, 1, 1},
        {1, 1, 0, 0, 0, 1, 1},
        {0, 1, 0, 0, 0, 1, 0},
        {0, 1, 0, 0, 0, 1, 0},
        {1, 1, 0, 0, 0, 1, 1},
        {1, 1, 1, 1, 1, 1, 1},
        {0, 1, 1, 1, 1, 1, 0},
        {0, 0, 1, 1, 1, 0, 0},
    };

    private static final int PHONE_W = 7;
    private static final int PHONE_H = 10;

    // A 2x7 right-parenthesis ")" arc used for the radiating wave fronts.
    private static final int[][] ARC = {
        {1, 0},
        {0, 1},
        {0, 1},
        {0, 1},
        {0, 1},
        {0, 1},
        {1, 0},
    };
    private static final int ARC_W = 2;
    private static final int ARC_H = 7;

    private static final int GAP_CELLS = 1;

    /**
     * Render the IDLE scene: just the solid phone handset, centered.
     */
    public Bitmap renderIdle(int size, int brightness) {
        Bitmap bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        canvas.drawColor(0xFF000000);

        int b = Math.max(0, Math.min(255, brightness));
        Paint paint = new Paint();
        paint.setAntiAlias(false);
        paint.setDither(false);
        paint.setFilterBitmap(false);

        int scale = size >= 25 ? 2 : 1;
        int phoneW = PHONE_W * scale;
        int phoneH = PHONE_H * scale;
        int phoneX = (size - phoneW) / 2;
        int phoneY = (size - phoneH) / 2;

        drawPattern(canvas, paint, PHONE, phoneX, phoneY, scale, b);
        return bitmap;
    }

    /**
     * @param frame     calling animation frame. 0 = handset only (idle); >=1
     *                  drives the radiating wave pulse outward.
     * @param size      target bitmap size
     * @param brightness 0..255
     * @return a size x size ARGB bitmap
     */
    public Bitmap renderCalling(int frame, int size, int brightness) {
        Bitmap bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        canvas.drawColor(0xFF000000);

        int b = Math.max(0, Math.min(255, brightness));
        Paint paint = new Paint();
        paint.setAntiAlias(false);
        paint.setDither(false);
        paint.setFilterBitmap(false);

        int scale = size >= 25 ? 2 : 1;
        int phoneW = PHONE_W * scale;
        int phoneH = PHONE_H * scale;

        // Place the handset on the left, vertically centered, leaving room on
        // the right for the radiating waves.
        int phoneX = 0;
        int phoneY = (size - phoneH) / 2;

        drawPattern(canvas, paint, PHONE, phoneX, phoneY, scale, b);

        if (frame > 0) {
            drawRadiatingWaves(canvas, paint, frame, phoneX + phoneW, phoneY,
                    phoneH, size, scale, b);
        }

        return bitmap;
    }

    /**
     * Draw radiating ")" wave arcs to the right of the handset. A bright pulse
     * travels outward; a dimmer tail follows it, giving a sonar/radiating feel.
     */
    private void drawRadiatingWaves(Canvas canvas, Paint paint, int frame,
                                    int startX, int phoneY, int phoneH,
                                    int size, int scale, int brightness) {
        // Use a smaller arc scale so multiple arcs fit even on 25x25.
        int arcScale = (scale >= 2) ? 1 : 1;
        int arcW = ARC_W * arcScale;
        int arcH = ARC_H * arcScale;
        int avail = size - startX;
        int numArcs = 3;
        int gap = 1; // 1px gap between arcs
        int maxFit = avail / (arcW + gap);
        if (numArcs > maxFit) numArcs = maxFit;
        if (numArcs < 1) return;

        int regionX = startX + 1;
        int step = arcW + gap;

        int pulse = (frame - 1) % numArcs;

        for (int i = 0; i < numArcs; i++) {
            int x = regionX + i * step;
            if (x + arcW > size) break;

            // Brightness: the pulse arc is full, the trailing arcs fade.
            int level;
            if (i == pulse) {
                level = brightness;
            } else {
                int behind = (pulse - i + numArcs) % numArcs;
                if (behind == 1) {
                    level = (brightness * 45) / 100;
                } else if (behind == 2) {
                    level = (brightness * 20) / 100;
                } else {
                    level = 0;
                }
            }
            if (level <= 0) continue;

            drawPattern(canvas, paint, ARC, x, phoneY + (phoneH - arcH) / 2,
                    arcScale, level);
        }
    }

    /**
     * @param lettersShown how many letters of BUSY to show (1..4). Used for the
     *                     transition animation; pass 4 for the final BUSY sign.
     * @param size         target bitmap size
     * @param brightness   0..255
     * @return a size x size ARGB bitmap
     */
    public Bitmap renderBusy(int lettersShown, int size, int brightness) {
        Bitmap bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        canvas.drawColor(0xFF000000);

        int b = Math.max(0, Math.min(255, brightness));
        Paint paint = new Paint();
        paint.setAntiAlias(false);
        paint.setDither(false);
        paint.setFilterBitmap(false);
        paint.setColor(Color.argb(255, b, b, b));

        int count = Math.max(1, Math.min(4, lettersShown));

        if (size >= 25) {
            // One row: B U S Y with 1px gaps, scale 2 (bold and centered).
            int scale = 2;
            int gap = 1;
            int totalW = count * CHAR_W * scale + (count - 1) * gap;
            int totalH = CHAR_H * scale;
            int startX = (size - totalW) / 2;
            int startY = (size - totalH) / 2;

            int x = startX;
            for (int i = 0; i < count; i++) {
                drawLetter(canvas, paint, LETTERS[i], x, startY, scale);
                x += CHAR_W * scale + gap;
            }
        } else {
            // 13x13: 2x2 grid at scale 1 when all 4 letters are shown.
            // For partial build-up, just add letters top-left, top-right,
            // bottom-left, bottom-right in that order.
            int scale = 1;
            int pairW = 2 * CHAR_W * scale;
            int pairH = CHAR_H * scale;

            if (count <= 2) {
                // Place letters on the top row.
                int totalW = count * CHAR_W * scale;
                int startX = (size - totalW) / 2;
                int startY = (size - CHAR_H * scale) / 2;
                int x = startX;
                for (int i = 0; i < count; i++) {
                    drawLetter(canvas, paint, LETTERS[i], x, startY, scale);
                    x += CHAR_W * scale;
                }
            } else {
                int gridW = pairW;
                int gridH = 2 * pairH + GAP_CELLS * scale;
                int startX = (size - gridW) / 2;
                int startY = (size - gridH) / 2;

                // Top row: B, U
                int x = startX;
                drawLetter(canvas, paint, LETTERS[0], x, startY, scale);
                if (count >= 2) {
                    x += CHAR_W * scale;
                    drawLetter(canvas, paint, LETTERS[1], x, startY, scale);
                }

                // Bottom row: S, Y
                int y2 = startY + pairH + GAP_CELLS * scale;
                x = startX;
                if (count >= 3) {
                    drawLetter(canvas, paint, LETTERS[2], x, y2, scale);
                }
                if (count >= 4) {
                    x += CHAR_W * scale;
                    drawLetter(canvas, paint, LETTERS[3], x, y2, scale);
                }
            }
        }

        return bitmap;
    }

    private void drawPattern(Canvas canvas, Paint paint, int[][] pattern,
                             int x, int y, int scale, int brightness) {
        int b = Math.max(0, Math.min(255, brightness));
        paint.setColor(Color.argb(255, b, b, b));
        for (int row = 0; row < pattern.length; row++) {
            for (int col = 0; col < pattern[row].length; col++) {
                if (pattern[row][col] == 1) {
                    int drawX = x + col * scale;
                    int drawY = y + row * scale;
                    canvas.drawRect(drawX, drawY, drawX + scale, drawY + scale, paint);
                }
            }
        }
    }

    private void drawLetter(Canvas canvas, Paint paint, int[] letter,
                            int x, int y, int scale) {
        for (int row = 0; row < letter.length; row++) {
            int bits = letter[row];
            for (int col = 0; col < CHAR_W; col++) {
                if (((bits >> (CHAR_W - 1 - col)) & 1) == 1) {
                    int drawX = x + col * scale;
                    int drawY = y + row * scale;
                    canvas.drawRect(drawX, drawY, drawX + scale, drawY + scale, paint);
                }
            }
        }
    }
}
