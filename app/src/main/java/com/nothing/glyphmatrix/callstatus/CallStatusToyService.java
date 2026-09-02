package com.nothing.glyphmatrix.callstatus;

import android.Manifest;
import android.app.Service;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.Message;
import android.os.Messenger;
import android.telephony.TelephonyCallback;
import android.telephony.TelephonyManager;

import androidx.core.content.ContextCompat;

import com.nothing.ketchum.Common;
import com.nothing.ketchum.Glyph;
import com.nothing.ketchum.GlyphMatrixFrame;
import com.nothing.ketchum.GlyphMatrixManager;
import com.nothing.ketchum.GlyphMatrixObject;
import com.nothing.ketchum.GlyphException;
import com.nothing.ketchum.GlyphToy;

/**
 * Glyph Toy that shows a "calling phone" animation and transitions to a BUSY sign.
 * It reacts to real call state (ringing / off-hook) when READ_PHONE_STATE is granted.
 */
public class CallStatusToyService extends Service {

    private static final int UPDATE_MS = 400;
    private static final int AOD_UPDATE_MS = 60_000;

    // How many update cycles we stay in calling / busy before switching in demo mode.
    private static final int CALLING_CYCLES = 12; // ~4.8 s
    private static final int BUSY_CYCLES = 16;    // ~6.4 s
    private static final int TRANSITION_STEPS = 4; // B, BU, BUS, BUSY

    enum DisplayState { IDLE, CALLING, BUSY }

    private GlyphMatrixManager mGM;
    private final Handler mHandler = new Handler(Looper.getMainLooper());
    private Runnable mUpdateRunnable;

    private final Object mLock = new Object();
    private final CallStatusRenderer mRenderer = new CallStatusRenderer();

    private boolean mServiceConnected = false;
    private boolean mInAod = false;
    private int mMatrixSize = 25;

    private DisplayState mTargetState = DisplayState.CALLING;
    private DisplayState mCurrentState = DisplayState.IDLE;
    private int mStateCycle = 0;
    private int mTransitionStep = 0;
    private int mCallingFrame = 0;

    private TelephonyManager mTelephonyManager;
    private CallStateCallback mTelephonyCallback;

    private final Messenger mMessenger = new Messenger(new Handler(Looper.getMainLooper()) {
        @Override
        public void handleMessage(Message msg) {
            if (msg.what == GlyphToy.MSG_GLYPH_TOY && msg.getData() != null) {
                String event = msg.getData().getString(GlyphToy.MSG_GLYPH_TOY_DATA);
                if (GlyphToy.EVENT_AOD.equals(event)) {
                    mInAod = true;
                    renderFrame();
                } else if (GlyphToy.EVENT_CHANGE.equals(event)) {
                    // Long press: toggle busy / calling.
                    synchronized (mLock) {
                        mTargetState = (mTargetState == DisplayState.BUSY)
                                ? DisplayState.CALLING
                                : DisplayState.BUSY;
                    }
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
        tryStartCallStateListener();
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        stopCallStateListener();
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
        if (mGM != null) {
            mGM.turnOff();
            mGM.unInit();
        }
        mServiceConnected = false;
    }

    private void tryStartCallStateListener() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_PHONE_STATE)
                != PackageManager.PERMISSION_GRANTED) {
            return;
        }

        mTelephonyManager = (TelephonyManager) getSystemService(Context.TELEPHONY_SERVICE);
        if (mTelephonyManager == null) return;

        CallStateCallback callback = new CallStateCallback();
        try {
            mTelephonyManager.registerTelephonyCallback(Runnable::run, callback);
            mTelephonyCallback = callback;
        } catch (SecurityException ignored) {
            mTelephonyCallback = null;
        }
    }

    private void stopCallStateListener() {
        if (mTelephonyManager != null && mTelephonyCallback != null) {
            try {
                mTelephonyManager.unregisterTelephonyCallback(mTelephonyCallback);
            } catch (Exception ignored) {
            }
        }
    }

    private void renderFrame() {
        if (!mServiceConnected || mGM == null) return;

        updateStateMachine();

        Bitmap bitmap;

        switch (mCurrentState) {
            case CALLING:
                bitmap = mRenderer.renderCalling(mCallingFrame, mMatrixSize, 255);
                break;
            case BUSY:
                int letters;
                if (mTransitionStep < TRANSITION_STEPS) {
                    letters = mTransitionStep + 1;
                } else {
                    letters = 4;
                }
                bitmap = mRenderer.renderBusy(letters, mMatrixSize, 255);
                break;
            case IDLE:
            default:
                bitmap = mRenderer.renderCalling(0, mMatrixSize, 255);
                break;
        }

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

    private void updateStateMachine() {
        synchronized (mLock) {
            if (mCurrentState != mTargetState) {
                // When changing state, start with the appropriate transition.
                mCurrentState = mTargetState;
                mStateCycle = 0;
                mTransitionStep = 0;
                mCallingFrame = 0;
            }

            if (mCurrentState == DisplayState.CALLING) {
                mStateCycle++;
                mCallingFrame = (mCallingFrame % 3) + 1;
                // If real call state is not available, auto-cycle between calling and busy.
                if (mTelephonyCallback == null && mStateCycle >= CALLING_CYCLES) {
                    mTargetState = DisplayState.BUSY;
                }
            } else if (mCurrentState == DisplayState.BUSY) {
                if (mTransitionStep < TRANSITION_STEPS) {
                    mTransitionStep++;
                } else {
                    mStateCycle++;
                }
                if (mTelephonyCallback == null && mStateCycle >= BUSY_CYCLES) {
                    mTargetState = DisplayState.CALLING;
                }
            } else {
                mStateCycle++;
            }
        }
    }

    private class CallStateCallback extends TelephonyCallback implements TelephonyCallback.CallStateListener {
        @Override
        public void onCallStateChanged(int state) {
            synchronized (mLock) {
                switch (state) {
                    case TelephonyManager.CALL_STATE_RINGING:
                        mTargetState = DisplayState.CALLING;
                        break;
                    case TelephonyManager.CALL_STATE_OFFHOOK:
                        mTargetState = DisplayState.BUSY;
                        break;
                    case TelephonyManager.CALL_STATE_IDLE:
                    default:
                        mTargetState = DisplayState.IDLE;
                        break;
                }
            }
        }
    }
}
