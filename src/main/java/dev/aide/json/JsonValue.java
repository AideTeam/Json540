package dev.aide.json;

import dev.aide.json.exception.JsonValueException;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * A JSON value: one of the four primitives (string, number, boolean, null) or
 * the two structures (object, array). The interface is sealed, so any instance
 * is always one of these six types and exhaustive {@code switch} expressions
 * need no {@code default} clause.
 *
 * <p>Access and conversion methods throw {@link JsonValueException} when the
 * value is of the wrong type or the requested member, element, or conversion
 * is unavailable. Their messages name the actual and expected types and may
 * carry the path to the offending value.
 *
 * <p>The signatures and the behavior of the access and conversion methods
 * follow <a href="https://openjdk.org/jeps/540">JEP 540: Simple JSON API</a>.
 * The numeric conversions implement the JEP's rules exactly:
 * <ul>
 *   <li>{@link #asInt()} and {@link #asLong()} succeed only when the number is
 *       mathematically integral and exactly representable in the target type,
 *       so {@code 123.0} and {@code 234.56E2} convert but {@code 345.6} does
 *       not;</li>
 *   <li>{@link #asDouble()} rounds to the nearest {@code double} but rejects
 *       values outside the range of {@code double} instead of producing
 *       {@link Double#POSITIVE_INFINITY} or {@link Double#NEGATIVE_INFINITY}.
 *       Negative zero is representable and is preserved.</li>
 * </ul>
 * {@code asBigDecimal} is deliberately not part of the API (JEP 540, section
 * "Provide additional conversion methods"); convert losslessly with
 * {@code new BigDecimal(jsonNumber.toString())}.
 */
public sealed interface JsonValue
        permits JsonString, JsonNumber, JsonBoolean, JsonNull, JsonObject, JsonArray {

    default JsonValue get(String name) {
        throw new JsonValueException(typeName() + " is not a JsonObject");
    }

    /**
     * Returns the member named {@code name}, or an empty {@code Optional} if it
     * is absent.
     *
     * <p>A member whose value is the JSON {@code null} literal is present, so it
     * yields {@code Optional.of(JsonNull)}; use {@link #tryValue()} to distinguish
     * a present JSON null from an absent member.
     *
     * <p>Throws {@link JsonValueException} if this value is not a JSON object.
     */
    default Optional<JsonValue> tryGet(String name) {
        throw new JsonValueException(typeName() + " is not a JsonObject");
    }

    default JsonValue get(int idx) {
        throw new JsonValueException(typeName() + " is not a JsonArray");
    }

    /**
     * Returns this value, or an empty {@code Optional} if it is the JSON
     * {@code null} literal.
     */
    default Optional<JsonValue> tryValue() {
        return Optional.of(this);
    }

    default String asString() {
        throw new JsonValueException(typeName() + " is not a JsonString");
    }

    default int asInt() {
        throw new JsonValueException(typeName() + " is not a JsonNumber");
    }

    default long asLong() {
        throw new JsonValueException(typeName() + " is not a JsonNumber");
    }

    default double asDouble() {
        throw new JsonValueException(typeName() + " is not a JsonNumber");
    }

    default boolean asBoolean() {
        throw new JsonValueException(typeName() + " is not a JsonBoolean");
    }

    default Map<String, JsonValue> asMap() {
        throw new JsonValueException(typeName() + " is not a JsonObject");
    }

    default List<JsonValue> asList() {
        throw new JsonValueException(typeName() + " is not a JsonArray");
    }

    /**
     * The simple name of this value's JSON type, e.g. {@code "JsonNumber"}.
     *
     * <p>Resolved by type test rather than {@code getClass().getSimpleName()}
     * so the name is stable, independent of how a record or singleton was
     * constructed and of any future subclassing.
     */
    default String typeName() {
        return switch (this) {
            case JsonString ignored -> "JsonString";
            case JsonNumber ignored -> "JsonNumber";
            case JsonBoolean ignored -> "JsonBoolean";
            case JsonNull ignored -> "JsonNull";
            case JsonObject ignored -> "JsonObject";
            case JsonArray ignored -> "JsonArray";
        };
    }

    /**
     * Structural hash shared by all JSON types, kept consistent with each
     * type's structural {@code equals}.
     *
     * <p>Numbers hash by numeric value, so {@code 1}, {@code 1.0} and
     * {@code 1e0} hash alike, matching {@code JsonNumber.equals}. Scalars use
     * a per-type seed so that, for example, {@code JsonBoolean.TRUE} and
     * {@code JsonNumber 1} do not collide with unrelated structural hashes.
     */
    static int hashStruct(JsonValue v) {
        return switch (v) {
            case JsonString s -> 31 * s.value().hashCode() + 1;
            case JsonNumber n -> n.isNegativeZero()
                    ? Long.hashCode(Double.doubleToRawLongBits(-0.0))
                    : 31 * n.raw().stripTrailingZeros().hashCode() + 2;
            case JsonBoolean b -> b.value() ? 1231 : 1237;
            case JsonNull ignored -> 42;
            case JsonObject o -> 31 * o.members().hashCode() + 3;
            case JsonArray a -> 31 * a.elements().hashCode() + 4;
        };
    }

    /**
     * Builds the {@link JsonValueException} for a type mismatch at this value,
     * naming the actual and the expected JSON type.
     */
    static JsonValueException typeMismatch(JsonValue v, String expectedType) {
        return new JsonValueException(v.typeName() + " is not a " + expectedType);
    }
}
