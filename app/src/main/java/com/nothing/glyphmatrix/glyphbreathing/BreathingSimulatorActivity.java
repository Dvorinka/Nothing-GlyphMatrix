package com.nothing.glyphmatrix.glyphbreathing;
import com.nothing.glyphmatrix.R;
import com.nothing.glyphmatrix.common.MatrixSimulationView;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

/**
 * Launch screen with a built-in matrix simulator. Runs on any Android phone or
 * emulator so you can test the breathing ring and rhythm without a real Nothing
 * phone. Long-press the preview to toggle between 4-4 and 2-2 rhythms.
 */
public class BreathingSimulatorActivity extends AppCompatActivity {

    private static final int UPDATE_MS = 50;
    private static final int MIN_BRIGHTNESS = 20;
    private static final int MAX_BRIGHTNESS = 255;
    private static final long SLOW_CYCLE_MS = 8_000;
    private static final long FAST_CYCLE_MS = 4_000;
    private static final String PREFS_NAME = "breathing";
    private static final String PREF_FAST_RHYTHM = "fast_rhythm";

    private final Handler mHandler = new Handler(Looper.getMainLooper());
    private final BreathingRenderer mRenderer = new BreathingRenderer();
    private Runnable mUpdateRunnable;

    private MatrixSimulationView mMatrixPreview;
    private TextView mPhaseText;
    private TextView mRhythmText;
    private Button mSizeButton;
    private Button mOpenManagerButton;

    private int mMatrixSize = 25;
    private boolean mFastRhythm = false;
    private long mCycleStartMs;
    private SharedPreferences mPrefs;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_breathing_simulator);

        mMatrixPreview = findViewById(R.id.matrix_preview);
        mPhaseText = findViewById(R.id.cycle_phase);
        mRhythmText = findViewById(R.id.rhythm_text);
        mSizeButton = findViewById(R.id.toggle_size);
        mOpenManagerButton = findViewById(R.id.open_manager);

        mPrefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        mFastRhythm = mPrefs.getBoolean(PREF_FAST_RHYTHM, false);

        mOpenManagerButton.setOnClickListener(v -> openToysManager());

        mSizeButton.setOnClickListener(v -> {
            mMatrixSize = mMatrixSize == 25 ? 13 : 25;
            updateSizeLabel();
            update();
        });

        mMatrixPreview.setOnLongClickListener(v -> {
            toggleRhythm();
            return true;
        });

        mCycleStartMs = System.currentTimeMillis();
        updateSizeLabel();
        updateRhythmLabel();
    }

    @Override
    protected void onResume() {
        super.onResume();
        mFastRhythm = mPrefs.getBoolean(PREF_FAST_RHYTHM, false);
        updateRhythmLabel();
        startLoop();
    }

    @Override
    protected void onPause() {
        super.onPause();
        mHandler.removeCallbacksAndMessages(null);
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
        long cycleMs = mFastRhythm ? FAST_CYCLE_MS : SLOW_CYCLE_MS;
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
        mMatrixPreview.setBitmap(bitmap);

        mPhaseText.setText(inhaling ? R.string.breathing_phase_inhale : R.string.breathing_phase_exhale);
    }

    private void toggleRhythm() {
        mFastRhythm = !mFastRhythm;
        mPrefs.edit().putBoolean(PREF_FAST_RHYTHM, mFastRhythm).apply();
        mCycleStartMs = System.currentTimeMillis();
        updateRhythmLabel();
        update();
    }

    private void updateSizeLabel() {
        mSizeButton.setText(mMatrixSize == 25 ? R.string.matrix_size_25 : R.string.matrix_size_13);
    }

    private void updateRhythmLabel() {
        mRhythmText.setText(mFastRhythm ? R.string.breathing_rhythm_fast : R.string.breathing_rhythm_slow);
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
}
