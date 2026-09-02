package com.nothing.glyphmatrix.wattage;
import com.nothing.glyphmatrix.R;
import com.nothing.glyphmatrix.common.MatrixSimulationView;

import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Bitmap;
import android.os.BatteryManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.widget.Button;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.util.Locale;

/**
 * Launch screen with a built-in matrix simulator. Runs on any Android phone or
 * emulator so you can test the dot-matrix rendering and wattage animation
 * without a real Nothing phone.
 */
public class WattageSimulatorActivity extends AppCompatActivity {

    private static final int UPDATE_MS = 200;

    private final Handler mHandler = new Handler(Looper.getMainLooper());
    private final WattageRenderer mRenderer = new WattageRenderer();
    private Runnable mUpdateRunnable;
    private BroadcastReceiver mBatteryReceiver;

    private MatrixSimulationView mMatrixPreview;
    private TextView mWattageValue;
    private SeekBar mWattageSeekBar;
    private Button mSizeButton;
    private Button mToggleButton;
    private Button mOpenManagerButton;

    private boolean mUseRealBattery = false;
    private int mSimulatedWatts = 30;
    private double mRealWatts = 0.0;
    private int mMatrixSize = 25;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_wattage_simulator);

        mMatrixPreview = findViewById(R.id.matrix_preview);
        mWattageValue = findViewById(R.id.wattage_value);
        mWattageSeekBar = findViewById(R.id.wattage_seekbar);
        mSizeButton = findViewById(R.id.toggle_size);
        mToggleButton = findViewById(R.id.toggle_real_battery);
        mOpenManagerButton = findViewById(R.id.open_manager);

        mOpenManagerButton.setOnClickListener(v -> openToysManager());

        mSizeButton.setOnClickListener(v -> {
            mMatrixSize = mMatrixSize == 25 ? 13 : 25;
            updateSizeLabel();
            update();
        });

        mWattageSeekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                mSimulatedWatts = progress;
                mUseRealBattery = false;
                updateToggleLabel();
                update();
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) { }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) { }
        });

        mToggleButton.setOnClickListener(v -> {
            mUseRealBattery = !mUseRealBattery;
            updateToggleLabel();
            update();
        });

        mBatteryReceiver = new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                mRealWatts = computeWattage(intent);
            }
        };
        registerReceiver(mBatteryReceiver, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));

        updateToggleLabel();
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

    @Override
    protected void onDestroy() {
        super.onDestroy();
        try {
            unregisterReceiver(mBatteryReceiver);
        } catch (Exception ignored) {
        }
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
        double watts = mUseRealBattery ? mRealWatts : mSimulatedWatts;

        mRenderer.advance();
        Bitmap bitmap = mRenderer.renderWattage(watts, mMatrixSize);
        mMatrixPreview.setBitmap(bitmap);

        mWattageValue.setText(String.format(Locale.US, "%.0f W", watts));
    }

    private void updateToggleLabel() {
        mToggleButton.setText(mUseRealBattery ? R.string.wattage_use_real_battery : R.string.wattage_use_simulation);
    }

    private void updateSizeLabel() {
        mSizeButton.setText(mMatrixSize == 25 ? R.string.matrix_size_25 : R.string.matrix_size_13);
    }

    private double computeWattage(Intent intent) {
        if (intent == null) return 0.0;

        int voltageMv = intent.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0);
        int plugged = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0);

        BatteryManager bm = (BatteryManager) getSystemService(Context.BATTERY_SERVICE);
        long currentUa = 0;
        if (bm != null) {
            currentUa = bm.getLongProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW);
        }

        if (plugged == 0) {
            return 0.0;
        }

        if (voltageMv > 0 && currentUa != 0 && currentUa != Long.MIN_VALUE) {
            return Math.abs(voltageMv * currentUa) / 1_000_000_000.0;
        }
        return 0.0;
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
