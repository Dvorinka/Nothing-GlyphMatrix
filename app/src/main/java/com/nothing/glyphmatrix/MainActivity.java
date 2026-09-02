package com.nothing.glyphmatrix;

import android.content.ComponentName;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.nothing.glyphmatrix.glyphbreathing.BreathingSimulatorActivity;
import com.nothing.glyphmatrix.callstatus.CallStatusSimulatorActivity;
import com.nothing.glyphmatrix.glypheyes.EyesSimulatorActivity;
import com.nothing.glyphmatrix.glyphmorse.MorseSimulatorActivity;
import com.nothing.glyphmatrix.glyphstocks.StocksSimulatorActivity;
import com.nothing.glyphmatrix.glyphweather.WeatherSimulatorActivity;
import com.nothing.glyphmatrix.matrixwaterfall.WaterfallSimulatorActivity;
import com.nothing.glyphmatrix.musicvisualizer.MusicSimulatorActivity;
import com.nothing.glyphmatrix.tdboot.TDBootSimulatorActivity;
import com.nothing.glyphmatrix.wattage.WattageSimulatorActivity;

/**
 * Launcher activity that shows a list of all available Glyph Toys.
 * Tapping a toy opens its simulator screen where you can preview the effect
 * and activate it in the Nothing Glyph Toys manager.
 */
public class MainActivity extends AppCompatActivity {

    private static final ToyEntry[] TOYS = {
        new ToyEntry("Wattage", "Live charging wattage with lightning bolt", WattageSimulatorActivity.class, R.drawable.toy_preview_wattage),
        new ToyEntry("Call Status", "Calling phone animation → BUSY sign", CallStatusSimulatorActivity.class, R.drawable.toy_preview_callstatus),
        new ToyEntry("Music Visualizer", "Music-reactive spectrum, wave & rain", MusicSimulatorActivity.class, R.drawable.toy_preview_music),
        new ToyEntry("Eyes", "Playful eyes that look around and blink", EyesSimulatorActivity.class, R.drawable.toy_preview_eyes),
        new ToyEntry("TD Boot", "Developer boot sequence with code rain", TDBootSimulatorActivity.class, R.drawable.toy_preview_tdboot),
        new ToyEntry("Weather", "Live weather icon & temperature", WeatherSimulatorActivity.class, R.drawable.toy_preview_weather),
        new ToyEntry("Morse", "Flashes a message in Morse code", MorseSimulatorActivity.class, R.drawable.toy_preview_morse),
        new ToyEntry("Breathing", "Calming breathing ring", BreathingSimulatorActivity.class, R.drawable.toy_preview_breathing),
        new ToyEntry("Waterfall", "Matrix-style falling dot rain", WaterfallSimulatorActivity.class, R.drawable.toy_preview_waterfall),
        new ToyEntry("Stocks", "Stock tickers with live prices", StocksSimulatorActivity.class, R.drawable.toy_preview_stocks),
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        LinearLayout list = findViewById(R.id.toy_list);
        LayoutInflater inflater = LayoutInflater.from(this);

        for (ToyEntry toy : TOYS) {
            View item = inflater.inflate(R.layout.toy_list_item, list, false);

            TextView name = item.findViewById(R.id.toy_item_name);
            TextView summary = item.findViewById(R.id.toy_item_summary);
            View icon = item.findViewById(R.id.toy_item_icon);

            name.setText(toy.name);
            summary.setText(toy.summary);
            icon.setBackgroundResource(toy.iconRes);

            item.setOnClickListener(v -> {
                Intent intent = new Intent(MainActivity.this, toy.activityClass);
                startActivity(intent);
            });

            list.addView(item);
        }

        Button openManager = findViewById(R.id.open_manager);
        openManager.setOnClickListener(v -> openToysManager());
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

    private static class ToyEntry {
        final String name;
        final String summary;
        final Class<?> activityClass;
        final int iconRes;

        ToyEntry(String name, String summary, Class<?> activityClass, int iconRes) {
            this.name = name;
            this.summary = summary;
            this.activityClass = activityClass;
            this.iconRes = iconRes;
        }
    }
}
