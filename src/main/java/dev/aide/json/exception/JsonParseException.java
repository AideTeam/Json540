package dev.aide.json.exception;

/**
 * Thrown when JSON text does not conform to RFC 8259.
 *
 * <p>The message shape follows JEP 540, for example:
 * <pre>
 * The duplicate member name: "providers" was already parsed. Path: "{". Location: line 2, position 4.
 * </pre>
 * {@link #getPath()} describes where in the document the error occurred
 * (for example {@code {threadDump{threads[0}) and {@link #getLine()} /
 * {@link #getPosition()} give the one-based source location. Both are
 * {@code -1} when unknown.
 */
public class JsonParseException extends RuntimeException {

    private final String path;
    private final int line;
    private final int position;

    public JsonParseException(String msg) {
        this(msg, null, -1, -1, null);
    }

    public JsonParseException(String msg, String path, int line, int position) {
        this(msg, path, line, position, null);
    }

    public JsonParseException(String msg, String path, int line, int position, Throwable cause) {
        super(msg == null ? null : decorate(msg, path, line, position), cause);
        this.path = path;
        this.line = line;
        this.position = position;
    }

    private static String decorate(String msg, String path, int line, int position) {
        if (path == null && line < 0) {
            return msg;
        }
        var sb = new StringBuilder(msg);
        if (path != null) {
            sb.append(" Path: \"").append(path).append("\".");
        }
        if (line >= 0) {
            sb.append(" Location: line ").append(line).append(", position ").append(position).append('.');
        }
        return sb.toString();
    }

    /** The path from the document root to the failing value, or {@code null}. */
    public String getPath() {
        return path;
    }

    /** One-based line number of the failure, or {@code -1} if unknown. */
    public int getLine() {
        return line;
    }

    /** One-based position within the line, or {@code -1} if unknown. */
    public int getPosition() {
        return position;
    }
}
