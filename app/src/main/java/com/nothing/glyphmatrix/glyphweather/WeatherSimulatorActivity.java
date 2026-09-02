package com.nothing.glyphmatrix.glyphweather;
import com.nothing.glyphmatrix.R;
import com.nothing.glyphmatrix.common.MatrixSimulationView;

import android.Manifest;
import android.content.ComponentName;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.location.Location;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.ActivityResultCallback;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Launch screen with a built-in matrix simulator. Runs on any Android phone or
 * emulator so you can test the dot-matrix rendering and weather animation
 * without a real Nothing phone.
 */
public class WeatherSimulatorActivity extends AppCompatActivity {

    private static final int UPDATE_MS = 250;

    private final Handler mHandler = new Handler(Looper.getMainLooper());
    private final WeatherRenderer mRenderer = new WeatherRenderer();
    private Runnable mUpdateRunnable;

    private MatrixSimulationView mMatrixPreview;
    private EditText mLatitudeInput;
    private EditText mLongitudeInput;
    private EditText mCityInput;
    private Button mSaveButton;
    private Button mFetchButton;
    private Button mUseGpsButton;
    private Button mUnitButton;
    private Button mSizeButton;
    private Button mOpenManagerButton;
    private TextView mInfoText;

    private WeatherData mWeatherData = WeatherData.loading();
    private int mMatrixSize = 25;
    private boolean mUnitCelsius = true;

