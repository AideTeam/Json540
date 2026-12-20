package dev.aide.json;

import java.util.Objects;

/**
 * A JSON string.
 */
public record JsonString(String value) implements JsonValue {

    public JsonString {
        Objects.requireNonNull(value, "value");
    }

    public static JsonString of(String value) {
        return new JsonString(value);
    }

    @Override
    public String asString() {
        return value;
    }

    @Override
    public boolean equals(Object o) {
        return this == o || (o instanceof JsonString(String value1) && value.equals(value1));
    }

    @Override
    public int hashCode() {
        return JsonValue.hashStruct(this);
    }

    @Override
    public String toString() {
        return JsonEscape.quote(value);
    }
}
