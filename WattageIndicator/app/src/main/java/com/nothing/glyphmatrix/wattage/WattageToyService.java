package com.nothing.glyphmatrix.wattage;

import android.app.Service;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Bitmap;
import android.os.BatteryManager;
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
 * Glyph Toy that displays the current charging wattage on the Glyph Matrix,
 * with an animated lightning bolt. The number and "W" are solid. Compatible
 * with Phone (3) 25x25 and Phone (4a) Pro 13x13 matrices.
 */
public class WattageToyService extends Service {

    private static final int UPDATE_MS = 200;
    private static final int AOD_UPDATE_MS = 60_000;

    private GlyphMatrixManager mGM;
    private final Handler mHandler = new Handler(Looper.getMainLooper());
    private Runnable mUpdateRunnable;

    private final Object mLock = new Object();
    private final BatteryState mBatteryState = new BatteryState();
    private final WattageRenderer mRenderer = new WattageRenderer();
    private BroadcastReceiver mBatteryReceiver;

    private boolean mServiceConnected = false;
    private boolean mInAod = false;
    private int mMatrixSize;

    private final Messenger mMessenger = new Messenger(new Handler(Looper.getMainLooper()) {
        @Override
        public void handleMessage(Message msg) {
            if (msg.what == GlyphToy.MSG_GLYPH_TOY && msg.getData() != null) {
                String event = msg.getData().getString(GlyphToy.MSG_GLYPH_TOY_DATA);
                if (GlyphToy.EVENT_AOD.equals(event)) {
                    mInAod = true;
                    renderFrame();
                } else if (GlyphToy.EVENT_CHANGE.equals(event)) {
                    // Long press: could be used to toggle display mode.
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
        mBatteryReceiver = new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                updateBatteryState(intent);
            }
        };
        // ACTION_BATTERY_CHANGED is sticky, so this also gives the last value.
        registerReceiver(mBatteryReceiver, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        try {
            unregisterReceiver(mBatteryReceiver);
        } catch (Exception ignored) {
        }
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

    private void updateBatteryState(Intent intent) {
        if (intent == null) return;

        int voltageMv = intent.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0);
        int plugged = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0);

        BatteryManager bm = (BatteryManager) getSystemService(Context.BATTERY_SERVICE);
        long currentUa = 0;
        if (bm != null) {
            currentUa = bm.getLongProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW);
        }

        double watts = 0.0;
        if (voltageMv > 0 && currentUa != 0 && currentUa != Long.MIN_VALUE) {
            watts = Math.abs(voltageMv * currentUa) / 1_000_000_000.0;
        }

        // This is a charging wattage indicator: show 0 when not plugged in.
        if (plugged == 0) {
            watts = 0.0;
        }

        synchronized (mLock) {
            mBatteryState.voltageMv = voltageMv;
            mBatteryState.currentUa = currentUa;
            mBatteryState.watts = watts;
            mBatteryState.plugged = plugged != 0;
        }
    }

    private void renderFrame() {
        if (!mServiceConnected || mGM == null) return;

        double watts;
        synchronized (mLock) {
            watts = mBatteryState.watts;
        }

        mRenderer.advance();
        Bitmap bitmap = mRenderer.renderWattage(watts, mMatrixSize);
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

    private static class BatteryState {
        int voltageMv;
        long currentUa;
        double watts;
        boolean plugged;
    }
}
