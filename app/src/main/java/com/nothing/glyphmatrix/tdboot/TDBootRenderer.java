package com.nothing.glyphmatrix.tdboot;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

/**
 * Renders a polished "TD Boot" sequence for the Nothing Glyph Matrix:
 * blinking cursor -> type "T" -> type "D" -> progress bar fill -> logo pulse
 * -> fade out. The TD logo is scaled to fill the matrix (2x on 25x25, 1x on
 * 13x13) so it is clean and well proportioned on both sizes. A subtle, dim
 * code-rain falls in the background on 25x25 matrices.
 */
public class TDBootRenderer {

    private static final int CYCLE_STEPS = 46;

    private static final int[][] FONT_T = {
        {1, 1, 1},
        {0, 1, 0},
        {0, 1, 0},
        {0, 1, 0},
        {0, 1, 0},
    };
    private static final int[][] FONT_D = {
        {1, 1, 0},
        {1, 0, 1},
        {1, 0, 1},
        {1, 0, 1},
        {1, 1, 0},
    };
    private static final int[][] FONT_LBRACE = {
        {0, 1, 1},
        {0, 1, 0},
        {1, 0, 0},
        {0, 1, 0},
        {0, 1, 1},
    };
    private static final int[][] FONT_RBRACE = {
        {1, 1, 0},
        {0, 1, 0},
        {0, 0, 1},
        {0, 1, 0},
        {1, 1, 0},
    };

    private final Random mRandom = new Random();
    private final List<Drop> mRain = new ArrayList<>();

    private int mStep = 0;
    private int mPulseStep = 0;
    private int mFadeStep = 0;

    public void advance() {
        Scene old = getScene();
        mStep = (mStep + 1) % CYCLE_STEPS;
        Scene next = getScene();
        if (next == Scene.PULSE && old != Scene.PULSE) {
            mPulseStep = 0;
        }
        if (next == Scene.FADEOUT && old != Scene.FADEOUT) {
            mFadeStep = 0;
        }
        updateRain();
    }

    public void restart() {
        mStep = 0;
        mPulseStep = 0;
        mFadeStep = 0;
    }

    public Bitmap render(int size, int brightness) {
        Bitmap bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        canvas.drawColor(0xFF000000);

        float mul = getSceneMultiplier();
        int b = (int) (brightness * mul);
        b = Math.max(0, Math.min(255, b));

        Paint paint = new Paint();
        paint.setAntiAlias(false);
        paint.setFilterBitmap(false);
        paint.setDither(false);
        paint.setColor(Color.argb(255, b, b, b));

        int scale = (size >= 25) ? 2 : 1;

        if (size >= 25) {
            drawRain(canvas, size, b);
        }

        Scene scene = getScene();
        switch (scene) {
            case CURSOR:
                drawCursor(canvas, paint, size, scale, mStep % 2 == 0);
                break;
            case TYPE_T:
                drawLetter(canvas, paint, FONT_T, size, scale, getTextStartX(size, scale, 1));
                drawCursor(canvas, paint, size, scale, mStep % 2 == 0);
                break;
            case TYPE_D:
                drawLetter(canvas, paint, FONT_T, size, scale, getTextStartX(size, scale, 2));
                drawLetter(canvas, paint, FONT_D, size, scale,
                        getTextStartX(size, scale, 2) + (FONT_T[0].length + 1) * scale);
                drawCursor(canvas, paint, size, scale, mStep % 2 == 0);
                break;
            case BRACKETS:
                drawLogoWithBraces(canvas, paint, size, scale);
                break;
            case PROGRESS:
            case PULSE:
            case FADEOUT:
                drawLogo(canvas, paint, size, scale);
                if (scene == Scene.PROGRESS) {
                    drawProgressBar(canvas, paint, size);
                    drawSpinner(canvas, paint, size);
                }
                if (scene == Scene.PULSE) {
                    drawOkDot(canvas, paint, size);
                    mPulseStep = (mPulseStep + 1) % 12;
                }
                if (scene == Scene.FADEOUT) {
                    mFadeStep = Math.min(11, mFadeStep + 1);
                }
                break;
        }

        return bitmap;
    }

    public Scene getScene() {
        if (mStep < 4) return Scene.CURSOR;
        if (mStep < 6) return Scene.TYPE_T;
        if (mStep < 8) return Scene.TYPE_D;
        if (mStep < 10) return Scene.BRACKETS;
        if (mStep < 22) return Scene.PROGRESS;
        if (mStep < 34) return Scene.PULSE;
        return Scene.FADEOUT;
    }

    public int getStep() {
        return mStep;
    }

