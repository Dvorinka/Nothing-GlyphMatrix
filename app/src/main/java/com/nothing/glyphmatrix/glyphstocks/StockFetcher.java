package com.nothing.glyphmatrix.glyphstocks;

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
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Fetches stock data for a list of tickers. Uses the Yahoo Finance public
 * chart API (no key required) to get current price and daily change percent.
 *
 * On any failure, falls back to a built-in demo dataset so the toy always has
 * something to display.
 */
public class StockFetcher {

    private static final String TAG = "StockFetcher";
    private static final int TIMEOUT_MS = 10_000;

    public static final String[] DEFAULT_TICKERS = {
            "AAPL", "MSFT", "GOOGL", "AMZN", "NVDA",
            "META", "TSLA", "AVGO", "LLY", "JPM"
    };

    public interface Callback {
        void onStockData(List<StockData> stocks);
    }

    public static void fetchAsync(String[] tickers, Callback callback) {
        new Thread(() -> {
            List<StockData> result = fetchSync(tickers);
            new Handler(Looper.getMainLooper()).post(() -> {
                if (callback != null) callback.onStockData(result);
            });
        }).start();
    }

    public static List<StockData> fetchSync(String[] tickers) {
        List<StockData> stocks = new ArrayList<>();
        for (String ticker : tickers) {
            StockData data = fetchOne(ticker);
            if (data != null) {
                stocks.add(data);
            }
        }
        if (stocks.isEmpty()) {
            return demoData(tickers);
        }
        return stocks;
    }

    private static StockData fetchOne(String ticker) {
        HttpURLConnection conn = null;
        try {
            // Yahoo Finance v8 chart API — no API key needed.
            String urlStr = "https://query1.finance.yahoo.com/v8/finance/chart/"
                    + ticker + "?interval=1d&range=1d";
            URL url = new URL(urlStr);
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("GET");
            conn.setConnectTimeout(TIMEOUT_MS);
            conn.setReadTimeout(TIMEOUT_MS);
            conn.setRequestProperty("User-Agent", "Mozilla/5.0");

            int code = conn.getResponseCode();
            if (code != 200) return null;

            InputStream is = conn.getInputStream();
            BufferedReader reader = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) sb.append(line);
            reader.close();

            JSONObject json = new JSONObject(sb.toString());
            JSONObject chart = json.getJSONObject("chart");
            JSONObject result = chart.getJSONArray("result").getJSONObject(0);
            JSONObject meta = result.getJSONObject("meta");

            double price = meta.getDouble("regularMarketPrice");
            double prevClose = meta.optDouble("chartPreviousClose", meta.optDouble("previousClose", price));
            double changePct = prevClose > 0 ? ((price - prevClose) / prevClose) * 100.0 : 0.0;

            return new StockData(ticker, price, changePct);
        } catch (Exception e) {
            Log.w(TAG, "Fetch failed for " + ticker, e);
            return null;
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    /** Demo data used when the network is unavailable (e.g. on emulator). */
    public static List<StockData> demoData(String[] tickers) {
        List<StockData> stocks = new ArrayList<>();
        // Realistic-looking demo prices with varied up/down movements.
        double[] prices =   {232.5, 428.3, 178.2, 201.8, 138.6, 598.1, 263.4, 173.9, 815.2, 247.6};
        double[] changes =  {+1.2,  -0.5,  +0.8,  +2.1,  -1.3,  +0.4,  -2.8,  +1.7,  +0.3,  -0.9};
        for (int i = 0; i < tickers.length && i < prices.length; i++) {
            stocks.add(new StockData(tickers[i], prices[i], changes[i]));
        }
        return stocks;
    }
}
