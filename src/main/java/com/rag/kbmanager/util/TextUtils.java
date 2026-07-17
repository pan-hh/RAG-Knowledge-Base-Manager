package com.rag.kbmanager.util;

import java.text.Normalizer;
import java.util.regex.Pattern;

/**
 * Utility methods for text processing.
 */
public final class TextUtils {

    private static final Pattern GARBLED_PATTERN = Pattern.compile(
            "[\\u0000-\\u0008\\u000B\\u000C\\u000E-\\u001F\\u007F\\u0080-\\u009F\\uFFFE\\uFFFF]");
    private static final Pattern MULTIPLE_SPACES = Pattern.compile("[ \\t]{2,}");
    private static final Pattern MULTIPLE_BLANK_LINES = Pattern.compile("\\n{3,}");
    private static final Pattern HYPHENATION = Pattern.compile("(?<=\\p{L})-\\s*\\n(?=\\p{L})");

    // Sentence-ending punctuation in various languages
    private static final String SENTENCE_ENDERS = ".!?。！？；;:：";

    private TextUtils() {}

    /**
     * Returns true if the character is a CJK (Chinese / Japanese / Korean) ideograph.
     */
    public static boolean isCjk(char c) {
        Character.UnicodeBlock block = Character.UnicodeBlock.of(c);
        return block == Character.UnicodeBlock.CJK_UNIFIED_IDEOGRAPHS
                || block == Character.UnicodeBlock.CJK_UNIFIED_IDEOGRAPHS_EXTENSION_A
                || block == Character.UnicodeBlock.CJK_UNIFIED_IDEOGRAPHS_EXTENSION_B
                || block == Character.UnicodeBlock.CJK_SYMBOLS_AND_PUNCTUATION
                || block == Character.UnicodeBlock.HIRAGANA
                || block == Character.UnicodeBlock.KATAKANA
                || block == Character.UnicodeBlock.HANGUL_SYLLABLES
                || block == Character.UnicodeBlock.HANGUL_JAMO;
    }

    /**
     * Returns true if the text ends with sentence-ending punctuation.
     */
    public static boolean isSentenceEnd(String text) {
        if (text == null || text.isBlank()) {
            return true;
        }
        String trimmed = text.stripTrailing();
        if (trimmed.isEmpty()) {
            return true;
        }
        char lastChar = trimmed.charAt(trimmed.length() - 1);
        return SENTENCE_ENDERS.indexOf(lastChar) >= 0;
    }

    /**
     * Strips garbled / non-printable control characters
     * while preserving \n, \r, \t and normal printable text.
     */
    public static String stripGarbled(String text) {
        if (text == null || text.isEmpty()) {
            return "";
        }
        // NFC normalize to decompose combined characters, then strip
        String normalized = Normalizer.normalize(text, Normalizer.Form.NFC);
        return GARBLED_PATTERN.matcher(normalized).replaceAll("");
    }

    /**
     * Normalizes whitespace: replaces multiple spaces/tabs with a single space.
     */
    public static String normalizeWhitespace(String text) {
        if (text == null || text.isEmpty()) {
            return "";
        }
        return MULTIPLE_SPACES.matcher(text).replaceAll(" ");
    }

    /**
     * Normalizes multiple consecutive blank lines (3+) to at most two.
     */
    public static String normalizeBlankLines(String text) {
        if (text == null || text.isEmpty()) {
            return "";
        }
        return MULTIPLE_BLANK_LINES.matcher(text).replaceAll("\n\n");
    }

    /**
     * Resolves hyphenation: joins words split across line breaks
     * (e.g. &quot;exam-\nple&quot; → &quot;example&quot;).
     */
    public static String resolveHyphenation(String text) {
        if (text == null || text.isEmpty()) {
            return "";
        }
        return HYPHENATION.matcher(text).replaceAll("");
    }
}
