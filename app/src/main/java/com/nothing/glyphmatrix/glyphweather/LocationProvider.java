package com.nothing.glyphmatrix.glyphweather;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.Context;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;

import androidx.core.content.ContextCompat;

/**
 * Lightweight wrapper around Android's built-in {@link LocationManager} that
 * retrieves the device's current location. No Google Play Services dependency
 * required, so it works on all Android devices.
 *
 * Usage:
 *   if (LocationProvider.hasPermission(context)) {
 *       LocationProvider.getCurrentLocation(context, location -> {
 *           if (location != null) { ... use location ... }
 *       });
 *   }
 */
public final class LocationProvider {

    /** Callback invoked on the main thread with the device location, or null. */
    public interface Callback {
        void onLocation(Location location);
    }

    private LocationProvider() { }

    /** Returns true if the app has been granted coarse or fine location permission. */
    public static boolean hasPermission(Context context) {
        int coarse = ContextCompat.checkSelfPermission(context,
                Manifest.permission.ACCESS_COARSE_LOCATION);
        int fine = ContextCompat.checkSelfPermission(context,
                Manifest.permission.ACCESS_FINE_LOCATION);
        return coarse == PackageManager.PERMISSION_GRANTED
                || fine == PackageManager.PERMISSION_GRANTED;
    }

    /**
     * Asynchronously retrieves the current location. Tries the last known
     * location from all enabled providers first (fast), then falls back to a
     * one-shot GPS/network request if the last known location is stale or
     * missing. The callback is always invoked on the main thread.
     */
    @SuppressLint("MissingPermission")
    public static void getCurrentLocation(Context context, Callback callback) {
        if (!hasPermission(context)) {
            deliver(callback, null);
            return;
        }

        LocationManager lm = (LocationManager) context.getSystemService(Context.LOCATION_SERVICE);
        if (lm == null) {
            deliver(callback, null);
            return;
        }

        // Try last known location from all providers (fast path).
        Location best = null;
        long bestTime = 0;
        for (String provider : lm.getAllProviders()) {
            try {
                Location last = lm.getLastKnownLocation(provider);
                if (last != null && last.getTime() > bestTime) {
                    best = last;
                    bestTime = last.getTime();
                }
            } catch (SecurityException ignored) {
                // Permission revoked between check and call.
            }
        }

        // If we have a recent last known location (within 10 minutes), use it.
        long now = System.currentTimeMillis();
        if (best != null && (now - best.getTime()) < 10 * 60 * 1000L) {
            deliver(callback, best);
            return;
        }

        // Otherwise request a single fresh location update.
        // Prefer GPS for accuracy, fall back to network.
        String provider = pickProvider(lm);
        if (provider == null) {
            // No provider available; return whatever last known we have.
            deliver(callback, best);
            return;
        }

        final Location fallback = best;
        Handler handler = new Handler(Looper.getMainLooper());
        android.location.LocationListener listener = new android.location.LocationListener() {
            @Override
            public void onLocationChanged(Location location) {
                try {
                    lm.removeUpdates(this);
                } catch (SecurityException ignored) { }
                handler.post(() -> callback.onLocation(location));
            }

            @Override public void onProviderDisabled(String provider) { }
            @Override public void onProviderEnabled(String provider) { }
            @Override public void onStatusChanged(String provider, int status, Bundle extras) { }
        };

        try {
            lm.requestSingleUpdate(provider, listener, Looper.getMainLooper());
            // Timeout: if no fix within 8 seconds, deliver best-known or null.
            handler.postDelayed(() -> {
                try {
                    lm.removeUpdates(listener);
                } catch (SecurityException ignored) { }
                deliver(callback, fallback);
            }, 8000L);
        } catch (SecurityException e) {
            deliver(callback, fallback);
        }
    }

    private static String pickProvider(LocationManager lm) {
        try {
            if (lm.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                return LocationManager.GPS_PROVIDER;
            }
        } catch (SecurityException ignored) { }
        try {
            if (lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
                return LocationManager.NETWORK_PROVIDER;
            }
        } catch (SecurityException ignored) { }
        return null;
    }

    private static void deliver(Callback callback, Location location) {
        new Handler(Looper.getMainLooper()).post(() -> callback.onLocation(location));
    }
}
