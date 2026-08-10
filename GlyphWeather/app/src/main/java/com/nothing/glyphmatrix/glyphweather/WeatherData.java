package com.nothing.glyphmatrix.glyphweather;

/**
 * Immutable snapshot of the current weather used by the renderer and UI.
 *
 * Carries enough context for a richer matrix display: the WMO weather code,
 * the current temperature plus the day's high/low, an optional location
 * label, the timestamp the data was fetched, and a state describing whether
 * the data is still loading, came from a failed fetch, or is valid.
 *
 * Also carries extended metrics: apparent (feels-like) temperature, relative
 * humidity, wind speed and direction, precipitation, UV index max, and
 * sunrise/sunset ISO strings.
 */
public class WeatherData {

    public enum State { LOADING, ERROR, OK }

    public final int weatherCode;
    public final float temperature;
    public final float tempHigh;
    public final float tempLow;
    public final float apparentTemp;
    public final int humidity;
    public final float windSpeed;
    public final int windDirection;
    public final float precipitation;
    public final float uvIndexMax;
    public final String sunrise;
    public final String sunset;
    public final boolean isDay;
    public final String locationName;
    public final long updatedAtMs;
    public final State state;

    public WeatherData(int weatherCode, float temperature) {
        this(weatherCode, temperature, Float.NaN, Float.NaN, Float.NaN, -1,
             Float.NaN, -1, Float.NaN, Float.NaN, "", "", true,
             "", System.currentTimeMillis(), State.OK);
    }

    public WeatherData(int weatherCode, float temperature, float tempHigh, float tempLow,
                       float apparentTemp, int humidity, float windSpeed, int windDirection,
                       float precipitation, float uvIndexMax, String sunrise, String sunset,
                       boolean isDay, String locationName, long updatedAtMs, State state) {
        this.weatherCode = weatherCode;
        this.temperature = temperature;
        this.tempHigh = tempHigh;
        this.tempLow = tempLow;
        this.apparentTemp = apparentTemp;
        this.humidity = humidity;
        this.windSpeed = windSpeed;
        this.windDirection = windDirection;
        this.precipitation = precipitation;
        this.uvIndexMax = uvIndexMax;
        this.sunrise = sunrise == null ? "" : sunrise;
        this.sunset = sunset == null ? "" : sunset;
        this.isDay = isDay;
        this.locationName = locationName == null ? "" : locationName;
        this.updatedAtMs = updatedAtMs;
        this.state = state;
    }

    public boolean hasHighLow() {
        return !Float.isNaN(tempHigh) && !Float.isNaN(tempLow);
    }

    public boolean hasApparentTemp() {
        return !Float.isNaN(apparentTemp);
    }

    public boolean hasHumidity() {
        return humidity >= 0;
    }

    public boolean hasWind() {
        return !Float.isNaN(windSpeed);
    }

    public boolean hasPrecipitation() {
        return !Float.isNaN(precipitation);
    }

    public boolean hasUv() {
        return !Float.isNaN(uvIndexMax);
    }

    public boolean hasSunTimes() {
        return !sunrise.isEmpty() && !sunset.isEmpty();
    }

    /** A loading placeholder. */
    public static WeatherData loading() {
        return new WeatherData(0, 0f, Float.NaN, Float.NaN, Float.NaN, -1,
                Float.NaN, -1, Float.NaN, Float.NaN, "", "", true,
                "", 0, State.LOADING);
    }

    /** An error / unavailable placeholder. */
    public static WeatherData error() {
        return new WeatherData(0, 0f, Float.NaN, Float.NaN, Float.NaN, -1,
                Float.NaN, -1, Float.NaN, Float.NaN, "", "", true,
                "", System.currentTimeMillis(), State.ERROR);
    }
}
