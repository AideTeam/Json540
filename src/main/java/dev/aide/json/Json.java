package dev.aide.json;

import dev.aide.json.exception.JsonParseException;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.SequencedMap;

/**
 * Entry point for parsing and generating JSON documents.
 *
 * <p>Parsing is strict, per RFC 8259 and JEP 540: the input must be a complete
 * RFC 8259 JSON text. Trailing commas, comments, unescaped control characters
 * in strings, duplicate member names, leading zeros, and trailing content after
 * the root value are all rejected with a {@link JsonParseException} that
 * reports the path and location of the error.
 *
 * <p>The exception detail message follows the JEP 540 shape: the specific
 * error, the path from the root to the offending value, and the one-based line
 * and position, for example
 * {@code The duplicate member name: "providers" was already parsed. Path: "{". Location: line 2, position 4.}
 */
public final class Json {

    /** Maximum nesting depth accepted by the parser, to bound stack usage. */
    public static final int MAX_DEPTH = 512;

    /**
     * Maximum exponent magnitude accepted in a number literal. This bounds the
     * {@code BigDecimal} that a literal such as {@code 1e999999999} could
     * otherwise allocate, keeping parsing linear in input size.
     */
    public static final int MAX_EXPONENT = 10_000;

    private Json() {
        throw new Error("No instances");
    }

    /**
     * Parses a complete JSON document.
     *
     * @throws JsonParseException if the text is not a single well-formed RFC 8259
     *         document
     */
    public static JsonValue parse(CharSequence cs) {
        if (cs == null) {
            throw new NullPointerException("input");
        }
        return new SimpleJsonParser(cs).parseDocument();
    }

    /**
     * Parses a complete JSON document held in a {@code char} array.
     *
     * @throws JsonParseException if the text is not a single well-formed RFC 8259
     *         document
     */
    public static JsonValue parse(char[] chars) {
        if (chars == null) {
            throw new NullPointerException("input");
        }
        return parse(new String(chars));
    }

    /**
     * Returns a pretty-printed, parsable form of the given value, with nested
     * structures indented by {@code indent}.
     */
    public static String toDisplayString(JsonValue v, String indent) {
        if (v == null) {
            throw new NullPointerException("value");
        }
        if (indent == null) {
            throw new NullPointerException("indent");
        }
        return pretty(v, indent, 0);
    }

    private static String pretty(JsonValue v, String indent, int depth) {
        var pad = indent.repeat(depth);
        var innerPad = indent.repeat(depth + 1);
        return switch (v) {
            case JsonObject o -> {
                if (o.members().isEmpty()) yield "{}";
                var lines = new ArrayList<String>();
                for (var e : o.members().entrySet()) {
                    lines.add(innerPad + JsonEscape.quote(e.getKey()) + ": "
                            + pretty(e.getValue(), indent, depth + 1));
                }
                yield "{\n" + String.join(",\n", lines) + "\n" + pad + "}";
            }
            case JsonArray a -> {
                if (a.elements().isEmpty()) yield "[]";
                var lines = a.elements().stream()
                        .map(it -> innerPad + pretty(it, indent, depth + 1))
                        .toList();
                yield "[\n" + String.join(",\n", lines) + "\n" + pad + "]";
            }
            default -> v.toString();
        };
    }

    private static final class SimpleJsonParser {
        private final CharSequence src;

        /** Index of the next unread character; never beyond {@link #src} length. */
        private int pos;

        /** One-based line of the current position, maintained incrementally. */
        private int line = 1;

        /** One-based column of the current position, maintained incrementally. */
        private int column = 1;

        /** Current nesting depth, bounded by {@link #MAX_DEPTH}. */
        private int depth;

        /** Path segments to the value being parsed, each already carrying its { or [ prefix. */
        private final ArrayList<String> path = new ArrayList<>();

        SimpleJsonParser(CharSequence s) {
            src = s;
        }

        JsonValue parseDocument() {
            skipWs();
            if (pos >= src.length()) {
                throw parseError("Empty JSON document");
            }
            var v = parseValue();
            skipWs();
            if (pos < src.length()) {
                throw parseError("Unexpected content after the JSON value");
            }
            return v;
        }

        /** Advances one character, keeping the line/column counters current. */
        private void advance() {
            if (src.charAt(pos) == '\n') {
                line++;
                column = 1;
            } else {
                column++;
            }
            pos++;
        }

