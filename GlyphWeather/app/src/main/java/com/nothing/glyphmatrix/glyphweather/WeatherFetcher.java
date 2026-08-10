package com.nothing.glyphmatrix.glyphweather;

import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

/**
 * Fetches current weather (+ today's high/low and extended metrics) from
 * Open-Meteo on a background thread, and optionally resolves a human-readable
 * place name via Open-Meteo's geocoding API. Reports loading / error / ok
 * states instead of silently falling back, so the UI can show a loading
 * indicator and an error icon.
 *
 * Extended metrics: apparent temperature, relative humidity, wind speed and
 * direction, precipitation, UV index max, sunrise and sunset.
 */
public class WeatherFetcher {

    private static final String TAG = "WeatherFetcher";
    private static final int CONNECT_TIMEOUT_MS = 10_000;
    private static final int READ_TIMEOUT_MS = 10_000;

    public interface Callback {
        void onWeatherData(WeatherData data);
    }

    /**
     * Fetches weather asynchronously and delivers the result on the main thread.
     *
     * @param unitCelsius true for Celsius, false for Fahrenheit
     * @param locationName optional label to attach to the result (may be "")
     */
    public static void fetchAsync(double latitude, double longitude, boolean unitCelsius,
                                  String locationName, Callback callback) {
        new Thread(() -> {
            WeatherData data = fetchSync(latitude, longitude, unitCelsius, locationName);
            new Handler(Looper.getMainLooper()).post(() -> {
                if (callback != null) {
                    callback.onWeatherData(data);
                }
            });
        }).start();
    }

