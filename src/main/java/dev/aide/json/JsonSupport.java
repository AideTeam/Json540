package dev.aide.json;

import dev.aide.json.exception.JsonValueException;

/**
 * Package-private helpers shared by the JSON value implementations. Keeping
 * these here avoids exposing implementation details on the public
 * {@link JsonValue} interface.
 */
final class JsonSupport {

    private static final ThreadLocal<Integer> CONTAINER_DEPTH = ThreadLocal.withInitial(() -> 0);

    private JsonSupport() {
    }

    /** Guards recursive {@code toString} generation against arbitrarily deep values. */
    static void enterContainerToString() {
        int depth = CONTAINER_DEPTH.get();
        if (depth >= Json.MAX_DEPTH) {
            throw new IllegalArgumentException("Nesting depth exceeds maximum of " + Json.MAX_DEPTH);
        }
        CONTAINER_DEPTH.set(depth + 1);
    }

    static void exitContainerToString() {
        int depth = CONTAINER_DEPTH.get() - 1;
        if (depth <= 0) {
            CONTAINER_DEPTH.remove();
        } else {
            CONTAINER_DEPTH.set(depth);
        }
    }

    /**
     * Structural hash shared by all JSON types, kept consistent with each
     * type's structural {@code equals}.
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

    /** Builds the type-mismatch exception for {@code v}, with source info when available. */
    static JsonValueException typeMismatch(JsonValue v, String expectedType) {
        var message = v.typeName() + " is not a " + expectedType + ".";
        if (v instanceof AbstractJsonValue sourced) {
            return sourced.error(message);
        }
        return new JsonValueException(message);
    }
}
