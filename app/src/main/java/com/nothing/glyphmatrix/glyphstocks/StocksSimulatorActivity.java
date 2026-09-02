package com.nothing.glyphmatrix.glyphstocks;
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

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Launch screen with a built-in matrix simulator for the Stocks toy.
 * Fetches live stock data for the top 10 tickers and cycles through them
 * on the matrix preview.
 */
public class StocksSimulatorActivity extends AppCompatActivity {

    private static final int UPDATE_MS = 200;
    private static final int FETCH_INTERVAL_MS = 5 * 60 * 1000; // 5 minutes

    private final Handler mHandler = new Handler(Looper.getMainLooper());
    private final StocksRenderer mRenderer = new StocksRenderer();
    private Runnable mUpdateRunnable;
    private Runnable mFetchRunnable;

    private MatrixSimulationView mMatrixPreview;
    private TextView mInfoText;
    private Button mSizeButton;
    private Button mFetchButton;
    private Button mOpenManagerButton;

    private List<StockData> mStocks;
    private int mMatrixSize = 25;
    private long mLastFetchMs = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_stocks_simulator);

        mMatrixPreview = findViewById(R.id.matrix_preview);
        mInfoText = findViewById(R.id.stock_info);
        mSizeButton = findViewById(R.id.toggle_size);
        mFetchButton = findViewById(R.id.fetch_now);
        mOpenManagerButton = findViewById(R.id.open_manager);

        mSizeButton.setOnClickListener(v -> {
            mMatrixSize = mMatrixSize == 25 ? 13 : 25;
            updateSizeLabel();
            update();
        });

        mFetchButton.setOnClickListener(v -> fetchStocks());
        mOpenManagerButton.setOnClickListener(v -> openToysManager());

        updateSizeLabel();
        // Load demo data immediately, then fetch live.
        mStocks = StockFetcher.demoData(StockFetcher.DEFAULT_TICKERS);
        mRenderer.setStocks(mStocks);
        fetchStocks();
    }

    @Override
    protected void onResume() {
        super.onResume();
        startLoop();
        startFetchLoop();
    }

    @Override
    protected void onPause() {
        super.onPause();
        mHandler.removeCallbacksAndMessages(null);
    }

    private void startLoop() {
        mHandler.removeCallbacks(mUpdateRunnable);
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

    private void startFetchLoop() {
        mHandler.removeCallbacks(mFetchRunnable);
        if (mFetchRunnable == null) {
            mFetchRunnable = new Runnable() {
                @Override
                public void run() {
                    fetchStocks();
                    mHandler.postDelayed(this, FETCH_INTERVAL_MS);
                }
            };
        }
        mHandler.postDelayed(mFetchRunnable, FETCH_INTERVAL_MS);
    }

    private void update() {
        mRenderer.advance();
        Bitmap bitmap = mRenderer.render(mMatrixSize, 255);
        mMatrixPreview.setBitmap(bitmap);
        updateInfoText();
    }

    private void fetchStocks() {
        mInfoText.setText(R.string.stocks_fetching);
        StockFetcher.fetchAsync(StockFetcher.DEFAULT_TICKERS, stocks -> {
            mStocks = stocks;
            mRenderer.setStocks(mStocks);
            mLastFetchMs = System.currentTimeMillis();
            updateInfoText();
            update();
        });
    }

    private void updateInfoText() {
        if (mStocks == null || mStocks.isEmpty()) {
            mInfoText.setText(R.string.stocks_error);
            return;
        }

        int idx = mRenderer.getCurrentIndex();
        if (idx < 0 || idx >= mStocks.size()) idx = 0;
        StockData stock = mStocks.get(idx);

        StringBuilder text = new StringBuilder();
        // Current stock highlight at top.
        text.append("â–¶ ").append(stock.symbol).append("  $").append(stock.formatPrice())
                .append("  ").append(stock.formatChange())
                .append("  [").append(mRenderer.isShowingTicker() ? "TICKER" : "PRICE").append("]")
                .append("\n\n");

        // Full list.
        for (int i = 0; i < mStocks.size(); i++) {
            StockData s = mStocks.get(i);
            if (i == idx) {
                text.append("â–¶ ");
            } else {
                text.append("  ");
            }
            text.append(s.symbol).append("  $").append(s.formatPrice())
                    .append("  ").append(s.formatChange());
            if (i < mStocks.size() - 1) text.append("\n");
        }

        if (mLastFetchMs > 0) {
            String updated = new SimpleDateFormat("HH:mm", Locale.getDefault())
                    .format(new Date(mLastFetchMs));
            text.append("\n").append(getString(R.string.stocks_updated)).append(" ").append(updated);
        }

        mInfoText.setText(text.toString());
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
