package dev.aide.json.exception;

/**
 * Thrown when a {@code JsonValue} is of the wrong type for the requested
 * operation, when a requested member or element does not exist, or when a
 * numeric conversion is not exact.
 *
 * <p>Messages follow the JEP 540 shape: {@code JsonNumber is not a JsonBoolean.
 * Path: "{threadDump{threads[0{tid". Location: <string>}, where the location is
 * rendered by the value's own {@code toString()}.
 */
public class JsonValueException extends RuntimeException {

    private final String path;

    public JsonValueException(String msg) {
        this(msg, null);
    }

    public JsonValueException(String msg, String path) {
        super(msg == null ? null : decorate(msg, path));
        this.path = path;
    }

    private static String decorate(String msg, String path) {
        return path == null ? msg : msg + " Path: \"" + path + "\".";
    }

    /** The path of the offending value, or {@code null}. */
    public String getPath() {
        return path;
    }
}