        private void skipWs() {
            while (pos < src.length()) {
                char c = src.charAt(pos);
                // RFC 8259 allows only space, tab, LF and CR between tokens.
                if (c != ' ' && c != '\t' && c != '\n' && c != '\r') {
                    return;
                }
                advance();
            }
        }

        /** Returns the next token character, skipping whitespace, without consuming it. */
        private char peek() {
            skipWs();
            if (pos >= src.length()) {
                throw parseError("Unexpected end of JSON document");
            }
            return src.charAt(pos);
        }

        /** Returns the next non-whitespace character and consumes it. */
        private char next() {
            char c = peek();
            advance();
            return c;
        }

        /**
         * Reads the next token character, skipping preceding whitespace, and
         * fails unless it is {@code expected}. Whitespace skipping matters for
         * {@code ':'}, which RFC 8259 permits to be separated from the name.
         */
        private void expect(char expected) {
            skipWs();
            if (next() != expected) {
                throw parseError("Expected '" + expected + "'");
            }
        }

        private String currentPath() {
            if (path.isEmpty()) {
                return null;
            }
            var sb = new StringBuilder();
            for (var seg : path) {
                sb.append(seg);
            }
            return sb.toString();
        }

        private JsonValue parseValue() {
            if (depth > MAX_DEPTH) {
                throw parseError("Nesting depth exceeds maximum of " + MAX_DEPTH);
            }
            return switch (peek()) {
                case '"' -> parseString();
                case '{' -> parseObject();
                case '[' -> parseArray();
                case 't' -> parseLiteral("true", JsonBoolean.TRUE);
                case 'f' -> parseLiteral("false", JsonBoolean.FALSE);
                case 'n' -> parseLiteral("null", JsonNull.INSTANCE);
                case '-', '0', '1', '2', '3', '4', '5', '6', '7', '8', '9' -> parseNumber();
                default -> throw parseError("Unexpected character " + describe(src.charAt(pos)));
            };
        }

        private JsonValue parseObject() {
            depth++;
            expect('{');
            SequencedMap<String, JsonValue> map = new LinkedHashMap<>();
            skipWs();
            if (peek() == '}') {
                advance();
            } else {
                while (true) {
                    if (peek() != '"') {
                        throw parseError("Expected a member name string");
                    }
                    // Remember where the name starts so a duplicate is reported
                    // at the name itself, not after it.
                    int nameLine = line;
                    int nameColumn = column;
                    var name = parseString().value();
                    path.add("{" + name);
                    if (map.containsKey(name)) {
                        // JEP 540: the path is the enclosing object, i.e. "{",
                        // and the location points at the duplicate name.
                        throw new JsonParseException("The duplicate member name: " + JsonEscape.quote(name)
                                + " was already parsed.", enclosingPath(), nameLine, nameColumn);
                    }
                    expect(':');
                    map.put(name, parseValue());
                    path.removeLast();

                    skipWs();
                    char c = peek();
                    if (c == ',') {
                        advance();
                        skipWs();
                        // RFC 8259 forbids a trailing comma before the closing brace.
                        if (peek() == '}') {
                            throw parseError("Unexpected '}' after ',' (trailing comma)");
                        }
                    } else if (c == '}') {
                        advance();
                        break;
                    } else {
                        throw parseError("Expected ',' or '}'");
                    }
                }
            }
            depth--;
            return JsonObject.of(map);
        }

        private String enclosingPath() {
            // The duplicate-name path excludes the member itself: "{", or the
            // full path when the duplicate is nested inside an object.
            if (path.isEmpty()) {
                return null;
            }
            var segments = new ArrayList<>(path.subList(0, path.size() - 1));
            if (segments.isEmpty()) {
                return "{";
            }
            var sb = new StringBuilder();
            for (var seg : segments) {
                sb.append(seg);
            }
            return sb.toString();
        }

