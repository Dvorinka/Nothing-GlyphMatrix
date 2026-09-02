package com.nothing.glyphmatrix.glyphweather;

import android.app.Service;
import android.content.ComponentName;
import android.content.Context;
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

/**
 * Glyph Toy that displays the current weather on the Glyph Matrix.
 * It fetches weather from Open-Meteo on bind and then every 15 minutes,
 * animates the matrix at 250 ms, and updates in AOD every 60 s.
 */
public class WeatherToyService extends Service {

    private static final int UPDATE_MS = 250;
    private static final int AOD_UPDATE_MS = 60_000;
    private static final int FETCH_INTERVAL_MS = 15 * 60 * 1_000;

    private GlyphMatrixManager mGM;
    private final Handler mHandler = new Handler(Looper.getMainLooper());
    private Runnable mUpdateRunnable;
    private Runnable mFetchRunnable;

    private final Object mLock = new Object();
    private final WeatherState mWeatherState = new WeatherState();
    private final WeatherRenderer mRenderer = new WeatherRenderer();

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
                    // Long press: could be used to toggle display mode.
                } else if (GlyphToy.EVENT_ACTION_DOWN.equals(event) ||
                        GlyphToy.EVENT_ACTION_UP.equals(event)) {
                    // Glyph Button touch events.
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
        mGM = GlyphMatrixManager.getInstance(getApplicationContext());
        mGM.init(new GlyphMatrixManager.Callback() {
            @Override
            public void onServiceConnected(ComponentName name) {
                mServiceConnected = true;

                String device;
                if (Common.is23112()) {
                    device = Glyph.DEVICE_23112;
                } else if (Common.is25111p()) {
                    device = Glyph.DEVICE_25111p;
                } else {
                    // No public device helper available; default to Phone (3).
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
                fetchWeather();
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

    private void fetchWeather() {
        boolean celsius = LocationStore.isUnitCelsius(this);
        String city = LocationStore.getCity(this);

        // Show a loading state on the matrix while fetching.
        synchronized (mLock) {
            mWeatherState.data = WeatherData.loading();
        }

        // If location permission is granted, use the device's GPS location.
        // Otherwise fall back to the last saved manual location.
        if (LocationProvider.hasPermission(this)) {
            LocationProvider.getCurrentLocation(this, location -> {
                if (location != null) {
                    double lat = location.getLatitude();
                    double lon = location.getLongitude();
                    LocationStore.save(this, lat, lon);
                    LocationStore.saveCity(this, "");
                    doFetch(lat, lon, celsius, "");
                } else {
                    // GPS unavailable — use saved location.
                    doFetch(LocationStore.getLatitude(this),
                            LocationStore.getLongitude(this), celsius, city);
                }
            });
        } else {
            doFetch(LocationStore.getLatitude(this),
                    LocationStore.getLongitude(this), celsius, city);
        }
    }

    private void doFetch(double latitude, double longitude, boolean celsius, String city) {
        WeatherFetcher.fetchAsync(latitude, longitude, celsius, city, data -> {
            synchronized (mLock) {
                mWeatherState.data = data;
            }
        });
    }

    private void renderFrame() {
        if (!mServiceConnected || mGM == null) return;

        WeatherData data;
        synchronized (mLock) {
            if (mWeatherState.data == null) {
                mWeatherState.data = WeatherData.loading();
            }
            data = mWeatherState.data;
        }
        mRenderer.setUnitCelsius(LocationStore.isUnitCelsius(this));
        mRenderer.advance();

        Bitmap bitmap = mRenderer.renderWeather(data, mMatrixSize, 255);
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
        } catch (Exception e) {
            // GlyphMatrixManager can throw GlyphException when the service is not ready.
        }
    }

    private static class WeatherState {
        WeatherData data = WeatherData.loading();
    }
}
