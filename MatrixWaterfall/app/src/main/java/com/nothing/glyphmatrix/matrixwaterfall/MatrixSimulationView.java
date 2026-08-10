package com.nothing.glyphmatrix.matrixwaterfall;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.View;

/**
 * Preview view that renders a Glyph Matrix bitmap as individual LED dots with
 * visible spacing between them, closely resembling the real Nothing phone's
 * Glyph Matrix hardware. Each lit pixel is drawn as a rounded-rectangle dot
 * centered within its cell, leaving a black gap on all sides.
 */
public class MatrixSimulationView extends View {

    private Bitmap mBitmap;
    private final Paint mDotPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private int[] mPixels = new int[0];

    public MatrixSimulationView(Context context) {
        super(context);
        init();
    }

    public MatrixSimulationView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public MatrixSimulationView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        mDotPaint.setDither(false);
        setBackgroundColor(0xFF000000);
    }

    public void setBitmap(Bitmap bitmap) {
        mBitmap = bitmap;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (mBitmap == null) return;

        int bmpW = mBitmap.getWidth();
        int bmpH = mBitmap.getHeight();

        if (mPixels.length != bmpW * bmpH) {
            mPixels = new int[bmpW * bmpH];
        }
        mBitmap.getPixels(mPixels, 0, bmpW, 0, 0, bmpW, bmpH);

        int viewSize = Math.min(getWidth(), getHeight());
        int left = (getWidth() - viewSize) / 2;
        int top = (getHeight() - viewSize) / 2;

        float cellSize = (float) viewSize / Math.max(bmpW, bmpH);
        float dotSize = cellSize * 0.78f;
        float offset = (cellSize - dotSize) / 2f;
        float radius = dotSize * 0.22f;

        for (int y = 0; y < bmpH; y++) {
            int rowBase = y * bmpW;
            float py = top + y * cellSize + offset;
            for (int x = 0; x < bmpW; x++) {
                int color = mPixels[rowBase + x];
                int r = Color.red(color);
                if (r == 0) continue;

                mDotPaint.setColor(color);
                float px = left + x * cellSize + offset;
                canvas.drawRoundRect(px, py, px + dotSize, py + dotSize,
                        radius, radius, mDotPaint);
            }
        }
    }
}