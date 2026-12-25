package dev.aide.json;

import dev.aide.json.exception.JsonValueException;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * A JSON array: an ordered sequence of JSON values.
 */
public final class JsonArray extends AbstractJsonValue implements JsonValue {

    private final List<JsonValue> elements;

    public JsonArray(List<JsonValue> elements) {
        Objects.requireNonNull(elements, "elements");
        var copy = new ArrayList<JsonValue>(elements.size());
        for (var e : elements) {
            if (e == null) {
                throw new IllegalArgumentException("array element must not be null; use JsonNull.INSTANCE");
            }
            copy.add(e);
        }
        this.elements = List.copyOf(copy);
    }

    public static JsonArray of(List<JsonValue> list) {
        return new JsonArray(list);
    }

    /**
     * Returns an array of the given values; convenience for building literal
     * arrays.
     */
    public static JsonArray of(JsonValue... values) {
        var list = new ArrayList<JsonValue>(values.length);
        for (var v : values) {
            if (v == null) {
                throw new IllegalArgumentException("array element must not be null; use JsonNull.INSTANCE");
            }
            list.add(v);
        }
        return new JsonArray(list);
    }

    /** Returns the elements of this array, in order. */
    public List<JsonValue> elements() {
        return elements;
    }

    @Override
    public JsonValue get(int idx) {
        int size = elements.size();
        if (idx < 0 || idx >= size) {
            var path = (sourcePath() == null ? "" : sourcePath()) + "[" + idx;
            throw new JsonValueException(
                    "JsonArray index " + idx + " out of range for size " + size,
                    path, sourceLine(), sourcePosition());
        }
        return elements.get(idx);
    }

    @Override
    public List<JsonValue> asList() {
        return elements;
    }

    @Override
    public boolean equals(Object o) {
        return this == o || (o instanceof JsonArray other && elements.equals(other.elements));
    }

    @Override
    public int hashCode() {
        return JsonSupport.hashStruct(this);
    }

    @Override
    public String toString() {
        JsonSupport.enterContainerToString();
        try {
            return elements.stream()
                    .map(JsonValue::toString)
                    .collect(Collectors.joining(",", "[", "]"));
        } finally {
            JsonSupport.exitContainerToString();
        }
    }
}
