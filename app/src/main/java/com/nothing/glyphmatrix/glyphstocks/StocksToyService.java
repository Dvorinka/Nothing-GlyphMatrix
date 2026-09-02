package com.nothing.glyphmatrix.glyphstocks;

import android.app.Service;
import android.content.ComponentName;
import android.content.Intent;
import android.graphics.Bitmap;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.Message;
import android.os.Messenger;

import com.nothing.ketchum.Common;
import com.nothing.ketchum.Glyph;
import com.nothing.ketchum.GlyphMatrixFrame;
import com.nothing.ketchum.GlyphMatrixManager;
import com.nothing.ketchum.GlyphMatrixObject;
import com.nothing.ketchum.GlyphToy;

import java.util.List;

/**
 * Glyph Toy that displays top 10 stock tickers on the Glyph Matrix.
 * Cycles through each stock every few seconds, showing ticker + price + arrow.
 * Fetches fresh data every 5 minutes. Compatible with Phone (3) 25x25 and
 * Phone (4a) Pro 13x13 matrices.
 */
public class StocksToyService extends Service {

    private static final int UPDATE_MS = 250;
    private static final int AOD_UPDATE_MS = 60_000;
    private static final int FETCH_INTERVAL_MS = 5 * 60 * 1000;

    private GlyphMatrixManager mGM;
    private final Handler mHandler = new Handler(Looper.getMainLooper());
    private Runnable mUpdateRunnable;
    private Runnable mFetchRunnable;

    private final Object mLock = new Object();
    private final StocksRenderer mRenderer = new StocksRenderer();
    private List<StockData> mStocks;

    private boolean mServiceConnected = false;
    private boolean mInAod = false;
    private int mMatrixSize;

    private final Messenger mMessenger = new Messenger(new Handler(Looper.getMainLooper()) {
        @Override
        public void handleMessage(Message msg) {
            if (msg.what == GlyphToy.MSG_GLYPH_TOY && msg.getData() != null) {
                String event = msg.getData().getString(GlyphToy.MSG_GLYPH_TOY_DATA);
                if (GlyphToy.EVENT_AOD.equals(event)) {
                    mInAod = true;
                    renderFrame();
                } else if (GlyphToy.EVENT_CHANGE.equals(event)) {
                    // Long press: skip to next stock.
                    synchronized (mLock) {
                        mRenderer.advance();
                        mRenderer.advance();
                        mRenderer.advance();
                    }
                }
            }
        }
    });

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
        // Load demo data immediately.
        mStocks = StockFetcher.demoData(StockFetcher.DEFAULT_TICKERS);
        mRenderer.setStocks(mStocks);

        mGM = GlyphMatrixManager.getInstance(getApplicationContext());
        mGM.init(new GlyphMatrixManager.Callback() {
            @Override
            public void onServiceConnected(ComponentName name) {
                mServiceConnected = true;

                String device;
                if (Common.is25111p()) {
                    device = Glyph.DEVICE_25111p;
                } else if (Common.is25111()) {
                    device = Glyph.DEVICE_25111;
                } else if (Common.is24111()) {
                    device = Glyph.DEVICE_24111;
                } else if (Common.is23112()) {
                    device = Glyph.DEVICE_23112;
                } else {
                    device = Glyph.DEVICE_23112;
                }

                mMatrixSize = Common.getDeviceMatrixLength();
                if (mMatrixSize <= 0) {
                    mMatrixSize = 25;
                }
                mGM.register(device);

                startUpdates();
                startFetchLoop();
            }

            @Override
            public void onServiceDisconnected(ComponentName name) {
                mServiceConnected = false;
            }
        });
    }

    private void startUpdates() {
        if (mUpdateRunnable != null) {
            mHandler.removeCallbacks(mUpdateRunnable);
        }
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

    private void startFetchLoop() {
        if (mFetchRunnable != null) {
            mHandler.removeCallbacks(mFetchRunnable);
        }
        mFetchRunnable = new Runnable() {
            @Override
            public void run() {
                fetchStocks();
                mHandler.postDelayed(this, FETCH_INTERVAL_MS);
            }
        };
        mHandler.post(mFetchRunnable);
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

    private void fetchStocks() {
        StockFetcher.fetchAsync(StockFetcher.DEFAULT_TICKERS, stocks -> {
            synchronized (mLock) {
                mStocks = stocks;
                mRenderer.setStocks(mStocks);
            }
        });
    }

    private void renderFrame() {
        if (!mServiceConnected || mGM == null) return;

        synchronized (mLock) {
            mRenderer.advance();
        }

        Bitmap bitmap = mRenderer.render(mMatrixSize, 255);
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
        } catch (Exception ignored) {
        }
    }
}
