package com.nothing.glyphmatrix.glyphbreathing;

import android.app.Service;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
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
 * Glyph Toy that displays a slow breathing ring on the Glyph Matrix.
 *
 * The toy runs an 8-second 4-4 breathing cycle by default and can be toggled
 * to a faster 2-2 cycle with a long press. It is compatible with the Phone (3)
 * 25x25 and Phone (4a) Pro 13x13 matrices, including Always-on Glyph support.
 */
public class BreathingToyService extends Service {

    private static final int UPDATE_MS = 50;
    private static final int AOD_UPDATE_MS = 60_000;
    private static final int MAX_BRIGHTNESS = 255;
    private static final int MIN_BRIGHTNESS = 20;
    private static final long SLOW_CYCLE_MS = 8_000;
    private static final long FAST_CYCLE_MS = 4_000;
    private static final String PREFS_NAME = "breathing";
    private static final String PREF_FAST_RHYTHM = "fast_rhythm";

    private GlyphMatrixManager mGM;
    private final Handler mHandler = new Handler(Looper.getMainLooper());
    private Runnable mUpdateRunnable;

    private final BreathingRenderer mRenderer = new BreathingRenderer();

    private boolean mServiceConnected = false;
    private boolean mInAod = false;
    private int mMatrixSize = 25;

    private long mCycleStartMs;
    private SharedPreferences mPrefs;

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
                    renderFrame();
                    startUpdates();
                } else if (GlyphToy.EVENT_CHANGE.equals(event)) {
                    // Long press toggles the breathing rhythm.
                    toggleRhythm();
                } else if (GlyphToy.EVENT_ACTION_DOWN.equals(event) ||
                           GlyphToy.EVENT_ACTION_UP.equals(event)) {
                    // Glyph Button touch events.
                }
            }
        }
    });

    @Override
    public void onCreate() {
        super.onCreate();
        mPrefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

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
                } else {
                    // Default to Phone (3) / 25x25 when no known Nothing device is detected.
                    device = Glyph.DEVICE_23112;
                }

                mMatrixSize = Common.getDeviceMatrixLength();
                if (mMatrixSize <= 0) {
                    mMatrixSize = 25;
                }
                mGM.register(device);
                mCycleStartMs = System.currentTimeMillis();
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

    private void toggleRhythm() {
        boolean fast = mPrefs.getBoolean(PREF_FAST_RHYTHM, false);
        mPrefs.edit().putBoolean(PREF_FAST_RHYTHM, !fast).apply();
        mCycleStartMs = System.currentTimeMillis();
        renderFrame();
    }

    private void renderFrame() {
        if (!mServiceConnected || mGM == null) return;

        boolean fastRhythm = mPrefs.getBoolean(PREF_FAST_RHYTHM, false);
        long cycleMs = fastRhythm ? FAST_CYCLE_MS : SLOW_CYCLE_MS;
        long halfCycleMs = cycleMs / 2;

        long elapsed = System.currentTimeMillis() - mCycleStartMs;
        long cycleTime = elapsed % cycleMs;
        boolean inhaling = cycleTime < halfCycleMs;

        long phaseTime = inhaling ? cycleTime : (cycleTime - halfCycleMs);
        float progress = halfCycleMs > 0 ? phaseTime / (float) halfCycleMs : 0.0f;

        float expansion;
        int brightness;
        if (inhaling) {
            expansion = progress;
            brightness = MIN_BRIGHTNESS + (int) ((MAX_BRIGHTNESS - MIN_BRIGHTNESS) * progress);
        } else {
            expansion = 1.0f - progress;
            brightness = MAX_BRIGHTNESS - (int) ((MAX_BRIGHTNESS - MIN_BRIGHTNESS) * progress);
        }

        Bitmap bitmap = mRenderer.render(expansion, mMatrixSize, brightness);
        if (bitmap == null) return;

        GlyphMatrixObject obj = new GlyphMatrixObject.Builder()
                .setImageSource(bitmap)
                .setPosition(0, 0)
                .setScale(100)
                .setOrientation(0)
                .setBrightness(brightness)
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
