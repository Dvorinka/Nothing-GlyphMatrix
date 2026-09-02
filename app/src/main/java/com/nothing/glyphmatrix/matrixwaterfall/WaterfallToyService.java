package com.nothing.glyphmatrix.matrixwaterfall;

import android.app.Service;
import android.content.ComponentName;
import android.content.Intent;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.Message;
import android.os.Messenger;

import com.nothing.ketchum.Common;
import com.nothing.ketchum.Glyph;
import com.nothing.ketchum.GlyphMatrixFrame;
import com.nothing.ketchum.GlyphMatrixManager;
import com.nothing.ketchum.GlyphMatrixObject;
import com.nothing.ketchum.GlyphToy;

/**
 * Glyph Toy that displays a Matrix-style digital rain on the Glyph Matrix.
 *
 * White drops fall from the top with fading trails. A long press on the Glyph
 * button cycles through low, medium and high rain density. Compatible with
 * Phone (3) 25x25 and Phone (4a) Pro 13x13 matrices.
 */
public class WaterfallToyService extends Service {

    private static final int UPDATE_MS = 80;
    private static final int AOD_UPDATE_MS = 60_000;

    private GlyphMatrixManager mGM;
    private final Handler mHandler = new Handler(Looper.getMainLooper());
    private Runnable mUpdateRunnable;

    private final WaterfallRenderer mRenderer = new WaterfallRenderer();

    private boolean mServiceConnected = false;
    private boolean mInAod = false;
    private int mMatrixSize;

    private final Messenger mMessenger = new Messenger(new Handler(Looper.getMainLooper()) {
        @Override
        public void handleMessage(Message msg) {
            Bundle data = msg.getData();
            if (msg.what == GlyphToy.MSG_GLYPH_TOY && data != null) {
                String event = data.getString(GlyphToy.MSG_GLYPH_TOY_DATA);
                if (GlyphToy.EVENT_AOD.equals(event)) {
                    mInAod = true;
                    renderFrame();
                } else if (GlyphToy.EVENT_CHANGE.equals(event)) {
                    // Long press: cycle rain density.
                    int density = (mRenderer.getDensity() + 1) % 3;
                    mRenderer.setDensity(density);
                    if (mServiceConnected) {
                        mHandler.removeCallbacks(mUpdateRunnable);
                        mHandler.post(mUpdateRunnable);
                    }
                } else if (GlyphToy.EVENT_ACTION_DOWN.equals(event) ||
                           GlyphToy.EVENT_ACTION_UP.equals(event)) {
                    // Glyph Button touch events.
                }
            }
        }
    });

    @Override
    public IBinder onBind(Intent intent) {
        init();
        return mMessenger.getBinder();
    }

    @Override
    public boolean onUnbind(Intent intent) {
        stop();
        return false;
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        stop();
    }

    private void init() {
        mGM = GlyphMatrixManager.getInstance(getApplicationContext());
        mGM.init(new GlyphMatrixManager.Callback() {
            @Override
            public void onServiceConnected(ComponentName name) {
                mServiceConnected = true;

                String device;
                if (Common.is23112()) {
                    device = Glyph.DEVICE_23112;
                } else if (Common.is25111p()) {
                    device = Glyph.DEVICE_25111p;
                } else {
                    device = Glyph.DEVICE_23112;
                }

                mMatrixSize = Common.getDeviceMatrixLength();
                if (mMatrixSize <= 0) {
                    mMatrixSize = 25;
                }
                mGM.register(device);
                startUpdates();
            }

            @Override
            public void onServiceDisconnected(ComponentName name) {
                mServiceConnected = false;
            }
        });
    }

    private void startUpdates() {
        if (mUpdateRunnable != null) {
            mHandler.removeCallbacks(mUpdateRunnable);
        }
        mUpdateRunnable = new Runnable() {
            @Override
            public void run() {
                renderFrame();
                int delay = mInAod ? AOD_UPDATE_MS : UPDATE_MS;
                if (mServiceConnected) {
                    mHandler.postDelayed(this, delay);
                }
            }
        };
        mHandler.post(mUpdateRunnable);
    }

    private void stop() {
        mHandler.removeCallbacksAndMessages(null);
        mInAod = false;
        if (mGM != null) {
            mGM.turnOff();
            mGM.unInit();
        }
        mServiceConnected = false;
    }

    private void renderFrame() {
        if (!mServiceConnected || mGM == null) return;

        Bitmap bitmap = mRenderer.renderFrame(mMatrixSize);
        if (bitmap == null) return;

        GlyphMatrixObject obj = new GlyphMatrixObject.Builder()
                .setImageSource(bitmap)
                .setPosition(0, 0)
                .setScale(100)
                .setOrientation(0)
                .setBrightness(255)
                .build();

        GlyphMatrixFrame frame = new GlyphMatrixFrame.Builder()
                .addTop(obj)
                .build(getApplicationContext());

        try {
            mGM.setMatrixFrame(frame.render());
        } catch (Exception e) {
            // GlyphException or other Glyph SDK error; skip this frame.
        }
    }
}
