package com.nothing.glyphmatrix.glyphstocks;

/**
 * Represents a single stock ticker with its current price and daily change.
 */
public class StockData {

    public final String symbol;
    public final double price;
    public final double changePercent;
    public final boolean up;

    public StockData(String symbol, double price, double changePercent) {
        this.symbol = symbol;
        this.price = price;
        this.changePercent = changePercent;
        this.up = changePercent >= 0;
    }

    public String formatPrice() {
        if (price >= 1000) {
            return String.valueOf(Math.round(price));
        }
        return String.format(java.util.Locale.US, "%.1f", price);
    }

    public String formatChange() {
        String sign = up ? "+" : "";
        return sign + String.format(java.util.Locale.US, "%.1f", changePercent) + "%";
    }
}
