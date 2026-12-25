package dev.aide.json;

/**
 * Single canonical implementation of RFC 8259 string escaping.
 *
 * <p>Every place in this library that emits JSON text (values, keys, and
 * pretty-printed output) must route through {@link #escape(String)} so that the
 * output is always parsable by {@link Json#parse(CharSequence)}.
 *
 * <p>The escape set follows RFC 8259: quotation mark, reverse solidus, and all
 * characters strictly below U+0020. Following ECMA-404 / {@code JSON.stringify}
 * practice, U+2028 and U+2029 are escaped as well so the emitted text is also
 * safe to embed in JavaScript source. Unpaired surrogate code units, which
 * RFC 8259's grammar permits even though they cannot be encoded as UTF-8, are
 * also escaped so the generated text contains only well-formed Unicode.
 */
final class JsonEscape {

    private static final char[] HEX = "0123456789abcdef".toCharArray();

    /**
     * Returns {@code s} with all characters that are illegal in a JSON string
     * encoded as escape sequences.
     */
    static String escape(String s) {
        int i = 0;
        int n = s.length();
        while (i < n) {
            char c = s.charAt(i);
            if (Character.isHighSurrogate(c) && i + 1 < n && Character.isLowSurrogate(s.charAt(i + 1))) {
                i += 2;
            } else if (needsEscape(c) || Character.isSurrogate(c)) {
                break;
            } else {
                i++;
            }
        }
        if (i == n) {
            return s;
        }
        var sb = new StringBuilder(n + 16);
        sb.append(s, 0, i);
        for (; i < n; i++) {
            char c = s.charAt(i);
            if (Character.isHighSurrogate(c) && i + 1 < n && Character.isLowSurrogate(s.charAt(i + 1))) {
                sb.append(c).append(s.charAt(i + 1));
                i++;
                continue;
            }
            if (needsEscape(c) || Character.isSurrogate(c)) {
                switch (c) {
                    case '"' -> sb.append("\\\"");
                    case '\\' -> sb.append("\\\\");
                    case '\b' -> sb.append("\\b");
                    case '\f' -> sb.append("\\f");
                    case '\n' -> sb.append("\\n");
                    case '\r' -> sb.append("\\r");
                    case '\t' -> sb.append("\\t");
                    default -> sb.append("\\u")
                            .append(HEX[(c >>> 12) & 0xF])
                            .append(HEX[(c >>> 8) & 0xF])
                            .append(HEX[(c >>> 4) & 0xF])
                            .append(HEX[c & 0xF]);
                }
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }

    /**
     * Escapes {@code s} and wraps it in double quotes.
     */
    static String quote(String s) {
        return "\"" + escape(s) + "\"";
    }

    private static boolean needsEscape(char c) {
        return c < 0x20 || c == '"' || c == '\\' || c == '\u2028' || c == '\u2029';
    }
}