        private JsonValue parseArray() {
            depth++;
            expect('[');
            var list = new ArrayList<JsonValue>();
            skipWs();
            if (peek() == ']') {
                advance();
            } else {
                while (true) {
                    path.add("[" + list.size());
                    list.add(parseValue());
                    path.removeLast();

                    skipWs();
                    char c = peek();
                    if (c == ',') {
                        advance();
                        skipWs();
                        // RFC 8259 forbids a trailing comma before the closing bracket.
                        if (peek() == ']') {
                            throw parseError("Unexpected ']' after ',' (trailing comma)");
                        }
                    } else if (c == ']') {
                        advance();
                        break;
                    } else {
                        throw parseError("Expected ',' or ']'");
                    }
                }
            }
            depth--;
            return JsonArray.of(list);
        }

        /**
         * Parses a string literal, decoding escapes. A {@code \\u} escape that
         * forms a high surrogate followed by a low surrogate escape is decoded
         * to a single code point; isolated surrogates are rejected because the
         * resulting text would not survive UTF-8 re-encoding.
         */
        private JsonString parseString() {
            expect('"');
            var sb = new StringBuilder();
            while (true) {
                if (pos >= src.length()) {
                    throw parseError("Unterminated string literal");
                }
                char c = src.charAt(pos);
                if (c == '"') {
                    advance();
                    return new JsonString(sb.toString());
                }
                if (c == '\\') {
                    advance();
                    sb.append(parseEscape());
                } else if (c < 0x20) {
                    throw parseError("Unescaped control character " + describe(c) + " in string");
                } else if (Character.isHighSurrogate(c)) {
                    // A literal surrogate pair is already a valid code point.
                    if (pos + 1 >= src.length() || !Character.isLowSurrogate(src.charAt(pos + 1))) {
                        throw parseError("Unpaired surrogate " + describe(c) + " in string");
                    }
                    sb.append(c).append(src.charAt(pos + 1));
                    advance();
                    advance();
                } else if (Character.isLowSurrogate(c)) {
                    throw parseError("Unpaired low surrogate " + describe(c) + " in string");
                } else {
                    sb.append(c);
                    advance();
                }
            }
        }

        /** Reads one escape after the backslash and returns the character(s). */
        private String parseEscape() {
            if (pos >= src.length()) {
                throw parseError("Unterminated escape sequence");
            }
            char esc = src.charAt(pos);
            advance();
            return switch (esc) {
                case '"', '\\', '/' -> String.valueOf(esc);
                case 'b' -> "\b";
                case 'f' -> "\f";
                case 'n' -> "\n";
                case 'r' -> "\r";
                case 't' -> "\t";
                case 'u' -> parseUnicodeEscape();
                default -> {
                    pos--;
                    column--;
                    throw parseError("Illegal escape sequence \\" + esc);
                }
            };
        }

        /**
         * Parses the four hex digits after {@code \\u}. A high surrogate is
         * combined with a following {@code \\uXXXX} low surrogate into one code
         * point; an unpaired surrogate is rejected.
         */
        private String parseUnicodeEscape() {
            char first = readHex4();
            if (Character.isHighSurrogate(first)) {
                if (pos + 1 < src.length() && src.charAt(pos) == '\\' && src.charAt(pos + 1) == 'u') {
                    int save = pos;
                    int saveLine = line;
                    int saveColumn = column;
                    advance();
                    advance();
                    char second = readHex4();
                    if (Character.isLowSurrogate(second)) {
                        return new String(Character.toChars(Character.toCodePoint(first, second)));
                    }
                    // Not a low surrogate: rewind and report the unpaired high.
                    pos = save;
                    line = saveLine;
                    column = saveColumn;
                }
                throw parseError("Unpaired high surrogate escape \\u" + hex4(first) + " in string");
            }
            if (Character.isLowSurrogate(first)) {
                throw parseError("Unpaired low surrogate escape \\u" + hex4(first) + " in string");
            }
            return String.valueOf(first);
        }

        private char readHex4() {
            if (pos + 4 > src.length()) {
                throw parseError("Truncated unicode escape sequence");
            }
            int code = 0;
            for (int i = 0; i < 4; i++) {
                int digit = Character.digit(src.charAt(pos + i), 16);
                if (digit < 0) {
                    throw parseError("Illegal unicode escape sequence");
                }
                code = (code << 4) | digit;
            }
            for (int i = 0; i < 4; i++) {
                advance();
            }
            return (char) code;
        }

        private static String hex4(char c) {
            return String.format("%04x", (int) c);
        }

