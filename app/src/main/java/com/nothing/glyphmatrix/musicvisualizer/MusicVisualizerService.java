package com.nothing.glyphmatrix.musicvisualizer;

import android.app.Service;
import android.content.ComponentName;
import android.content.Context;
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
import com.nothing.ketchum.GlyphException;
import com.nothing.ketchum.GlyphToy;

/**
 * Glyph Toy that reacts to music and renders different visualizer styles
 * on the Glyph Matrix: SPECTRUM, WAVE, and RAIN.
 */
public class MusicVisualizerService extends Service {

    private static final int UPDATE_MS = 50; // ~20 fps for smooth visuals
    private static final int AOD_UPDATE_MS = 60_000;

    private GlyphMatrixManager mGM;
    private final Handler mHandler = new Handler(Looper.getMainLooper());
    private Runnable mUpdateRunnable;

    private final Object mLock = new Object();
    private final MusicVisualsEngine mEngine = new MusicVisualsEngine();
    private AudioCapture mAudioCapture;

    private boolean mServiceConnected = false;
    private boolean mInAod = false;
    private int mMatrixSize = 25;

    private final Messenger mMessenger = new Messenger(new Handler(Looper.getMainLooper()) {
        @Override
        public void handleMessage(Message msg) {
            if (msg.what == GlyphToy.MSG_GLYPH_TOY && msg.getData() != null) {
                String event = msg.getData().getString(GlyphToy.MSG_GLYPH_TOY_DATA);
                if (GlyphToy.EVENT_AOD.equals(event)) {
                    mInAod = true;
                    renderFrame();
                } else if (GlyphToy.EVENT_CHANGE.equals(event)) {
                    // Long press: cycle style.
                    synchronized (mLock) {
                        MusicVisualsEngine.Style[] styles = MusicVisualsEngine.Style.values();
                        int next = (mEngine.getStyle().ordinal() + 1) % styles.length;
                        mEngine.setStyle(styles[next]);
                    }
                } else if (GlyphToy.EVENT_ACTION_DOWN.equals(event) ||
                           GlyphToy.EVENT_ACTION_UP.equals(event)) {
                    // Glyph Button touch events.
                }
            }
        }
    });

    public MusicVisualizerService() {
        // Cannot call getApplicationContext() before onCreate, so AudioCapture is created later.
        mAudioCapture = null;
    }

    @Override
    public void onCreate() {
        super.onCreate();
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
        // AudioCapture needs a context; use the service base context.
        mAudioCapture = new AudioCapture(this);
        mAudioCapture.start(AudioCapture.Source.PLAYBACK);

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
        mHandler.removeCallbacksAndMessages(null);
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
        if (mAudioCapture != null) {
            mAudioCapture.stop();
        }
        if (mGM != null) {
            mGM.turnOff();
            mGM.unInit();
        }
        mServiceConnected = false;
    }

    private void renderFrame() {
        if (!mServiceConnected || mGM == null) return;

        synchronized (mLock) {
            long now = System.currentTimeMillis();
            float[] bands = mAudioCapture.getBands();
            mEngine.update(bands, now);

            Bitmap bitmap = mEngine.render(mMatrixSize, 255);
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
            } catch (GlyphException e) {
                // Ignore transient Glyph framework errors.
            }
        }
    }
}
