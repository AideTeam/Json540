package dev.aide.json;

import java.util.Optional;

/**
 * The JSON {@code null} literal.
 *
 * <p>{@link #INSTANCE} is the canonical instance for values constructed by
 * application code. Parsed documents use distinct instances so that each
 * occurrence can carry its own source location; all instances are equal.
 */
public final class JsonNull extends AbstractJsonValue implements JsonValue {

    public static final JsonNull INSTANCE = new JsonNull();

    JsonNull() {
    }

    @Override
    public Optional<JsonValue> tryValue() {
        return Optional.empty();
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof JsonNull;
    }

    @Override
    public int hashCode() {
        return JsonSupport.hashStruct(this);
    }

    @Override
    public String toString() {
        return "null";
    }
}
