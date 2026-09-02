package com.nothing.glyphmatrix.glyphweather;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * Persists the user's weather location, temperature unit preference and an
 * optional location label. Falls back to London (51.5, -0.1) if no location
 * has been saved.
 */
public class LocationStore {

    private static final String PREFS_NAME = "com.nothing.glyphmatrix.glyphweather.LOCATION";
    private static final String KEY_LATITUDE = "latitude";
    private static final String KEY_LONGITUDE = "longitude";
    private static final String KEY_UNIT_CELSIUS = "unit_celsius";
    private static final String KEY_CITY = "city";

    public static final double DEFAULT_LATITUDE = 51.5;
    public static final double DEFAULT_LONGITUDE = -0.1;

    public static double getLatitude(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        return prefs.getFloat(KEY_LATITUDE, (float) DEFAULT_LATITUDE);
    }

    public static double getLongitude(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        return prefs.getFloat(KEY_LONGITUDE, (float) DEFAULT_LONGITUDE);
    }

    public static boolean isUnitCelsius(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        return prefs.getBoolean(KEY_UNIT_CELSIUS, true);
    }

    public static String getCity(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        return prefs.getString(KEY_CITY, "");
    }

    public static void save(Context context, double latitude, double longitude) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        prefs.edit()
                .putFloat(KEY_LATITUDE, (float) latitude)
                .putFloat(KEY_LONGITUDE, (float) longitude)
                .apply();
    }

    public static void saveUnit(Context context, boolean celsius) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        prefs.edit().putBoolean(KEY_UNIT_CELSIUS, celsius).apply();
    }

    public static void saveCity(Context context, String city) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        prefs.edit().putString(KEY_CITY, city == null ? "" : city).apply();
    }
}