    public static WeatherData fetchSync(double latitude, double longitude, boolean unitCelsius,
                                         String locationName) {
        String tempUnit = unitCelsius ? "celsius" : "fahrenheit";
        String windUnit = unitCelsius ? "kmh" : "mph";
        HttpURLConnection connection = null;
        try {
            String urlString = "https://api.open-meteo.com/v1/forecast?latitude="
                    + latitude + "&longitude=" + longitude
                    + "&current_weather=true"
                    + "&hourly=relative_humidity_2m,apparent_temperature,precipitation"
                    + "&daily=temperature_2m_max,temperature_2m_min,precipitation_sum,"
                    + "uv_index_max,sunrise,sunset,winddirection_10m_dominant"
                    + "&current=weathercode,temperature_2m,apparent_temperature,"
                    + "relative_humidity_2m,wind_speed_10m,wind_direction_10m,"
                    + "precipitation,is_day"
                    + "&temperature_unit=" + tempUnit
                    + "&wind_speed_unit=" + windUnit
                    + "&timezone=auto";
            URL url = new URL(urlString);
            connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod("GET");
            connection.setConnectTimeout(CONNECT_TIMEOUT_MS);
            connection.setReadTimeout(READ_TIMEOUT_MS);
            connection.setDoInput(true);

            int responseCode = connection.getResponseCode();
            InputStream inputStream;
            if (responseCode >= 200 && responseCode < 300) {
                inputStream = connection.getInputStream();
            } else {
                inputStream = connection.getErrorStream();
            }

            if (inputStream == null) {
                return WeatherData.error();
            }

            BufferedReader reader = new BufferedReader(
                    new InputStreamReader(inputStream, StandardCharsets.UTF_8));
            StringBuilder response = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                response.append(line);
            }
            reader.close();

            if (responseCode < 200 || responseCode >= 300) {
                Log.w(TAG, "Open-Meteo returned " + responseCode + ": " + response);
                return WeatherData.error();
            }

            JSONObject json = new JSONObject(response.toString());

            // --- current_weather (always present) ---
            JSONObject current = json.getJSONObject("current_weather");
            int code = current.getInt("weathercode");
            float temperature = (float) current.getDouble("temperature");

            // --- extended current params (from "current" block if present) ---
            float apparentTemp = Float.NaN;
            int humidity = -1;
            float windSpeed = Float.NaN;
            int windDirection = -1;
            float precipitation = Float.NaN;
            boolean isDay = true;

            JSONObject currentExt = json.optJSONObject("current");
            if (currentExt != null) {
                apparentTemp = (float) currentExt.optDouble("apparent_temperature", Double.NaN);
                humidity = currentExt.optInt("relative_humidity_2m", -1);
                windSpeed = (float) currentExt.optDouble("wind_speed_10m", Double.NaN);
                windDirection = currentExt.optInt("wind_direction_10m", -1);
                precipitation = (float) currentExt.optDouble("precipitation", Double.NaN);
                isDay = currentExt.optInt("is_day", 1) == 1;
            }

            // --- daily ---
            float high = Float.NaN;
            float low = Float.NaN;
            float uvIndexMax = Float.NaN;
            float dailyPrecip = Float.NaN;
            String sunrise = "";
            String sunset = "";

            JSONObject daily = json.optJSONObject("daily");
            if (daily != null) {
                JSONArray maxArr = daily.optJSONArray("temperature_2m_max");
                JSONArray minArr = daily.optJSONArray("temperature_2m_min");
                if (maxArr != null && maxArr.length() > 0) high = (float) maxArr.getDouble(0);
                if (minArr != null && minArr.length() > 0) low = (float) minArr.getDouble(0);

                JSONArray uvArr = daily.optJSONArray("uv_index_max");
                if (uvArr != null && uvArr.length() > 0) uvIndexMax = (float) uvArr.getDouble(0);

                JSONArray precipArr = daily.optJSONArray("precipitation_sum");
                if (precipArr != null && precipArr.length() > 0) {
                    dailyPrecip = (float) precipArr.getDouble(0);
                }

                sunrise = daily.optString("sunrise", "");
                sunset = daily.optString("sunset", "");
                JSONArray srArr = daily.optJSONArray("sunrise");
                if (srArr != null && srArr.length() > 0) sunrise = srArr.getString(0);
                JSONArray ssArr = daily.optJSONArray("sunset");
                if (ssArr != null && ssArr.length() > 0) sunset = ssArr.getString(0);
            }

            // Use daily precipitation as fallback if current precipitation is NaN.
            if (Float.isNaN(precipitation) && !Float.isNaN(dailyPrecip)) {
                precipitation = dailyPrecip;
            }

            String name = locationName;
            if (name == null || name.isEmpty()) {
                name = reverseGeocode(latitude, longitude);
            }

            return new WeatherData(code, temperature, high, low,
                    apparentTemp, humidity, windSpeed, windDirection,
                    precipitation, uvIndexMax, sunrise, sunset, isDay,
                    name, System.currentTimeMillis(), WeatherData.State.OK);
        } catch (Exception e) {
            Log.w(TAG, "Weather fetch failed", e);
            return WeatherData.error();
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    /**
     * Best-effort reverse geocoding using Open-Meteo's geocoding API. Returns ""
     * on any failure so the UI can fall back to coordinates.
     */
    private static String reverseGeocode(double latitude, double longitude) {
        HttpURLConnection connection = null;
        try {
            String urlString = "https://geocoding-api.open-meteo.com/v1/search?name="
                    + URLEncoder.encode(String.format(Locale.US, "%.4f %.4f", latitude, longitude),
                            StandardCharsets.UTF_8.name())
                    + "&count=1&language=en&format=json";
            URL url = new URL(urlString);
            connection = (HttpURLConnection) url.openConnection();
            connection.setConnectTimeout(4000);
            connection.setReadTimeout(4000);
            if (connection.getResponseCode() != 200) return "";
            InputStream is = connection.getInputStream();
            BufferedReader reader = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            String l;
            while ((l = reader.readLine()) != null) sb.append(l);
            reader.close();
            JSONObject json = new JSONObject(sb.toString());
            JSONArray results = json.optJSONArray("results");
            if (results != null && results.length() > 0) {
                JSONObject first = results.getJSONObject(0);
                String name = first.optString("name", "");
                String admin = first.optString("admin1", "");
                if (!admin.isEmpty()) return name + ", " + admin;
                return name;
            }
        } catch (Exception ignored) {
        } finally {
            if (connection != null) connection.disconnect();
        }
        return "";
    }
}
