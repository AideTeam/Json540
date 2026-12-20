package dev.aide.json;

import dev.aide.json.exception.JsonValueException;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * A JSON array: an ordered sequence of JSON values.
 */
public record JsonArray(List<JsonValue> elements) implements JsonValue {

    public JsonArray {
        var copy = new ArrayList<JsonValue>(elements.size());
        for (var e : elements) {
            if (e == null) {
                throw new IllegalArgumentException("array element must not be null; use JsonNull.INSTANCE");
            }
            copy.add(e);
        }
        elements = List.copyOf(copy);
    }

    public static JsonArray of(List<JsonValue> list) {
        return new JsonArray(list);
    }

    /**
     * Returns an array of the given values; convenience for building literal
     * arrays.
     */
    public static JsonArray of(JsonValue... values) {
        return new JsonArray(List.of(values));
    }

    @Override
    public JsonValue get(int idx) {
        int size = elements.size();
        if (idx < 0 || idx >= size) {
            throw new JsonValueException("JsonArray index " + idx + " out of range for size " + size);
        }
        return elements.get(idx);
    }

    @Override
    public List<JsonValue> asList() {
        return elements;
    }

    @Override
    public boolean equals(Object o) {
        return this == o || (o instanceof JsonArray(List<JsonValue> elements1) && elements.equals(elements1));
    }

    @Override
    public int hashCode() {
        return JsonValue.hashStruct(this);
    }

    @Override
    public String toString() {
        return elements.stream()
                .map(Objects::toString)
                .collect(Collectors.joining(",", "[", "]"));
    }
}