    private float getSceneMultiplier() {
        Scene scene = getScene();
        if (scene == Scene.PULSE) {
            float p = mPulseStep / 11.0f;
            return 0.5f + 0.5f * (float) Math.sin(p * Math.PI);
        }
        if (scene == Scene.FADEOUT) {
            return 1.0f - (mFadeStep / 11.0f);
        }
        return 1.0f;
    }

    private void drawLogo(Canvas canvas, Paint paint, int size, int scale) {
        int startX = getTextStartX(size, scale, 2);
        int gap = 1;
        drawLetter(canvas, paint, FONT_T, size, scale, startX);
        drawLetter(canvas, paint, FONT_D, size, scale,
                startX + (FONT_T[0].length + gap) * scale);
    }

    /**
     * Draws {TD} with braces at 1x and TD at 2x on 25x25.
     * On 13x13, braces are skipped (not enough room) and TD is shown at 1x.
     */
    private void drawLogoWithBraces(Canvas canvas, Paint paint, int size, int scale) {
        if (size < 25) {
            drawLogo(canvas, paint, size, scale);
            return;
        }

        // 25x25: { TD } with braces at 1x, TD at 2x.
        int braceScale = 1;
        int tdScale = scale;
        int gap = 1;
        int tdW = (FONT_T[0].length + 1 + FONT_D[0].length) * tdScale;
        int totalW = 3 + gap + tdW + gap + 3;
        int startX = (size - totalW) / 2;
        int x = startX;

        int braceY = (size - 5) / 2;
        drawLetterAt(canvas, paint, FONT_LBRACE, x, braceY, braceScale);
        x += 3 + gap;

        int tdY = (size - 5 * tdScale) / 2;
        drawLetterAt(canvas, paint, FONT_T, x, tdY, tdScale);
        x += (FONT_T[0].length + 1) * tdScale;
        drawLetterAt(canvas, paint, FONT_D, x, tdY, tdScale);
        x += FONT_D[0].length * tdScale + gap;

        drawLetterAt(canvas, paint, FONT_RBRACE, x, braceY, braceScale);
    }

    /**
     * Draws a letter at an explicit y position (not vertically centered).
     */
    private void drawLetterAt(Canvas canvas, Paint paint, int[][] letter,
                             int x, int y, int scale) {
        int rows = letter.length;
        int cols = letter[0].length;
        for (int row = 0; row < rows; row++) {
            for (int col = 0; col < cols; col++) {
                if (letter[row][col] == 1) {
                    int px = x + col * scale;
                    int py = y + row * scale;
                    canvas.drawRect(px, py, px + scale, py + scale, paint);
                }
            }
        }
    }

    private void drawLetter(Canvas canvas, Paint paint, int[][] letter, int size,
                            int scale, int x) {
        int rows = letter.length;
        int cols = letter[0].length;
        int y = (size - rows * scale) / 2;

        for (int row = 0; row < rows; row++) {
            for (int col = 0; col < cols; col++) {
                if (letter[row][col] == 1) {
                    int px = x + col * scale;
                    int py = y + row * scale;
                    if (px >= 0 && px + scale <= size && py >= 0 && py + scale <= size) {
                        canvas.drawRect(px, py, px + scale, py + scale, paint);
                    }
                }
            }
        }
    }

    private void drawCursor(Canvas canvas, Paint paint, int size, int scale, boolean show) {
        if (!show) return;

        int cursorW = scale * 2;
        int startX;
        if (getScene() == Scene.TYPE_D) {
            // Cursor after TD.
            startX = getTextStartX(size, scale, 2) + (FONT_T[0].length + 1 + FONT_D[0].length) * scale;
        } else if (getScene() == Scene.TYPE_T) {
            // Cursor after T.
            startX = getTextStartX(size, scale, 1) + FONT_T[0].length * scale;
        } else if (getScene().ordinal() >= Scene.BRACKETS.ordinal()) {
            // Cursor after TD.
            startX = getTextStartX(size, scale, 2) + (FONT_T[0].length + 1 + FONT_D[0].length) * scale;
        } else {
            // Cursor before T (CURSOR scene).
            startX = getTextStartX(size, scale, 1);
        }

        int cursorY = (size + FONT_T.length * scale) / 2;
        if (cursorY >= size) cursorY = size - 1;
        canvas.drawRect(startX, cursorY, startX + cursorW, cursorY + scale, paint);
    }