    private final ActivityResultLauncher<String[]> mLocationPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(),
                    result -> {
                        Boolean granted = result.get(Manifest.permission.ACCESS_FINE_LOCATION);
                        if (granted == null) {
                            granted = result.get(Manifest.permission.ACCESS_COARSE_LOCATION);
                        }
                        if (granted != null && granted) {
                            fetchGpsLocation();
                        } else {
                            Toast.makeText(this, R.string.weather_gps_no_permission,
                                    Toast.LENGTH_LONG).show();
                        }
                    });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_weather_simulator);

        mMatrixPreview = findViewById(R.id.matrix_preview);
        mLatitudeInput = findViewById(R.id.latitude_input);
        mLongitudeInput = findViewById(R.id.longitude_input);
        mCityInput = findViewById(R.id.city_input);
        mSaveButton = findViewById(R.id.save_location);
        mFetchButton = findViewById(R.id.fetch_now);
        mUseGpsButton = findViewById(R.id.use_gps);
        mUnitButton = findViewById(R.id.toggle_unit);
        mSizeButton = findViewById(R.id.toggle_size);
        mOpenManagerButton = findViewById(R.id.open_manager);
        mInfoText = findViewById(R.id.weather_info);

        mUnitCelsius = LocationStore.isUnitCelsius(this);
        mRenderer.setUnitCelsius(mUnitCelsius);

        mLatitudeInput.setText(String.format(Locale.US, "%.4f", LocationStore.getLatitude(this)));
        mLongitudeInput.setText(String.format(Locale.US, "%.4f", LocationStore.getLongitude(this)));
        mCityInput.setText(LocationStore.getCity(this));

        mSaveButton.setOnClickListener(v -> saveLocation());
        mFetchButton.setOnClickListener(v -> fetchWeatherNow());
        mUseGpsButton.setOnClickListener(v -> onUseGpsClicked());

        mUnitButton.setOnClickListener(v -> {
            mUnitCelsius = !mUnitCelsius;
            LocationStore.saveUnit(this, mUnitCelsius);
            mRenderer.setUnitCelsius(mUnitCelsius);
            updateUnitLabel();
            // Re-fetch so the temperature is in the new unit.
            fetchWeatherNow();
        });

        mCityInput.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) { }
            @Override
            public void afterTextChanged(Editable s) {
                LocationStore.saveCity(WeatherSimulatorActivity.this, s.toString().trim());
            }
        });

        mSizeButton.setOnClickListener(v -> {
            mMatrixSize = mMatrixSize == 25 ? 13 : 25;
            updateSizeLabel();
            update();
        });

        mOpenManagerButton.setOnClickListener(v -> openToysManager());

        updateSizeLabel();
        updateUnitLabel();
        updateInfoText();
    }

    @Override
    protected void onResume() {
        super.onResume();
        startLoop();
        // Show the fallback immediately and then fetch live data.
        fetchWeatherNow();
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
        mRenderer.advance();
        Bitmap bitmap = mRenderer.renderWeather(mWeatherData, mMatrixSize, 255);
        mMatrixPreview.setBitmap(bitmap);
    }

    private void saveLocation() {
        String latText = mLatitudeInput.getText().toString().trim();
        String lonText = mLongitudeInput.getText().toString().trim();

        try {
            double latitude = Double.parseDouble(latText);
            double longitude = Double.parseDouble(lonText);

            if (latitude < -90.0 || latitude > 90.0 || longitude < -180.0 || longitude > 180.0) {
                throw new IllegalArgumentException("Coordinates out of range");
            }

            LocationStore.save(this, latitude, longitude);
            Toast.makeText(this, R.string.weather_location_saved, Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            Toast.makeText(this, R.string.weather_location_invalid, Toast.LENGTH_LONG).show();
        }
    }

    private void fetchWeatherNow() {
        double latitude = LocationStore.getLatitude(this);
        double longitude = LocationStore.getLongitude(this);
        String city = LocationStore.getCity(this);

        // Show a loading state on the matrix while fetching.
        mWeatherData = WeatherData.loading();
        mInfoText.setText(R.string.weather_fetching);
        update();

        WeatherFetcher.fetchAsync(latitude, longitude, mUnitCelsius, city, data -> {
            mWeatherData = data;
            updateInfoText();
            update();
        });
    }

    private void onUseGpsClicked() {
        if (LocationProvider.hasPermission(this)) {
            fetchGpsLocation();
        } else {
            mLocationPermissionLauncher.launch(new String[]{
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
            });
        }
    }

    private void fetchGpsLocation() {
        mInfoText.setText(R.string.weather_fetching);
        LocationProvider.getCurrentLocation(this, location -> {
            if (location == null) {
                Toast.makeText(this, R.string.weather_gps_unavailable,
                        Toast.LENGTH_LONG).show();
                updateInfoText();
                return;
            }
            double lat = location.getLatitude();
            double lon = location.getLongitude();
            LocationStore.save(this, lat, lon);
            // Clear the city label so reverse-geocoding fills it in.
            LocationStore.saveCity(this, "");
            mLatitudeInput.setText(String.format(Locale.US, "%.4f", lat));
            mLongitudeInput.setText(String.format(Locale.US, "%.4f", lon));
            mCityInput.setText("");
            fetchWeatherNow();
        });
    }

    private void updateInfoText() {
        if (mWeatherData.state == WeatherData.State.LOADING) {
            mInfoText.setText(R.string.weather_fetching);
            return;
        }
        if (mWeatherData.state == WeatherData.State.ERROR) {
            mInfoText.setText(R.string.weather_error);
            return;
        }

        String condition = WeatherRenderer.conditionName(mWeatherData.weatherCode);
        String unit = mUnitCelsius ? "°C" : "°F";
        String windUnit = mUnitCelsius ? "km/h" : "mph";
        StringBuilder text = new StringBuilder();

        // Line 1: condition, temperature, feels-like, high/low.
        text.append(condition).append(" · ")
                .append(Math.round(mWeatherData.temperature)).append(unit);

        if (mWeatherData.hasApparentTemp()) {
            text.append(" · Feels ").append(Math.round(mWeatherData.apparentTemp)).append(unit);
        }

        if (mWeatherData.hasHighLow()) {
            text.append(" · H ").append(Math.round(mWeatherData.tempHigh))
                    .append(" L ").append(Math.round(mWeatherData.tempLow));
        }

        // Line 2: humidity, wind, precipitation.
        text.append("\n");
        boolean first = true;
        if (mWeatherData.hasHumidity()) {
            text.append("Humidity ").append(mWeatherData.humidity).append("%");
            first = false;
        }
        if (mWeatherData.hasWind()) {
            if (!first) text.append(" · ");
            text.append("Wind ").append(String.format(Locale.US, "%.1f", mWeatherData.windSpeed))
                    .append(" ").append(windUnit);
            if (mWeatherData.windDirection >= 0) {
                text.append(" ").append(windDirectionToCompass(mWeatherData.windDirection));
            }
            first = false;
        }
        if (mWeatherData.hasPrecipitation()) {
            if (!first) text.append(" · ");
            text.append("Precip ").append(String.format(Locale.US, "%.1f", mWeatherData.precipitation)).append("mm");
        }

        // Line 3: UV, sunrise, sunset.
        text.append("\n");
        first = true;
        if (mWeatherData.hasUv()) {
            text.append("UV ").append(String.format(Locale.US, "%.1f", mWeatherData.uvIndexMax));
            first = false;
        }
        if (mWeatherData.hasSunTimes()) {
            if (!first) text.append(" · ");
            text.append("↑").append(formatTime(mWeatherData.sunrise))
                    .append(" ↓").append(formatTime(mWeatherData.sunset));
        }

        // Line 4: location + updated time.
        String location = mWeatherData.locationName;
        if (location == null || location.isEmpty()) {
            location = String.format(Locale.US, "%.4f, %.4f",
                    LocationStore.getLatitude(this), LocationStore.getLongitude(this));
        }
        text.append("\n").append(location);

        String updated = new SimpleDateFormat("HH:mm", Locale.getDefault())
                .format(new Date(mWeatherData.updatedAtMs));
        text.append(" · ").append(getString(R.string.weather_updated)).append(" ").append(updated);

        mInfoText.setText(text.toString());
    }

    /** Converts a wind direction in degrees to a compass label (N, NE, E, ...). */
    private static String windDirectionToCompass(int degrees) {
        String[] compass = {"N", "NNE", "NE", "ENE", "E", "ESE", "SE", "SSE",
                "S", "SSW", "SW", "WSW", "W", "WNW", "NW", "NNW"};
        int idx = (int) Math.round(degrees / 360.0 * 16) % 16;
        if (idx < 0) idx += 16;
        return compass[idx];
    }

    /** Formats an ISO 8601 datetime string (e.g. "2024-01-15T07:32") to "07:32". */
    private static String formatTime(String iso) {
        if (iso == null || iso.isEmpty()) return "?";
        int t = iso.indexOf('T');
        if (t >= 0 && t + 6 <= iso.length()) {
            return iso.substring(t + 1, t + 6);
        }
        return iso;
    }

    private void updateUnitLabel() {
        mUnitButton.setText(mUnitCelsius ? R.string.weather_unit_celsius : R.string.weather_unit_fahrenheit);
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
