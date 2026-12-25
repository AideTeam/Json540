package dev.aide.json;

import java.util.Objects;

/**
 * A JSON string.
 *
 * <p>The value may contain unpaired surrogates, which RFC 8259 permits in the
 * grammar. Such characters are escaped as {@code \\uXXXX} when generating JSON
 * text, so the output remains parsable.
 */
public final class JsonString extends AbstractJsonValue implements JsonValue {

    private final String value;

    public JsonString(String value) {
        this.value = Objects.requireNonNull(value, "value");
    }

    public static JsonString of(String value) {
        return new JsonString(value);
    }

    /** Returns the Java string represented by this JSON string. */
    public String value() {
        return value;
    }

    @Override
    public String asString() {
        return value;
    }

    @Override
    public boolean equals(Object o) {
        return this == o || (o instanceof JsonString s && value.equals(s.value));
    }

    @Override
    public int hashCode() {
        return JsonSupport.hashStruct(this);
    }

    @Override
    public String toString() {
        return JsonEscape.quote(value);
    }
}
