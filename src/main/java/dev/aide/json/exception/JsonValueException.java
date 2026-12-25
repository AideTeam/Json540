package dev.aide.json.exception;

/**
 * Thrown when a {@code JsonValue} is of the wrong type for the requested
 * operation, when a requested member or element does not exist, or when a
 * numeric conversion is not exact.
 *
 * <p>Messages follow the JEP 540 shape: {@code JsonNumber is not a JsonBoolean.
 * Path: "{threadDump{threadContainers[0{threads[0{tid". Location: line 13,
 * position 19.} The path and location describe the value on which the failing
 * operation was invoked, when it was produced by parsing. Both are
 * {@code -1}/{@code null} when unknown, for example on values constructed
 * directly by application code.
 */
public class JsonValueException extends RuntimeException {

    private final String path;
    private final int line;
    private final int position;

    public JsonValueException(String msg) {
        this(msg, null, -1, -1);
    }

    public JsonValueException(String msg, String path) {
        this(msg, path, -1, -1);
    }

    /**
     * @param msg      the specific error
     * @param path     the path from the document root to the offending value,
     *                 or {@code null} if unknown
     * @param line     one-based line of the offending value, or {@code -1}
     * @param position one-based position within the line, or {@code -1}
     */
    public JsonValueException(String msg, String path, int line, int position) {
        super(msg == null ? null : decorate(msg, path, line, position));
        this.path = path;
        this.line = line;
        this.position = position;
    }

    private static String decorate(String msg, String path, int line, int position) {
        var sb = new StringBuilder(msg);
        if (path != null) {
            sb.append(" Path: \"").append(path).append("\".");
        }
        if (line >= 0) {
            sb.append(" Location: line ").append(line).append(", position ").append(position).append('.');
        }
        return sb.toString();
    }

    /** The path of the offending value, or {@code null} if unknown. */
    public String getPath() {
        return path;
    }

    /** One-based line number of the offending value, or {@code -1} if unknown. */
    public int getLine() {
        return line;
    }

    /** One-based position within the line, or {@code -1} if unknown. */
    public int getPosition() {
        return position;
    }
}
