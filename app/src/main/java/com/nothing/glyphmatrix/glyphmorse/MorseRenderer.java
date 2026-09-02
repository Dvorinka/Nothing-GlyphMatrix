package com.nothing.glyphmatrix.glyphmorse;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;

/**
 * Renders the current Morse symbol (dot, dash or blank) as a dot-matrix bitmap
 * sized to the Glyph Matrix (25x25 for Phone (3), 13x13 for Phone (4a) Pro).
 *
 * Layout on 25x25:
 *  - Top:    legend row showing the current letter's Morse pattern, with the
 *            active symbol highlighted bright and the rest dim.
 *  - Center: large dot or dash being sent (or a dim gap marker).
 *  - Bottom: the current letter character (dim), so the user can see which
 *            letter is being spelled out.
 *
 * On 13x13 only the center symbol is drawn (no room for legend/letter).
 */
public class MorseRenderer {

    public enum Symbol {
        DOT,
        DASH,
        BLANK
    }

    // 3x5 pixel font for A-Z (for showing the current letter at the bottom).
    private static final int[][] FONT = {
        {0b111, 0b101, 0b111, 0b101, 0b101}, // A
        {0b110, 0b101, 0b110, 0b101, 0b110}, // B
        {0b111, 0b100, 0b100, 0b100, 0b111}, // C
        {0b110, 0b101, 0b101, 0b101, 0b110}, // D
        {0b111, 0b100, 0b110, 0b100, 0b111}, // E
        {0b111, 0b100, 0b110, 0b100, 0b100}, // F
        {0b111, 0b100, 0b101, 0b101, 0b111}, // G
        {0b101, 0b101, 0b111, 0b101, 0b101}, // H
        {0b111, 0b010, 0b010, 0b010, 0b111}, // I
        {0b001, 0b001, 0b001, 0b101, 0b111}, // J
        {0b101, 0b101, 0b110, 0b101, 0b101}, // K
        {0b100, 0b100, 0b100, 0b101, 0b111}, // L
        {0b101, 0b111, 0b101, 0b101, 0b101}, // M
        {0b110, 0b101, 0b101, 0b101, 0b101}, // N
        {0b111, 0b101, 0b101, 0b101, 0b111}, // O
        {0b111, 0b101, 0b111, 0b100, 0b100}, // P
        {0b111, 0b101, 0b101, 0b110, 0b101}, // Q
        {0b111, 0b101, 0b110, 0b101, 0b101}, // R
        {0b111, 0b100, 0b111, 0b001, 0b111}, // S
        {0b111, 0b010, 0b010, 0b010, 0b010}, // T
        {0b101, 0b101, 0b101, 0b101, 0b111}, // U
        {0b101, 0b101, 0b101, 0b101, 0b010}, // V
        {0b101, 0b101, 0b111, 0b111, 0b101}, // W
        {0b101, 0b101, 0b010, 0b101, 0b101}, // X
        {0b101, 0b101, 0b010, 0b010, 0b010}, // Y
        {0b111, 0b001, 0b010, 0b100, 0b111}, // Z
    };

    public Bitmap renderSymbol(Symbol symbol, int size) {
        return renderSymbol(symbol, size, 255);
    }

    public Bitmap renderSymbol(Symbol symbol, int size, int brightness) {
        return renderStep(new MorseStep(symbol, "", '\0', -1), size, brightness);
    }

