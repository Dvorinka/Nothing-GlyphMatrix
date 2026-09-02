package com.nothing.glyphmatrix.glypheyes;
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
 * Launch screen and simulator for the GlyphEyes toy.
 */
public class EyesSimulatorActivity extends AppCompatActivity {

    private static final int UPDATE_MS = 350;

    private final Handler mHandler = new Handler(Looper.getMainLooper());
    private final EyesRenderer mRenderer = new EyesRenderer();
    private Runnable mUpdateRunnable;

    private MatrixSimulationView mMatrixPreview;
    private TextView mLookValue;
    private Button mBtnBlink;
    private Button mBtnSize;
    private Button mBtnOpenManager;

    private int mMatrixSize = 25;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_eyes_simulator);

        mMatrixPreview = findViewById(R.id.matrix_preview);
        mLookValue = findViewById(R.id.look_value);
        mBtnBlink = findViewById(R.id.btn_blink);
        mBtnSize = findViewById(R.id.toggle_size);
        mBtnOpenManager = findViewById(R.id.open_manager);

        mBtnBlink.setOnClickListener(v -> {
            mRenderer.forceBlink();
            update();
        });

        mBtnSize.setOnClickListener(v -> {
            mMatrixSize = mMatrixSize == 25 ? 13 : 25;
            updateSizeLabel();
            update();
        });

        mBtnOpenManager.setOnClickListener(v -> openToysManager());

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
                    mRenderer.advance();
                    update();
                    mHandler.postDelayed(this, UPDATE_MS);
                }
            };
        }
        mHandler.post(mUpdateRunnable);
    }

    private void update() {
        Bitmap bitmap = mRenderer.render(mMatrixSize, 255);
        mMatrixPreview.setBitmap(bitmap);

        mLookValue.setText(getLookLabel());
    }

    private int getLookLabel() {
        if (mRenderer.isBlinking()) {
            return R.string.eyes_blink;
        }
        switch (mRenderer.getLookDirection()) {
            case LEFT:
                return R.string.eyes_look_left;
            case RIGHT:
                return R.string.eyes_look_right;
            case CENTER:
            default:
                return R.string.eyes_look_center;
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
