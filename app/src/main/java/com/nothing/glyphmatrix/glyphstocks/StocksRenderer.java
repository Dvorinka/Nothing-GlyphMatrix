package com.nothing.glyphmatrix.glyphstocks;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;

import java.util.List;

/**
 * Renders stock ticker data on the Glyph Matrix (25x25 or 13x13).
 *
 * Each stock gets TWO sub-pages that alternate:
 *  - Sub-page A: the ticker symbol (e.g. AAPL), filling the full matrix
 *  - Sub-page B: the price + up/down arrow, filling the full matrix
 *
 * Text is drawn with non-uniform scaling (wider horizontally than vertically
 * when needed) to fill as much of the matrix as possible, making it large and
 * readable on the small 25x25 grid.
 */
public class StocksRenderer {

    // 3x5 font for A-Z (uppercase).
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

    // 3x5 digits.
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

    // Up arrow (3x5).
    private static final int[] ARROW_UP = {0b001, 0b011, 0b111, 0b001, 0b001};
    // Down arrow (3x5).
    private static final int[] ARROW_DOWN = {0b001, 0b001, 0b111, 0b011, 0b001};

    private static final int CHAR_W = 3;
    private static final int CHAR_H = 5;

    // Each stock shows ticker for FRAMES_PER_SUBPAGE frames, then price for
    // FRAMES_PER_SUBPAGE frames, then moves to the next stock.
    private static final int FRAMES_PER_SUBPAGE = 10; // ~2.5s at 4fps

    private List<StockData> mStocks;
    private int mCurrentStock = 0;
    private int mFrameInSubpage = 0;

    public void setStocks(List<StockData> stocks) {
        mStocks = stocks;
        mCurrentStock = 0;
        mFrameInSubpage = 0;
    }

    public void advance() {
        mFrameInSubpage++;
        if (mFrameInSubpage >= FRAMES_PER_SUBPAGE) {
            mFrameInSubpage = 0;
            // Every 2 sub-pages, move to the next stock.
            // We track this via a sub-page counter.
            mSubPage = (mSubPage + 1) % 2;
            if (mSubPage == 0) {
                if (mStocks != null && !mStocks.isEmpty()) {
                    mCurrentStock = (mCurrentStock + 1) % mStocks.size();
                }
            }
        }
    }

    private int mSubPage = 0; // 0 = ticker, 1 = price

    public int getCurrentIndex() {
        return mCurrentStock;
    }

    public boolean isShowingTicker() {
        return mSubPage == 0;
    }

    public Bitmap render(int size, int brightness) {
        Bitmap bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        canvas.drawColor(Color.BLACK);

        int b = Math.max(0, Math.min(255, brightness));
        Paint paint = new Paint();
        paint.setAntiAlias(false);
        paint.setFilterBitmap(false);
        paint.setDither(false);
        paint.setColor(Color.argb(255, b, b, b));

        if (mStocks == null || mStocks.isEmpty()) {
            drawLoading(canvas, paint, size);
            return bitmap;
        }

        StockData stock = mStocks.get(mCurrentStock);

        if (size <= 13) {
            // 13x13: just show the ticker, as big as possible.
            drawTickerFull(canvas, paint, stock.symbol, size);
        } else {
            // 25x25: alternate between ticker and price, each filling the matrix.
            if (mSubPage == 0) {
                drawTickerFull(canvas, paint, stock.symbol, size);
            } else {
                drawPriceFull(canvas, paint, stock, size, b);
            }
        }

        // Page indicator dots at the very bottom.
        if (size >= 25 && mStocks.size() > 1) {
            drawPageDots(canvas, size, b, mStocks.size());
        }

        return bitmap;
    }

    /**
     * Draws the ticker symbol filling the entire matrix.
     * Uses non-uniform scaling: scale X to fit width, scale Y to fill height.
     */
    private void drawTickerFull(Canvas canvas, Paint paint, String symbol, int size) {
        int charCount = symbol.length();
        // Reserve 2 rows at bottom for page dots on 25x25.
        int availH = size - (size >= 25 ? 3 : 0);
        int availW = size;

        // Limit charCount to what fits at scaleX >= 1.
        int maxChars = availW / CHAR_W;
        if (charCount > maxChars) charCount = maxChars;

        // Scale X: fit all characters within availW. No gaps between chars.
        int scaleX = availW / (charCount * CHAR_W);
        if (scaleX < 1) scaleX = 1;

        // Scale Y: fill the available height. Allow up to 5x for max size.
        int scaleY = availH / CHAR_H;
        if (scaleY < 1) scaleY = 1;
        // Cap Y scale so it doesn't look too stretched (max 2x the X scale).
        if (scaleY > scaleX * 2) scaleY = scaleX * 2;

        int totalW = charCount * CHAR_W * scaleX;
        int totalH = CHAR_H * scaleY;
        int startX = (size - totalW) / 2;
        int startY = Math.round((availH - totalH) / 2.0f);

        int x = startX;
        for (int i = 0; i < charCount; i++) {
            char c = symbol.charAt(i);
            int idx = charToFontIndex(c);
            if (idx >= 0) {
                drawGlyphScaled(canvas, paint, FONT[idx], x, startY, scaleX, scaleY);
            }
            x += CHAR_W * scaleX;
        }
    }

