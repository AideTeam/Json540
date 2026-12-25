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
 * is unavailable. Their messages name the actual and expected types. When the
 * value was produced by parsing, the exception also carries the path from the
 * document root and the value's line and position.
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
        throw JsonSupport.typeMismatch(this, "JsonObject");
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
        throw JsonSupport.typeMismatch(this, "JsonObject");
    }

    default JsonValue get(int idx) {
        throw JsonSupport.typeMismatch(this, "JsonArray");
    }

    /**
     * Returns this value, or an empty {@code Optional} if it is the JSON
     * {@code null} literal.
     */
    default Optional<JsonValue> tryValue() {
        return Optional.of(this);
    }

    default String asString() {
        throw JsonSupport.typeMismatch(this, "JsonString");
    }

    default int asInt() {
        throw JsonSupport.typeMismatch(this, "JsonNumber");
    }

    default long asLong() {
        throw JsonSupport.typeMismatch(this, "JsonNumber");
    }

    default double asDouble() {
        throw JsonSupport.typeMismatch(this, "JsonNumber");
    }

    default boolean asBoolean() {
        throw JsonSupport.typeMismatch(this, "JsonBoolean");
    }

    default Map<String, JsonValue> asMap() {
        throw JsonSupport.typeMismatch(this, "JsonObject");
    }

    default List<JsonValue> asList() {
        throw JsonSupport.typeMismatch(this, "JsonArray");
    }

    /**
     * The simple name of this value's JSON type, e.g. {@code "JsonNumber"}.
     *
     * <p>Resolved by type test rather than {@code getClass().getSimpleName()}
     * so the name is stable, independent of how a value was constructed and of
     * any future subclassing.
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
}
