package com.nothing.glyphmatrix.musicvisualizer;
import com.nothing.glyphmatrix.R;
import com.nothing.glyphmatrix.common.MatrixSimulationView;

import android.Manifest;
import android.content.ComponentName;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

/**
 * Launch screen and simulator for the Music Visualizer toy.
 */
public class MusicSimulatorActivity extends AppCompatActivity {

    private static final int UPDATE_MS = 50;

    private final Handler mHandler = new Handler(Looper.getMainLooper());
    private final MusicVisualsEngine mEngine = new MusicVisualsEngine();
    private AudioCapture mAudioCapture;
    private Runnable mUpdateRunnable;

    private MatrixSimulationView mMatrixPreview;
    private TextView mStyleValue;
    private TextView mSourceValue;
    private Button mBtnSpectrum;
    private Button mBtnWave;
    private Button mBtnRain;
    private Button mBtnSize;
    private Button mBtnSource;
    private Button mBtnGrantPermission;
    private Button mBtnOpenManager;

    private int mMatrixSize = 25;

    private final ActivityResultLauncher<String> mPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                if (granted) {
                    mAudioCapture.start(AudioCapture.Source.PLAYBACK);
                } else {
                    Toast.makeText(this, R.string.callstatus_permission_denied, Toast.LENGTH_LONG).show();
                    mAudioCapture.start(AudioCapture.Source.DEMO);
                }
                updateSourceLabel();
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_music_simulator);

        mAudioCapture = new AudioCapture(this);

        mMatrixPreview = findViewById(R.id.matrix_preview);
        mStyleValue = findViewById(R.id.style_value);
        mSourceValue = findViewById(R.id.source_value);
        mBtnSpectrum = findViewById(R.id.btn_spectrum);
        mBtnWave = findViewById(R.id.btn_wave);
        mBtnRain = findViewById(R.id.btn_rain);
        mBtnSize = findViewById(R.id.toggle_size);
        mBtnSource = findViewById(R.id.toggle_source);
        mBtnGrantPermission = findViewById(R.id.grant_permission);
        mBtnOpenManager = findViewById(R.id.open_manager);

        mBtnSpectrum.setOnClickListener(v -> setStyle(MusicVisualsEngine.Style.SPECTRUM));
        mBtnWave.setOnClickListener(v -> setStyle(MusicVisualsEngine.Style.WAVE));
        mBtnRain.setOnClickListener(v -> setStyle(MusicVisualsEngine.Style.RAIN));

        mBtnSize.setOnClickListener(v -> {
            mMatrixSize = mMatrixSize == 25 ? 13 : 25;
            updateSizeLabel();
            update();
        });

        mBtnSource.setOnClickListener(v -> toggleSource());

        mBtnGrantPermission.setOnClickListener(v -> {
            if (shouldShowRequestPermissionRationale(Manifest.permission.RECORD_AUDIO)) {
                mPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO);
            } else {
                Intent intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
                intent.setData(Uri.parse("package:" + getPackageName()));
                startActivity(intent);
            }
        });

        mBtnOpenManager.setOnClickListener(v -> openToysManager());

        mAudioCapture.start(AudioCapture.Source.DEMO);

        updateSizeLabel();
        updateSourceLabel();
        updateStyleLabel();
    }

    @Override
    protected void onResume() {
        super.onResume();
        startLoop();
    }

    @Override
    protected void onPause() {
        super.onPause();
        mHandler.removeCallbacksAndMessages(null);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (mAudioCapture != null) {
            mAudioCapture.stop();
        }
    }

    private void setStyle(MusicVisualsEngine.Style style) {
        mEngine.setStyle(style);
        updateStyleLabel();
        update();
    }

    private void toggleSource() {
        if (mAudioCapture.getSource() == AudioCapture.Source.PLAYBACK) {
            mAudioCapture.start(AudioCapture.Source.DEMO);
        } else {
            if (hasRecordPermission()) {
                mAudioCapture.start(AudioCapture.Source.PLAYBACK);
            } else {
                mPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO);
            }
        }
        updateSourceLabel();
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
        long now = System.currentTimeMillis();
        float[] bands = mAudioCapture.getBands();
        mEngine.update(bands, now);

        Bitmap bitmap = mEngine.render(mMatrixSize, 255);
        mMatrixPreview.setBitmap(bitmap);
    }

    private boolean hasRecordPermission() {
        return ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
                == PackageManager.PERMISSION_GRANTED;
    }

    private void updateStyleLabel() {
        switch (mEngine.getStyle()) {
            case SPECTRUM:
                mStyleValue.setText(R.string.music_style_spectrum);
                break;
            case WAVE:
                mStyleValue.setText(R.string.music_style_wave);
                break;
            case RAIN:
                mStyleValue.setText(R.string.music_style_rain);
                break;
        }
    }

    private void updateSourceLabel() {
        mSourceValue.setText(mAudioCapture.getSource() == AudioCapture.Source.PLAYBACK
                ? R.string.music_source_playback
                : R.string.music_source_demo);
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
}
