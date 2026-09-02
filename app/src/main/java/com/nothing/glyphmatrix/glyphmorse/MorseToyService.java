package com.nothing.glyphmatrix.glyphmorse;

import android.app.Service;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.Message;
import android.os.Messenger;

import com.nothing.ketchum.Common;
import com.nothing.ketchum.Glyph;
import com.nothing.ketchum.GlyphException;
import com.nothing.ketchum.GlyphMatrixFrame;
import com.nothing.ketchum.GlyphMatrixManager;
import com.nothing.ketchum.GlyphMatrixObject;
import com.nothing.ketchum.GlyphToy;

import java.util.List;

/**
 * Glyph Toy that flashes a short text message in Morse code on the Glyph Matrix.
 * Compatible with Phone (3) 25x25 and Phone (4a) Pro 13x13 matrices.
 */
public class MorseToyService extends Service {

    private static final String PREFS_NAME = "glyph_morse_prefs";
    private static final String KEY_MESSAGE = "message";
    private static final String KEY_SPEED_FAST = "speed_fast";

    private static final int FAST_MS = 150;
    private static final int SLOW_MS = 300;
    private static final int AOD_UPDATE_MS = 60_000;

    private GlyphMatrixManager mGM;
    private final Handler mHandler = new Handler(Looper.getMainLooper());
    private Runnable mUpdateRunnable;

    private final MorseRenderer mRenderer = new MorseRenderer();
    private List<MorseStep> mSequence;
    private int mIndex;

    private boolean mServiceConnected = false;
    private boolean mInAod = false;
    private boolean mSpeedFast = true;
    private int mMatrixSize;

    private final Messenger mMessenger = new Messenger(new Handler(Looper.getMainLooper()) {
        @Override
        public void handleMessage(Message msg) {
            if (msg.what == GlyphToy.MSG_GLYPH_TOY && msg.getData() != null) {
                String event = msg.getData().getString(GlyphToy.MSG_GLYPH_TOY_DATA);
                if (GlyphToy.EVENT_AOD.equals(event)) {
                    mInAod = true;
                    if (mUpdateRunnable != null) {
                        mHandler.removeCallbacks(mUpdateRunnable);
                    }
                    if (mServiceConnected && mUpdateRunnable != null) {
                        mHandler.post(mUpdateRunnable);
                    }
                } else if (GlyphToy.EVENT_CHANGE.equals(event)) {
                    toggleSpeed();
                } else if (GlyphToy.EVENT_ACTION_DOWN.equals(event) ||
                           GlyphToy.EVENT_ACTION_UP.equals(event)) {
                    // Glyph Button touch events are not used.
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

    private void init() {
        mGM = GlyphMatrixManager.getInstance(getApplicationContext());
        mGM.init(new GlyphMatrixManager.Callback() {
            @Override
            public void onServiceConnected(ComponentName name) {
                mServiceConnected = true;

                String device;
                if (Common.is25111p()) {
                    device = Glyph.DEVICE_25111p;
                } else if (Common.is25111()) {
                    device = Glyph.DEVICE_25111;
                } else if (Common.is24111()) {
                    device = Glyph.DEVICE_24111;
                } else if (Common.is23112()) {
                    device = Glyph.DEVICE_23112;
                } else {
                    device = Glyph.DEVICE_23112;
                }

                mMatrixSize = Common.getDeviceMatrixLength();
                if (mMatrixSize <= 0) {
                    mMatrixSize = 25;
                }
                mGM.register(device);

                readPreferences();
                startUpdates();
            }

            @Override
            public void onServiceDisconnected(ComponentName name) {
                mServiceConnected = false;
            }
        });
    }

    private void readPreferences() {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        String message = prefs.getString(KEY_MESSAGE, "HELLO");
        mSpeedFast = prefs.getBoolean(KEY_SPEED_FAST, true);
        mSequence = MorseMapper.buildSequence(message);
        mIndex = 0;
    }

    private void startUpdates() {
        if (mUpdateRunnable != null) {
            mHandler.removeCallbacks(mUpdateRunnable);
        }
        mUpdateRunnable = new Runnable() {
            @Override
            public void run() {
                renderFrame();
                int delay = mInAod ? AOD_UPDATE_MS : (mSpeedFast ? FAST_MS : SLOW_MS);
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

    private void toggleSpeed() {
        mSpeedFast = !mSpeedFast;
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        prefs.edit().putBoolean(KEY_SPEED_FAST, mSpeedFast).apply();

        if (mUpdateRunnable != null) {
            mHandler.removeCallbacks(mUpdateRunnable);
        }
        if (mServiceConnected && mUpdateRunnable != null) {
            int delay = mInAod ? AOD_UPDATE_MS : (mSpeedFast ? FAST_MS : SLOW_MS);
            mHandler.postDelayed(mUpdateRunnable, delay);
        }
    }

    private void renderFrame() {
        if (!mServiceConnected || mGM == null) return;

        if (mSequence == null || mSequence.isEmpty()) {
            mSequence = MorseMapper.buildSequence("HELLO");
            mIndex = 0;
        }

        MorseStep step = mSequence.get(mIndex);
        Bitmap bitmap = mRenderer.renderStep(step, mMatrixSize, 255);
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
        } catch (GlyphException ignored) {
            // If the Glyph service is not ready, skip this frame and try again
            // on the next tick.
        }

        mIndex = (mIndex + 1) % mSequence.size();
    }
}
