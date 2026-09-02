package com.nothing.glyphmatrix.callstatus;
import com.nothing.glyphmatrix.R;
import com.nothing.glyphmatrix.common.MatrixSimulationView;

import android.Manifest;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.telephony.TelephonyCallback;
import android.telephony.TelephonyManager;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

/**
 * Launch screen with a built-in simulator for the Call Status toy.
 * Runs on any Android phone or emulator, and can react to real call state
 * when READ_PHONE_STATE permission is granted.
 */
public class CallStatusSimulatorActivity extends AppCompatActivity {

    private static final int UPDATE_MS = 400;

    private static final int CALLING_CYCLES = 12;
    private static final int BUSY_CYCLES = 16;
    private static final int TRANSITION_STEPS = 4;

    enum DisplayState { IDLE, CALLING, BUSY }

    private final Handler mHandler = new Handler(Looper.getMainLooper());
    private final CallStatusRenderer mRenderer = new CallStatusRenderer();
    private Runnable mUpdateRunnable;

    private MatrixSimulationView mMatrixPreview;
    private TextView mStateValue;
    private Button mBtnIdle;
    private Button mBtnCalling;
    private Button mBtnBusy;
    private Button mBtnSize;
    private Button mBtnRealCallState;
    private Button mBtnGrantPermission;
    private Button mBtnOpenManager;

    private DisplayState mTargetState = DisplayState.CALLING;
    private DisplayState mCurrentState = DisplayState.IDLE;
    private int mStateCycle = 0;
    private int mTransitionStep = 0;
    private int mCallingFrame = 0;
    private int mMatrixSize = 25;
    private boolean mUseRealCallState = false;

    private TelephonyManager mTelephonyManager;
    private CallStateCallback mTelephonyCallback;