    /**
     * Draws the price filling the entire matrix. Up/down is indicated by a
     * small triangle in the top-right corner (bright = up, dim = down) so it
     * doesn't steal width from the price digits.
     */
    private void drawPriceFull(Canvas canvas, Paint paint, StockData stock, int size, int b) {
        String price = String.valueOf(Math.round(stock.price));
        int[] arrow = stock.up ? ARROW_UP : ARROW_DOWN;

        int availH = size - (size >= 25 ? 3 : 0);
        // Reserve space for the arrow (3px + 1px gap) on the right.
        int availW = size - 4;

        // Limit price chars to what fits at scaleX >= 1.
        int priceChars = price.length();
        int maxChars = availW / CHAR_W;
        if (priceChars > maxChars) priceChars = maxChars;

        int scaleX = availW / (priceChars * CHAR_W);
        if (scaleX < 1) scaleX = 1;

        int scaleY = availH / CHAR_H;
        if (scaleY < 1) scaleY = 1;
        if (scaleY > scaleX * 2) scaleY = scaleX * 2;

        int totalW = priceChars * CHAR_W * scaleX;
        int totalH = CHAR_H * scaleY;
        int startX = (availW - totalW) / 2;
        int startY = Math.round((availH - totalH) / 2.0f);

        // Draw price digits.
        int x = startX;
        for (int i = 0; i < priceChars; i++) {
            char c = price.charAt(i);
            if (c >= '0' && c <= '9') {
                drawGlyphScaled(canvas, paint, DIGITS[c - '0'], x, startY, scaleX, scaleY);
            }
            x += CHAR_W * scaleX;
        }

        // Small up/down arrow in the top-right corner (1x scale, 3x5 pixels).
        int arrowLevel = stock.up ? b : (b * 45 / 100);
        Paint ap = new Paint();
        ap.setAntiAlias(false);
        ap.setFilterBitmap(false);
        ap.setDither(false);
        ap.setColor(Color.argb(255, arrowLevel, arrowLevel, arrowLevel));
        drawGlyphScaled(canvas, ap, arrow, size - 4, 0, 1, 1);
    }

    /**
     * Draws a glyph with independent X and Y scaling.
     */
    private void drawGlyphScaled(Canvas canvas, Paint paint, int[] glyph,
                                 int x, int y, int sx, int sy) {
        for (int row = 0; row < CHAR_H; row++) {
            int bits = glyph[row];
            for (int col = 0; col < CHAR_W; col++) {
                if (((bits >> (CHAR_W - 1 - col)) & 1) == 1) {
                    canvas.drawRect(
                            x + col * sx,
                            y + row * sy,
                            x + (col + 1) * sx,
                            y + (row + 1) * sy,
                            paint
                    );
                }
            }
        }
    }

    private void drawPageDots(Canvas canvas, int size, int b, int count) {
        int dots = Math.min(count, 10);
        int dotSize = 1;
        int gap = 1;
        int totalW = dots * dotSize + (dots - 1) * gap;
        int x = (size - totalW) / 2;
        int y = size - 2;
        int activeDot = mCurrentStock % dots;
        for (int i = 0; i < dots; i++) {
            int level = (i == activeDot) ? b : (b * 20 / 100);
            Paint p = new Paint();
            p.setAntiAlias(false);
            p.setDither(false);
            p.setFilterBitmap(false);
            p.setColor(Color.argb(255, level, level, level));
            canvas.drawRect(x, y, x + dotSize, y + dotSize, p);
            x += dotSize + gap;
        }
    }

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
            int level = Math.max(0, Math.min(255, (int) (255 * intensity)));
            Paint p = new Paint();
            p.setAntiAlias(false);
            p.setDither(false);
            p.setFilterBitmap(false);
            p.setColor(Color.argb(255, level, level, level));
            if (x >= 0 && y >= 0 && x < size && y < size) {
                canvas.drawRect(x, y, x + 1, y + 1, p);
            }
        }
    }

    private static int charToFontIndex(char c) {
        if (c >= 'A' && c <= 'Z') return c - 'A';
        if (c >= 'a' && c <= 'z') return c - 'a';
        return -1;
    }
}