    /**
     * Render a full step, including the legend of the current letter's pattern
     * and the current letter character.
     */
    public Bitmap renderStep(MorseStep step, int size, int brightness) {
        Bitmap bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        canvas.drawColor(Color.BLACK);

        int b = Math.max(0, Math.min(255, brightness));
        Paint paint = new Paint();
        paint.setAntiAlias(false);
        paint.setDither(false);
        paint.setFilterBitmap(false);
        paint.setColor(Color.argb(255, b, b, b));

        Symbol symbol = step == null ? Symbol.BLANK : step.symbol;

        int cx = size / 2;
        int cy = size / 2;

        if (symbol == Symbol.DOT) {
            // Large, clear filled square dot.
            int dotSide = size >= 25 ? 5 : 3;
            int left = cx - dotSide / 2;
            int top = cy - dotSide / 2;
            paint.setColor(Color.argb(255, b, b, b));
            canvas.drawRect(left, top, left + dotSide, top + dotSide, paint);
        } else if (symbol == Symbol.DASH) {
            // Long, clear filled rectangle dash.
            int dashLen = size >= 25 ? 15 : 7;
            int dashH = size >= 25 ? 5 : 3;
            int left = cx - dashLen / 2;
            int top = cy - dashH / 2;
            paint.setColor(Color.argb(255, b, b, b));
            canvas.drawRect(left, top, left + dashLen, top + dashH, paint);
        } else {
            // BLANK: tiny dim centre marker so the gap is visualized.
            int marker = size >= 25 ? 2 : 1;
            int mb = Math.max(0, Math.min(255, (int) (b * 0.20f)));
            paint.setColor(Color.argb(255, mb, mb, mb));
            canvas.drawRect(cx - marker / 2, cy - marker / 2,
                    cx - marker / 2 + marker, cy - marker / 2 + marker, paint);
        }

        // Legend and letter character (25x25 only).
        if (size >= 25 && step != null) {
            if (step.pattern != null && step.pattern.length() > 0) {
                drawLegend(canvas, step.pattern, step.activeIndex, size, b);
            }
            if (step.letter != '\0') {
                drawLetter(canvas, step.letter, size, b);
            }
        }

        return bitmap;
    }

    /**
     * Draws the legend row near the top: one small dot/dash per symbol in the
     * pattern. The symbol at activeIndex is drawn bright; the others are dim.
     */
    private void drawLegend(Canvas canvas, String pattern, int activeIndex,
                            int size, int brightness) {
        int dotSide = 3;
        int dashLen = 7;
        int dashH = 3;
        int gap = 2;

        // Compute total width of the legend row.
        int totalW = 0;
        for (int i = 0; i < pattern.length(); i++) {
            totalW += (pattern.charAt(i) == '-') ? dashLen : dotSide;
            if (i < pattern.length() - 1) totalW += gap;
        }

        // Scale down if the legend overflows the matrix.
        if (totalW > size - 2) {
            float s = (float) (size - 2) / totalW;
            dotSide = Math.max(1, (int) (dotSide * s));
            dashLen = Math.max(2, (int) (dashLen * s));
            dashH = Math.max(1, (int) (dashH * s));
            gap = Math.max(1, (int) (gap * s));
            totalW = 0;
            for (int i = 0; i < pattern.length(); i++) {
                totalW += (pattern.charAt(i) == '-') ? dashLen : dotSide;
                if (i < pattern.length() - 1) totalW += gap;
            }
        }

        int x = (size - totalW) / 2;
        int y = 2;
        int dim = Math.max(0, Math.min(255, (int) (brightness * 0.25f)));

        Paint p = new Paint();
        p.setAntiAlias(false);
        p.setDither(false);
        p.setFilterBitmap(false);

        for (int i = 0; i < pattern.length(); i++) {
            boolean active = (i == activeIndex);
            int level = active ? brightness : dim;
            p.setColor(Color.argb(255, level, level, level));
            char c = pattern.charAt(i);
            if (c == '.') {
                canvas.drawRect(x, y, x + dotSide, y + dotSide, p);
                x += dotSide;
            } else { // '-'
                canvas.drawRect(x, y, x + dashLen, y + dashH, p);
                x += dashLen;
            }
            x += gap;
        }
    }

    /**
     * Draws the current letter character at the bottom of the matrix, dim,
     * so the user can see which letter is being spelled out.
     */
    private void drawLetter(Canvas canvas, char letter, int size, int brightness) {
        int index = letter - 'A';
        if (index < 0 || index >= FONT.length) return;

        int scale = 1;
        int charW = 3 * scale;
        int charH = 5 * scale;
        int x = (size - charW) / 2;
        int y = size - charH - 2;
        int dim = Math.max(0, Math.min(255, (int) (brightness * 0.30f)));

        Paint p = new Paint();
        p.setAntiAlias(false);
        p.setDither(false);
        p.setFilterBitmap(false);
        p.setColor(Color.argb(255, dim, dim, dim));

        int[] glyph = FONT[index];
        for (int row = 0; row < 5; row++) {
            int bits = glyph[row];
            for (int col = 0; col < 3; col++) {
                if (((bits >> (3 - 1 - col)) & 1) == 1) {
                    canvas.drawRect(x + col * scale, y + row * scale,
                            x + (col + 1) * scale, y + (row + 1) * scale, p);
                }
            }
        }
    }
}