    private final ActivityResultLauncher<String> mPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                if (!granted) {
                    Toast.makeText(this, R.string.callstatus_permission_denied, Toast.LENGTH_LONG).show();
                }
                mUseRealCallState = false;
                updateToggleLabel();
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_callstatus_simulator);

        mMatrixPreview = findViewById(R.id.matrix_preview);
        mStateValue = findViewById(R.id.state_value);
        mBtnIdle = findViewById(R.id.btn_idle);
        mBtnCalling = findViewById(R.id.btn_calling);
        mBtnBusy = findViewById(R.id.btn_busy);
        mBtnSize = findViewById(R.id.toggle_size);
        mBtnRealCallState = findViewById(R.id.toggle_real_call_state);
        mBtnGrantPermission = findViewById(R.id.grant_permission);
        mBtnOpenManager = findViewById(R.id.open_manager);

        mBtnIdle.setOnClickListener(v -> setTargetState(DisplayState.IDLE));
        mBtnCalling.setOnClickListener(v -> setTargetState(DisplayState.CALLING));
        mBtnBusy.setOnClickListener(v -> setTargetState(DisplayState.BUSY));

        mBtnSize.setOnClickListener(v -> {
            mMatrixSize = mMatrixSize == 25 ? 13 : 25;
            updateSizeLabel();
            update();
        });

        mBtnRealCallState.setOnClickListener(v -> {
            if (hasPhoneStatePermission()) {
                mUseRealCallState = !mUseRealCallState;
                if (mUseRealCallState) {
                    startCallStateListener();
                } else {
                    stopCallStateListener();
                }
            } else {
                mPermissionLauncher.launch(Manifest.permission.READ_PHONE_STATE);
                mUseRealCallState = false;
            }
            updateToggleLabel();
        });

        mBtnGrantPermission.setOnClickListener(v -> {
            if (shouldShowRequestPermissionRationale(Manifest.permission.READ_PHONE_STATE)) {
                mPermissionLauncher.launch(Manifest.permission.READ_PHONE_STATE);
            } else {
                Intent intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
                intent.setData(android.net.Uri.parse("package:" + getPackageName()));
                startActivity(intent);
            }
        });

        mBtnOpenManager.setOnClickListener(v -> openToysManager());

        updateSizeLabel();
        updateToggleLabel();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (mUseRealCallState) {
            startCallStateListener();
        }
        startLoop();
    }

    @Override
    protected void onPause() {
        super.onPause();
        mHandler.removeCallbacksAndMessages(null);
        stopCallStateListener();
    }

    private void setTargetState(DisplayState state) {
        mTargetState = state;
        if (mUseRealCallState) {
            mUseRealCallState = false;
            stopCallStateListener();
        }
        updateToggleLabel();
        update();
    }

    private void startLoop() {
        mHandler.removeCallbacksAndMessages(null);
        if (mUpdateRunnable == null) {
            mUpdateRunnable = new Runnable() {
                @Override
                public void run() {
                    update();
                    mHandler.postDelayed(this, UPDATE_MS);
                }
            };
        }
        mHandler.post(mUpdateRunnable);
    }

    private void update() {
        updateStateMachine();

        Bitmap bitmap;

        switch (mCurrentState) {
            case CALLING:
                bitmap = mRenderer.renderCalling(mCallingFrame, mMatrixSize, 255);
                mStateValue.setText(R.string.callstatus_state_calling);
                break;
            case BUSY:
                int letters;
                if (mTransitionStep < TRANSITION_STEPS) {
                    letters = mTransitionStep + 1;
                } else {
                    letters = 4;
                }
                bitmap = mRenderer.renderBusy(letters, mMatrixSize, 255);
                mStateValue.setText(R.string.callstatus_state_busy);
                break;
            case IDLE:
            default:
                bitmap = mRenderer.renderCalling(0, mMatrixSize, 255);
                mStateValue.setText(R.string.callstatus_state_idle);
                break;
        }

        mMatrixPreview.setBitmap(bitmap);
    }

    private void updateStateMachine() {
        if (mCurrentState != mTargetState) {
            mCurrentState = mTargetState;
            mStateCycle = 0;
            mTransitionStep = 0;
            mCallingFrame = 0;
        }

        if (mCurrentState == DisplayState.CALLING) {
            mStateCycle++;
            mCallingFrame = (mCallingFrame % 3) + 1;
            if (!mUseRealCallState && mStateCycle >= CALLING_CYCLES) {
                mTargetState = DisplayState.BUSY;
            }
        } else if (mCurrentState == DisplayState.BUSY) {
            if (mTransitionStep < TRANSITION_STEPS) {
                mTransitionStep++;
            } else {
                mStateCycle++;
            }
            if (!mUseRealCallState && mStateCycle >= BUSY_CYCLES) {
                mTargetState = DisplayState.CALLING;
            }
        } else {
            mStateCycle++;
        }
    }

    private boolean hasPhoneStatePermission() {
        return ContextCompat.checkSelfPermission(this, Manifest.permission.READ_PHONE_STATE)
                == PackageManager.PERMISSION_GRANTED;
    }

    private void updateToggleLabel() {
        mBtnRealCallState.setText(mUseRealCallState ? R.string.callstatus_use_real_call_state : R.string.wattage_use_simulation);
    }

    private void updateSizeLabel() {
        mBtnSize.setText(mMatrixSize == 25 ? R.string.matrix_size_25 : R.string.matrix_size_13);
    }

    private void openToysManager() {
        Intent intent = new Intent();
        intent.setComponent(new ComponentName(
                "com.nothing.thirdparty",
                "com.nothing.thirdparty.matrix.toys.manager.ToysManagerActivity"
        ));
        try {
            startActivity(intent);
        } catch (Exception e) {
            Toast.makeText(this, R.string.toys_manager_unavailable, Toast.LENGTH_LONG).show();
        }
    }

    private void startCallStateListener() {
        if (!hasPhoneStatePermission()) return;

        mTelephonyManager = (TelephonyManager) getSystemService(Context.TELEPHONY_SERVICE);
        if (mTelephonyManager == null) return;

        CallStateCallback callback = new CallStateCallback();
        try {
            mTelephonyManager.registerTelephonyCallback(getMainExecutor(), callback);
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
        mTelephonyCallback = null;
    }

    private class CallStateCallback extends TelephonyCallback implements TelephonyCallback.CallStateListener {
        @Override
        public void onCallStateChanged(int state) {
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
