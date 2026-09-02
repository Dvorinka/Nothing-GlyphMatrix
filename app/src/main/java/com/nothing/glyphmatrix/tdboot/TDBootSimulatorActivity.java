package com.nothing.glyphmatrix.tdboot;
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
 * Launch screen and simulator for the TD Boot toy.
 */
public class TDBootSimulatorActivity extends AppCompatActivity {

    private static final int UPDATE_MS = 250;

    private final Handler mHandler = new Handler(Looper.getMainLooper());
    private final TDBootRenderer mRenderer = new TDBootRenderer();
    private Runnable mUpdateRunnable;

    private MatrixSimulationView mMatrixPreview;
    private TextView mSceneValue;
    private Button mBtnRestart;
    private Button mBtnSize;
    private Button mBtnOpenManager;

    private int mMatrixSize = 25;
    private boolean mPaused = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_tdboot_simulator);

        mMatrixPreview = findViewById(R.id.matrix_preview);
        mSceneValue = findViewById(R.id.scene_value);
        mBtnRestart = findViewById(R.id.btn_restart);
        mBtnSize = findViewById(R.id.toggle_size);
        mBtnOpenManager = findViewById(R.id.open_manager);

        mBtnRestart.setOnClickListener(v -> {
            mRenderer.restart();
            update();
        });

        mBtnSize.setOnClickListener(v -> {
            mMatrixSize = mMatrixSize == 25 ? 13 : 25;
            updateSizeLabel();
            update();
        });

        mBtnOpenManager.setOnClickListener(v -> openToysManager());

        updateSizeLabel();
        update();
    }

    @Override
    protected void onResume() {
        super.onResume();
        mPaused = false;
        startLoop();
    }

    @Override
    protected void onPause() {
        super.onPause();
        mPaused = true;
        mHandler.removeCallbacksAndMessages(null);
    }

    private void startLoop() {
        mHandler.removeCallbacksAndMessages(null);
        if (mUpdateRunnable == null) {
            mUpdateRunnable = new Runnable() {
                @Override
                public void run() {
                    if (!mPaused) {
                        mRenderer.advance();
                        update();
                    }
                    mHandler.postDelayed(this, UPDATE_MS);
                }
            };
        }
        mHandler.post(mUpdateRunnable);
    }

    private void update() {
        Bitmap bitmap = mRenderer.render(mMatrixSize, 255);
        mMatrixPreview.setBitmap(bitmap);
        mSceneValue.setText(getSceneLabel());
    }

    private int getSceneLabel() {
        switch (mRenderer.getScene()) {
            case CURSOR:
                return R.string.tdboot_scene_cursor;
            case TYPE_T:
                return R.string.tdboot_scene_type_t;
            case TYPE_D:
                return R.string.tdboot_scene_type_d;
            case BRACKETS:
                return R.string.tdboot_scene_brackets;
            case PROGRESS:
                return R.string.tdboot_scene_progress;
            case PULSE:
                return R.string.tdboot_scene_pulse;
            case FADEOUT:
                return R.string.tdboot_scene_fade;
            default:
                return R.string.tdboot_scene_cursor;
        }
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
