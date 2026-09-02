package com.nothing.glyphmatrix.glyphmorse;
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
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.util.List;

/**
 * Launch screen with a built-in matrix simulator. Runs on any Android phone or
 * emulator so you can test the Morse rendering without a real Nothing phone.
 */
public class MorseSimulatorActivity extends AppCompatActivity {

    private static final String PREFS_NAME = "glyph_morse_prefs";
    private static final String KEY_MESSAGE = "message";
    private static final String KEY_SPEED_FAST = "speed_fast";
    private static final String KEY_MATRIX_SIZE = "matrix_size";
    private static final String KEY_PLAYING = "playing";

    private static final int FAST_MS = 150;
    private static final int SLOW_MS = 300;

    private final Handler mHandler = new Handler(Looper.getMainLooper());
    private final MorseRenderer mRenderer = new MorseRenderer();
    private Runnable mUpdateRunnable;

    private MatrixSimulationView mMatrixPreview;
    private EditText mMessageInput;
    private TextView mStatusLabel;
    private Button mSpeedButton;
    private Button mPlayPauseButton;
    private Button mSizeButton;
    private Button mOpenManagerButton;

    private SharedPreferences mPrefs;
    private List<MorseStep> mSequence;
    private int mIndex;
    private boolean mSpeedFast = true;
    private boolean mPlaying = true;
    private int mMatrixSize = 25;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_morse_simulator);

        mPrefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);

        mMatrixPreview = findViewById(R.id.matrix_preview);
        mMessageInput = findViewById(R.id.et_message);
        mStatusLabel = findViewById(R.id.morse_status);
        mSpeedButton = findViewById(R.id.toggle_speed);
        mPlayPauseButton = findViewById(R.id.toggle_play);
        mSizeButton = findViewById(R.id.toggle_size);
        mOpenManagerButton = findViewById(R.id.open_manager);

        String message = mPrefs.getString(KEY_MESSAGE, "HELLO");
        mSpeedFast = mPrefs.getBoolean(KEY_SPEED_FAST, true);
        mMatrixSize = mPrefs.getInt(KEY_MATRIX_SIZE, 25);
        mPlaying = mPrefs.getBoolean(KEY_PLAYING, true);

        mMessageInput.setText(message);
        mMessageInput.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) { }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) { }

            @Override
            public void afterTextChanged(Editable s) {
                String text = s.toString().trim();
                mPrefs.edit().putString(KEY_MESSAGE, text).apply();
                rebuildSequence();
            }
        });

        mSpeedButton.setOnClickListener(v -> toggleSpeed());
        mSpeedButton.setOnLongClickListener(v -> {
            toggleSpeed();
            return true;
        });

        mPlayPauseButton.setOnClickListener(v -> togglePlay());

        mSizeButton.setOnClickListener(v -> {
            mMatrixSize = (mMatrixSize == 25) ? 13 : 25;
            mPrefs.edit().putInt(KEY_MATRIX_SIZE, mMatrixSize).apply();
            updateSizeLabel();
            update();
        });

        mOpenManagerButton.setOnClickListener(v -> openToysManager());

        updateSpeedLabel();
        updateSizeLabel();
        updatePlayLabel();
        rebuildSequence();
    }

    @Override
    protected void onResume() {
        super.onResume();
        startLoop();
    }

    @Override
    protected void onPause() {
        super.onPause();
        stopLoop();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        stopLoop();
    }

    private void startLoop() {
        stopLoop();
        if (!mPlaying) {
            return;
        }
        if (mUpdateRunnable == null) {
            mUpdateRunnable = new Runnable() {
                @Override
                public void run() {
                    update();
                    int delay = mSpeedFast ? FAST_MS : SLOW_MS;
                    mHandler.postDelayed(this, delay);
                }
            };
        }
        mHandler.post(mUpdateRunnable);
    }

    private void stopLoop() {
        mHandler.removeCallbacksAndMessages(null);
    }

    private void update() {
        if (mSequence == null || mSequence.isEmpty()) {
            mSequence = MorseMapper.buildSequence(mMessageInput.getText().toString().trim());
            mIndex = 0;
        }

        MorseStep step = mSequence.get(mIndex);
        Bitmap bitmap = mRenderer.renderStep(step, mMatrixSize, 255);
        mMatrixPreview.setBitmap(bitmap);

        String label;
        switch (step.symbol) {
            case DOT:
                label = getString(R.string.morse_symbol_dot);
                break;
            case DASH:
                label = getString(R.string.morse_symbol_dash);
                break;
            case BLANK:
            default:
                label = getString(R.string.morse_symbol_blank);
                break;
        }
        mStatusLabel.setText(label);

        mIndex = (mIndex + 1) % mSequence.size();
    }

    private void rebuildSequence() {
        mSequence = MorseMapper.buildSequence(mMessageInput.getText().toString().trim());
        mIndex = 0;
        update();
    }

    private void toggleSpeed() {
        mSpeedFast = !mSpeedFast;
        mPrefs.edit().putBoolean(KEY_SPEED_FAST, mSpeedFast).apply();
        updateSpeedLabel();
        if (mPlaying) {
            stopLoop();
            startLoop();
        }
    }

    private void togglePlay() {
        mPlaying = !mPlaying;
        mPrefs.edit().putBoolean(KEY_PLAYING, mPlaying).apply();
        updatePlayLabel();
        if (mPlaying) {
            startLoop();
        } else {
            stopLoop();
        }
    }

    private void updateSpeedLabel() {
        mSpeedButton.setText(mSpeedFast ? R.string.morse_speed_fast : R.string.morse_speed_slow);
    }

    private void updateSizeLabel() {
        mSizeButton.setText(mMatrixSize == 25 ? R.string.matrix_size_25 : R.string.matrix_size_13);
    }

    private void updatePlayLabel() {
        mPlayPauseButton.setText(mPlaying ? R.string.morse_play : R.string.morse_pause);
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
