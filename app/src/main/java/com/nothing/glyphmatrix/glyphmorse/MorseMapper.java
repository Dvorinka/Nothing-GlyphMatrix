package com.nothing.glyphmatrix.glyphmorse;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Converts a text message into a per-unit list of Morse symbols.
 *
 * Timing (one unit per list element):
 * - dot  = 1 unit
 * - dash = 3 units
 * - gap within a letter  = 1 unit
 * - gap between letters  = 3 units
 * - gap between words    = 7 units
 */
public class MorseMapper {

    private static final Map<Character, String> MORSE = new HashMap<>();

    static {
        MORSE.put('A', ".-");
        MORSE.put('B', "-...");
        MORSE.put('C', "-.-.");
        MORSE.put('D', "-..");
        MORSE.put('E', ".");
        MORSE.put('F', "..-.");
        MORSE.put('G', "--.");
        MORSE.put('H', "....");
        MORSE.put('I', "..");
        MORSE.put('J', ".---");
        MORSE.put('K', "-.-");
        MORSE.put('L', ".-..");
        MORSE.put('M', "--");
        MORSE.put('N', "-.");
        MORSE.put('O', "---");
        MORSE.put('P', ".--.");
        MORSE.put('Q', "--.-");
        MORSE.put('R', ".-.");
        MORSE.put('S', "...");
        MORSE.put('T', "-");
        MORSE.put('U', "..-");
        MORSE.put('V', "...-");
        MORSE.put('W', ".--");
        MORSE.put('X', "-..-");
        MORSE.put('Y', "-.--");
        MORSE.put('Z', "--..");
        MORSE.put('0', "-----");
        MORSE.put('1', ".----");
        MORSE.put('2', "..---");
        MORSE.put('3', "...--");
        MORSE.put('4', "....-");
        MORSE.put('5', ".....");
        MORSE.put('6', "-....");
        MORSE.put('7', "--...");
        MORSE.put('8', "---..");
        MORSE.put('9', "----.");
    }

    private static final int DOT_UNITS = 1;
    private static final int DASH_UNITS = 3;
    private static final int INTRA_LETTER_GAP = 1;
    private static final int LETTER_GAP = 3;
    private static final int WORD_GAP = 7;

    public static List<MorseStep> buildSequence(String message) {
        List<MorseStep> units = new ArrayList<>();
        if (message == null) {
            message = "";
        }
        String text = message.toUpperCase(Locale.ROOT).trim();
        if (text.isEmpty()) {
            text = "HELLO";
        }

        String[] words = text.split("\\s+");
        for (int w = 0; w < words.length; w++) {
            String word = words[w];
            for (int i = 0; i < word.length(); i++) {
                char c = word.charAt(i);
                String pattern = MORSE.get(c);
                if (pattern == null) {
                    continue;
                }
                for (int j = 0; j < pattern.length(); j++) {
                    char symbol = pattern.charAt(j);
                    if (symbol == '.') {
                        add(units, MorseRenderer.Symbol.DOT, pattern, c, j, DOT_UNITS);
                    } else if (symbol == '-') {
                        add(units, MorseRenderer.Symbol.DASH, pattern, c, j, DASH_UNITS);
                    }
                    if (j < pattern.length() - 1) {
                        add(units, MorseRenderer.Symbol.BLANK, pattern, c, j, INTRA_LETTER_GAP);
                    }
                }
                if (i < word.length() - 1) {
                    add(units, MorseRenderer.Symbol.BLANK, "", '\0', -1, LETTER_GAP);
                }
            }
            if (w < words.length - 1) {
                add(units, MorseRenderer.Symbol.BLANK, "", '\0', -1, WORD_GAP);
            }
        }

        // Add a trailing word gap so the loop has a clear pause before repeating.
        add(units, MorseRenderer.Symbol.BLANK, "", '\0', -1, WORD_GAP);

        return units;
    }

    private static void add(List<MorseStep> units, MorseRenderer.Symbol symbol,
                            String pattern, char letter, int activeIndex, int count) {
        for (int i = 0; i < count; i++) {
            units.add(new MorseStep(symbol, pattern, letter, activeIndex));
        }
    }
}
