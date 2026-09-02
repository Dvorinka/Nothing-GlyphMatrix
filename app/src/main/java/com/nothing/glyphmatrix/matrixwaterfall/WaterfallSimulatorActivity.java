package com.nothing.glyphmatrix.matrixwaterfall;
import com.nothing.glyphmatrix.R;
import com.nothing.glyphmatrix.common.MatrixSimulationView;

import android.content.ComponentName;
import android.content.Intent;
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
 * emulator so you can test the dot-matrix rendering and Matrix Waterfall
 * animation without a real Nothing phone.
 */
public class WaterfallSimulatorActivity extends AppCompatActivity {

    private static final int UPDATE_MS = 80;

    private final Handler mHandler = new Handler(Looper.getMainLooper());
    private final WaterfallRenderer mRenderer = new WaterfallRenderer();
    private Runnable mUpdateRunnable;

    private MatrixSimulationView mMatrixPreview;
    private TextView mDensityValue;
    private Button mDensityButton;
    private Button mSizeButton;
    private Button mOpenManagerButton;

    private int mDensity = WaterfallRenderer.DENSITY_MEDIUM;
    private int mMatrixSize = 25;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_waterfall_simulator);

        mMatrixPreview = findViewById(R.id.matrix_preview);
        mDensityValue = findViewById(R.id.density_value);
        mDensityButton = findViewById(R.id.toggle_density);
        mSizeButton = findViewById(R.id.toggle_size);
        mOpenManagerButton = findViewById(R.id.open_manager);

        mOpenManagerButton.setOnClickListener(v -> openToysManager());

        mDensityButton.setOnClickListener(v -> cycleDensity());

        mSizeButton.setOnClickListener(v -> {
            mMatrixSize = mMatrixSize == 25 ? 13 : 25;
            updateSizeLabel();
            update();
        });

        mMatrixPreview.setOnLongClickListener(v -> {
            cycleDensity();
            return true;
        });

        updateDensityLabel();
        updateSizeLabel();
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
        Bitmap bitmap = mRenderer.renderFrame(mMatrixSize, mDensity);
        if (bitmap != null) {
            mMatrixPreview.setBitmap(bitmap);
        }
    }

    private void cycleDensity() {
        mDensity = (mDensity + 1) % 3;
        updateDensityLabel();
        update();
    }

    private void updateDensityLabel() {
        String name = WaterfallRenderer.densityName(mDensity);
        mDensityValue.setText(getString(R.string.waterfall_density_label, name));
        mDensityButton.setText(getString(R.string.waterfall_density_button, name));
    }

    private void updateSizeLabel() {
        mSizeButton.setText(mMatrixSize == 25 ? R.string.matrix_size_25 : R.string.matrix_size_13);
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
