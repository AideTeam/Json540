package dev.aide.json;

/**
 * A JSON boolean literal.
 */
public final class JsonBoolean extends AbstractJsonValue implements JsonValue {

    public static final JsonBoolean TRUE = new JsonBoolean(true);
    public static final JsonBoolean FALSE = new JsonBoolean(false);

    private final boolean value;

    public JsonBoolean(boolean value) {
        this.value = value;
    }

    public static JsonBoolean of(boolean value) {
        return value ? TRUE : FALSE;
    }

    /** Returns the Java boolean represented by this JSON boolean. */
    public boolean value() {
        return value;
    }

    @Override
    public boolean asBoolean() {
        return value;
    }

    @Override
    public boolean equals(Object o) {
        return this == o || (o instanceof JsonBoolean b && value == b.value);
    }

    @Override
    public int hashCode() {
        return JsonSupport.hashStruct(this);
    }

    @Override
    public String toString() {
        return String.valueOf(value);
    }
}
