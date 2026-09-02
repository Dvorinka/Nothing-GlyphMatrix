package com.nothing.glyphmatrix.musicvisualizer;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.media.audiofx.Visualizer;

import androidx.core.content.ContextCompat;

/**
 * Captures audio for the visualizer.
 *
 * First it tries to use the system {@link Visualizer} (audio session 0) so it
 * reacts to music playing on the phone. If that fails because of permissions or
 * playback-capture restrictions, it falls back to a generated demo beat.
 */
public class AudioCapture {

    private static final int BAND_COUNT = 8;
    private static final float MAX_8BIT = 128.0f;

    public enum Source { PLAYBACK, DEMO }

    private final Context mContext;
    private Visualizer mVisualizer;
    private Source mSource = Source.DEMO;

    private final Object mLock = new Object();
    private final float[] mBands = new float[BAND_COUNT];
    private float mMaxMagnitude = 1.0f;

    AudioCapture(Context context) {
        mContext = context.getApplicationContext();
    }

    void start(Source source) {
        stop();
        mSource = source;
        if (source == Source.PLAYBACK) {
            tryStartVisualizer();
        }
    }

    void stop() {
        if (mVisualizer != null) {
            try {
                mVisualizer.setEnabled(false);
                mVisualizer.release();
            } catch (Exception ignored) {
            }
            mVisualizer = null;
        }
        mSource = Source.DEMO;
    }

    Source getSource() {
        return mSource;
    }

    float[] getBands() {
        synchronized (mLock) {
            if (mSource == Source.DEMO) {
                generateDemoBands(System.currentTimeMillis(), mBands);
            }
            return mBands.clone();
        }
    }

    private void tryStartVisualizer() {
        if (ContextCompat.checkSelfPermission(mContext, Manifest.permission.RECORD_AUDIO)
                != PackageManager.PERMISSION_GRANTED) {
            return;
        }

        try {
            mVisualizer = new Visualizer(0);
            int[] range = Visualizer.getCaptureSizeRange();
            int captureSize = Math.max(range[0], 256);
            if (captureSize > range[1]) captureSize = range[1];
            mVisualizer.setCaptureSize(captureSize);

            int rate = Math.min(Visualizer.getMaxCaptureRate(), 44100); // ~44 fps
            mVisualizer.setDataCaptureListener(
                    new Visualizer.OnDataCaptureListener() {
                        @Override
                        public void onWaveFormDataCapture(Visualizer visualizer,
                                                          byte[] waveform,
                                                          int samplingRate) {
                        }

                        @Override
                        public void onFftDataCapture(Visualizer visualizer,
                                                     byte[] fft,
                                                     int samplingRate) {
                            processFft(fft);
                        }
                    },
                    rate,
                    false,
                    true
            );
            mVisualizer.setEnabled(true);
            mSource = Source.PLAYBACK;
        } catch (Exception e) {
            mVisualizer = null;
            mSource = Source.DEMO;
        }
    }

    private void processFft(byte[] fft) {
        if (fft == null || fft.length < 4) return;

        int bins = fft.length / 2;
        float[] sums = new float[BAND_COUNT];
        int[] counts = new int[BAND_COUNT];

        // Skip the DC bin (k=0).
        for (int k = 1; k < bins; k++) {
            float r = fft[k * 2];
            float i = fft[k * 2 + 1];
            float mag = (float) Math.hypot(r, i) / MAX_8BIT;

            int band = logBand(k, bins);
            sums[band] += mag;
            counts[band]++;
        }

        float[] bands = new float[BAND_COUNT];
        float max = 0.01f;
        for (int b = 0; b < BAND_COUNT; b++) {
            if (counts[b] > 0) {
                bands[b] = sums[b] / counts[b];
            }
            if (bands[b] > max) max = bands[b];
        }

        // Slow-moving auto-gain so quiet songs still show movement and loud songs don't clip.
        mMaxMagnitude = Math.max(mMaxMagnitude * 0.995f, max);
        if (mMaxMagnitude > 0) {
            for (int b = 0; b < BAND_COUNT; b++) {
                bands[b] = Math.min(1.0f, bands[b] / mMaxMagnitude);
            }
        }

        synchronized (mLock) {
            System.arraycopy(bands, 0, mBands, 0, BAND_COUNT);
        }
    }

    private int logBand(int bin, int bins) {
        if (bin <= 0) return 0;
        if (bin >= bins) return BAND_COUNT - 1;
        double log = Math.log(bin) / Math.log(bins);
        int band = (int) (log * BAND_COUNT);
        return Math.max(0, Math.min(BAND_COUNT - 1, band));
    }

    private void generateDemoBands(long timeMs, float[] out) {
        float t = timeMs / 1000.0f;
        // 120 BPM four-on-the-floor with a kick, snare backbeat, hi-hats, a bass
        // line and a melodic mid — so the demo feels like real music instead of a
        // single slow sine. Each band is built from these components.
        float beatsPerSec = 2.0f; // 120 BPM
        float beat = t * beatsPerSec;
        float beatPhase = beat - (float) Math.floor(beat); // 0..1 within a beat
        int beatInMeasure = ((int) Math.floor(beat)) % 4;
        int measure = (int) Math.floor(beat / 4f);

        // Kick on every beat: sharp transient, fast decay.
        float kickEnv = (float) Math.exp(-beatPhase * 11.0);
        float kick = 0.95f * kickEnv;

        // Snare on beats 2 and 4 (the backbeat).
        boolean snareBeat = (beatInMeasure == 1 || beatInMeasure == 3);
        float snare = snareBeat ? 0.75f * (float) Math.exp(-beatPhase * 9.0) : 0.0f;

        // Hi-hat on 8th notes with a fast decay; accent the off-8th.
        float hatPhase = (t * beatsPerSec * 2.0f) % 1.0f;
        float hat = 0.5f * (float) Math.exp(-hatPhase * 26.0);

        // Bass line: a low pulse gated by the kick, wobbling in pitch per measure.
        float bassWobble = 0.35f + 0.25f * (float) Math.sin(t * 2.0 * Math.PI * (1.5 + 0.25 * (measure % 4)));
        float bass = (0.4f + 0.6f * kickEnv) * bassWobble;

        // Melodic mids: a simple per-beat scale pattern.
        float[] scale = {0.45f, 0.5f, 0.6f, 0.7f, 0.6f, 0.5f, 0.45f, 0.4f};
        float note = scale[(beatInMeasure + measure) % scale.length];
        float mid = note * (0.5f + 0.5f * (float) Math.sin(t * 2.0 * Math.PI * 6.0));
        float midHi = note * 0.8f * (0.5f + 0.5f * (float) Math.sin(t * 2.0 * Math.PI * 9.0));

        // Air / shimmer on top.
        float air = 0.15f + 0.25f * (float) Math.sin(t * 2.0 * Math.PI * 24.0);

        out[0] = clamp01(kick);
        out[1] = clamp01(Math.max(kick * 0.5f, bass));
        out[2] = clamp01(snare * 0.7f + mid * 0.3f);
        out[3] = clamp01(mid);
        out[4] = clamp01(midHi);
        out[5] = clamp01(hat * 0.6f + midHi * 0.3f);
        out[6] = clamp01(hat);
        out[7] = clamp01(hat * 0.5f + Math.max(0, air));
    }

    private static float clamp01(float v) {
        return v < 0f ? 0f : (v > 1f ? 1f : v);
    }
}