    private void drawProgressBar(Canvas canvas, Paint paint, int size) {
        int barW = size >= 25 ? 15 : 9;
        int barH = size >= 25 ? 3 : 2;
        int startX = (size - barW) / 2;
        int startY = size - (size >= 25 ? 5 : 3);

        int stepInProgress = mStep - 10;
        int totalSteps = 12;
        int fill = Math.min(barW, ((stepInProgress + 1) * barW) / totalSteps);

        if (barH >= 3) {
            // Hollow bar with 1px border on 25x25.
            canvas.drawRect(startX, startY, startX + barW, startY + barH, paint);
            // Always draw the black "unfilled" inner rectangle.
            int innerX = startX + 1;
            int innerY = startY + 1;
            int innerW = barW - 2;
            int innerH = barH - 2;
            int fillW = Math.min(fill, innerW);
            canvas.drawRect(innerX + fillW, innerY, innerX + innerW, innerY + innerH,
                    getBlackPaint());
        } else {
            // Solid bar on 13x13.
            canvas.drawRect(startX, startY, startX + fill, startY + barH, paint);
        }
    }

    private void drawSpinner(Canvas canvas, Paint paint, int size) {
        int[][] spinner = {
            {0, 0, 1},
            {0, 1, 0},
            {1, 0, 0},
        };
        int stepInProgress = mStep - 10;
        int frame = stepInProgress % 4;

        int sx = size >= 25 ? 21 : 10;
        int sy = 2;
        int[][] rotated = rotate3x3(spinner, frame);

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 3; col++) {
                if (rotated[row][col] == 1) {
                    canvas.drawRect(sx + col, sy + row, sx + col + 1, sy + row + 1, paint);
                }
            }
        }
    }

    private void drawOkDot(Canvas canvas, Paint paint, int size) {
        int dotSize = size >= 25 ? 2 : 1;
        int x = size - (size >= 25 ? 6 : 4);
        int y = size / 2 + FONT_T.length / 2 + 1;
        if (size >= 25) {
            y = size / 2 + FONT_T.length + 2;
        }
        canvas.drawRect(x, y, x + dotSize, y + dotSize, paint);
    }

    private int getTextStartX(int size, int scale, int charCount) {
        int textW;
        if (charCount == 1) {
            textW = FONT_T[0].length;
        } else {
            textW = FONT_T[0].length + 1 + FONT_D[0].length;
        }
        return (size - textW * scale) / 2;
    }

    private void drawRain(Canvas canvas, int size, int brightness) {
        // Dim rain so the TD logo stays the focal point.
        int rainB = Math.max(0, Math.min(255, (int) (brightness * 0.30f)));
        Paint rainPaint = new Paint();
        rainPaint.setAntiAlias(false);
        rainPaint.setFilterBitmap(false);
        rainPaint.setDither(false);
        rainPaint.setColor(Color.argb(255, rainB, rainB, rainB));

        for (Drop d : mRain) {
            int ds = Math.max(1, d.size);
            int x = d.x;
            int y = (int) d.y;
            if (y >= 0 && y < size) {
                canvas.drawRect(x, y, x + ds, y + ds, rainPaint);
            }
            for (int i = 1; i < d.length; i++) {
                int ty = y - i;
                if (ty >= 0 && ty < size) {
                    canvas.drawRect(x, ty, x + ds, ty + ds, rainPaint);
                }
            }
        }
    }

    private void updateRain() {
        Iterator<Drop> it = mRain.iterator();
        while (it.hasNext()) {
            Drop d = it.next();
            d.y += d.speed;
            if (d.y - d.length > 25) {
                it.remove();
            }
        }

        if (mRandom.nextFloat() < 0.15f) {
            Drop d = new Drop();
            d.x = mRandom.nextInt(25);
            d.y = 0;
            d.speed = 0.5f + mRandom.nextFloat() * 1.0f;
            d.length = 1 + mRandom.nextInt(4);
            d.size = 1;
            mRain.add(d);
        }

        while (mRain.size() > 16) {
            mRain.remove(0);
        }
    }

    private int[][] rotate3x3(int[][] m, int steps) {
        int[][] out = new int[3][3];
        for (int r = 0; r < 3; r++) {
            for (int c = 0; c < 3; c++) {
                int srcR = r, srcC = c;
                for (int i = 0; i < steps; i++) {
                    int oldR = srcR, oldC = srcC;
                    srcR = oldC;
                    srcC = 2 - oldR;
                }
                out[r][c] = m[srcR][srcC];
            }
        }
        return out;
    }

    private Paint getBlackPaint() {
        Paint p = new Paint();
        p.setAntiAlias(false);
        p.setFilterBitmap(false);
        p.setDither(false);
        p.setColor(0xFF000000);
        return p;
    }

    public enum Scene { CURSOR, TYPE_T, TYPE_D, BRACKETS, PROGRESS, PULSE, FADEOUT }

    private static class Drop {
        int x;
        float y;
        float speed;
        int length;
        int size;
    }
}
