package dev.aide.json;

import dev.aide.json.exception.JsonValueException;

/**
 * Common source metadata shared by every JSON value.
 *
 * <p>This class is an implementation detail. Values produced by
 * {@link Json#parse} record the path from the document root and the line and
 * position where they started; values constructed directly by application code
 * have no source information, and access errors on them omit the path and
 * location.
 */
abstract class AbstractJsonValue {

    private String sourcePath;
    private int sourceLine = -1;
    private int sourcePosition = -1;

    final void setSource(String path, int line, int position) {
        this.sourcePath = path;
        this.sourceLine = line;
        this.sourcePosition = position;
    }

    final String sourcePath() {
        return sourcePath;
    }

    final int sourceLine() {
        return sourceLine;
    }

    final int sourcePosition() {
        return sourcePosition;
    }

    /** Builds a {@link JsonValueException} carrying this value's source information. */
    final JsonValueException error(String message) {
        return new JsonValueException(message, sourcePath, sourceLine, sourcePosition);
    }
}
