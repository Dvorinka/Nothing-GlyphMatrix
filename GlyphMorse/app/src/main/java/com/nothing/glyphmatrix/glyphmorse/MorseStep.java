package com.nothing.glyphmatrix.glyphmorse;

/**
 * One playable unit of a Morse sequence, together with the context needed to
 * draw a small "legend" of the current letter's pattern with the active symbol
 * highlighted, and the current letter character.
 */
public class MorseStep {

    public final MorseRenderer.Symbol symbol;

    /** The current letter's Morse pattern (e.g. "-.."), or "" during letter/word gaps. */
    public final String pattern;

    /** The current letter character (e.g. 'H'), or '\0' during gaps. */
    public final char letter;

    /** Index of the dot/dash within {@link #pattern} currently being sent, or -1
     * while the unit is a gap. */
    public final int activeIndex;

    public MorseStep(MorseRenderer.Symbol symbol, String pattern, char letter, int activeIndex) {
        this.symbol = symbol;
        this.pattern = pattern;
        this.letter = letter;
        this.activeIndex = activeIndex;
    }
}
