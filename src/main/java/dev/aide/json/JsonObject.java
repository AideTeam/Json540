package dev.aide.json;

import dev.aide.json.exception.JsonValueException;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.SequencedMap;
import java.util.stream.Collectors;

/**
 * A JSON object: a sequence of uniquely named members, preserved in document
 * order.
 *
 * <p>Duplicate member names are rejected unconditionally, per JEP 540: an
 * object with duplicate names is ambiguous and its handling is unpredictable
 * across independent JSON implementations.
 */
public final class JsonObject extends AbstractJsonValue implements JsonValue {

    private final SequencedMap<String, JsonValue> members;

    public JsonObject(SequencedMap<String, JsonValue> members) {
        Objects.requireNonNull(members, "members");
        var copy = new LinkedHashMap<String, JsonValue>();
        for (var e : members.entrySet()) {
            var k = e.getKey();
            var v = e.getValue();
            if (k == null) {
                throw new IllegalArgumentException("object member name must not be null");
            }
            if (v == null) {
                throw new IllegalArgumentException(
                        "value of object member \"" + k + "\" must not be null; use JsonNull.INSTANCE");
            }
            if (copy.containsKey(k)) {
                throw new IllegalArgumentException("duplicate member name: \"" + k + "\"");
            }
            copy.put(k, v);
        }
        this.members = Collections.unmodifiableSequencedMap(copy);
    }

    /**
     * Creates an object from the given entries, preserving the map's iteration
     * order and rejecting duplicate names.
     *
     * @throws IllegalArgumentException if a member name is duplicated or a
     *         value is {@code null} (use {@code JsonNull.INSTANCE} for JSON null)
     */
    public static JsonObject of(Map<String, JsonValue> m) {
        return new JsonObject(new LinkedHashMap<>(m));
    }

    /** Returns the members of this object, in document order. */
    public SequencedMap<String, JsonValue> members() {
        return members;
    }

    @Override
    public JsonValue get(String name) {
        Objects.requireNonNull(name, "name");
        var v = members.get(name);
        if (v == null) {
            // The path points at the missing member; the location is the
            // object's own start because the member has no location.
            var path = (sourcePath() == null ? "" : sourcePath()) + "{" + name;
            throw new JsonValueException(
                    "JsonObject does not contain member " + JsonEscape.quote(name),
                    path, sourceLine(), sourcePosition());
        }
        return v;
    }

    @Override
    public Optional<JsonValue> tryGet(String name) {
        Objects.requireNonNull(name, "name");
        // The constructor rejects null values, so a mapping present in the map
        // is never null; an absent name is the only empty case.
        return members.containsKey(name) ? Optional.of(members.get(name)) : Optional.empty();
    }

    @Override
    public Map<String, JsonValue> asMap() {
        return members;
    }

    @Override
    public boolean equals(Object o) {
        return this == o || (o instanceof JsonObject other && members.equals(other.members));
    }

    @Override
    public int hashCode() {
        return JsonSupport.hashStruct(this);
    }

    @Override
    public String toString() {
        JsonSupport.enterContainerToString();
        try {
            return members.entrySet().stream()
                    .map(e -> JsonEscape.quote(e.getKey()) + ":" + e.getValue())
                    .collect(Collectors.joining(",", "{", "}"));
        } finally {
            JsonSupport.exitContainerToString();
        }
    }
}