        /**
         * Parses a number per RFC 8259:
         * {@code -?(0|[1-9]\\d*)(\\.\\d+)?([eE][+-]?\\d+)?}.
         *
         * <p>The exponent is bounded by {@link #MAX_EXPONENT} so that the
         * resulting {@code BigDecimal} is always cheap to build, hash and
         * compare, regardless of the digits supplied.
         */
        private JsonNumber parseNumber() {
            int start = pos;
            if (pos < src.length() && src.charAt(pos) == '-') {
                advance();
            }
            if (pos >= src.length()) {
                throw parseError("No digits found", start);
            }
            char first = src.charAt(pos);
            if (first == '0') {
                advance();
                if (pos < src.length() && isDigit(src.charAt(pos))) {
                    throw parseError("Number must not have a leading zero", start);
                }
            } else if (first >= '1' && first <= '9') {
                while (pos < src.length() && isDigit(src.charAt(pos))) {
                    advance();
                }
            } else {
                throw parseError("Number must have at least one digit", start);
            }
            if (pos < src.length() && src.charAt(pos) == '.') {
                advance();
                if (pos >= src.length() || !isDigit(src.charAt(pos))) {
                    throw parseError("Illegal number: fraction must have at least one digit", start);
                }
                while (pos < src.length() && isDigit(src.charAt(pos))) {
                    advance();
                }
            }
            if (pos < src.length() && (src.charAt(pos) == 'e' || src.charAt(pos) == 'E')) {
                advance();
                boolean negativeExponent = false;
                if (pos < src.length() && (src.charAt(pos) == '+' || src.charAt(pos) == '-')) {
                    negativeExponent = src.charAt(pos) == '-';
                    advance();
                }
                int expStart = pos;
                if (pos >= src.length() || !isDigit(src.charAt(pos))) {
                    throw parseError("Illegal number: exponent must have at least one digit", start);
                }
                int magnitude = 0;
                while (pos < src.length() && isDigit(src.charAt(pos))) {
                    if (magnitude <= MAX_EXPONENT) {
                        magnitude = magnitude * 10 + (src.charAt(pos) - '0');
                    }
                    advance();
                }
                if (magnitude > MAX_EXPONENT) {
                    throw parseError("Number exponent exceeds the maximum magnitude of "
                            + MAX_EXPONENT, expStart);
                }
                if (negativeExponent && magnitude > MAX_DEPTH + MAX_EXPONENT) {
                    // Cannot occur with MAX_EXPONENT above, but keeps the
                    // literal's scale within a fixed bound for future edits.
                    throw parseError("Number exponent too large", expStart);
                }
            }
            return JsonNumber.of(src.subSequence(start, pos).toString());        }

        private JsonValue parseLiteral(String literal, JsonValue ret) {
            int start = pos;
            for (int i = 0; i < literal.length(); i++) {
                if (pos >= src.length() || src.charAt(pos) != literal.charAt(i)) {
                    throw parseError("Illegal literal, expected '" + literal + "'", start);
                }
                advance();
            }
            return ret;
        }

        private static boolean isDigit(char c) {
            return c >= '0' && c <= '9';
        }

        private static String describe(char c) {
            if (c >= 0x20 && c < 0x7F) {
                return "'" + c + "'";
            }
            return String.format("U+%04X", (int) c);
        }

        private JsonParseException parseError(String msg) {
            return parseError(msg, -1, -1);
        }

        private JsonParseException parseError(String msg, int at) {
            int[] lc = locate(at);
            return new JsonParseException(msg, currentPath(), lc[0], lc[1]);
        }

        private JsonParseException parseError(String msg, int errLine, int errColumn) {
            if (errLine >= 0) {
                return new JsonParseException(msg, currentPath(), errLine, errColumn);
            }
            return new JsonParseException(msg, currentPath(), line, column);
        }

        /**
         * One-based line/column of an arbitrary offset. The common case is
         * {@code at == pos}, which the incremental counters answer directly;
         * only errors that point back at a token start rescan.
         */
        private int[] locate(int at) {
            if (at < 0 || at == pos) {
                return new int[] {line, column};
            }
            int line = 1;
            int col = 1;
            int limit = Math.min(at, src.length());
            for (int i = 0; i < limit; i++) {
                if (src.charAt(i) == '\n') {
                    line++;
                    col = 1;
                } else {
                    col++;
                }
            }
            return new int[] {line, col};
        }
    }
}
