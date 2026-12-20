package dev.aide.json;

import dev.aide.json.exception.JsonParseException;
import dev.aide.json.exception.JsonValueException;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.Objects;

/**
 * A JSON number, held losslessly as a {@link BigDecimal}.
 *
 * <p>The conversions follow JEP 540 exactly:
 * <ul>
 *   <li>{@link #asInt()} and {@link #asLong()} succeed whenever the value is
 *       mathematically integral and representable in the target type, so
 *       {@code "123.0"} and {@code "234.56E2"} convert to {@code int} while
 *       {@code "345.6"} and {@code "2147483648"} do not;</li>
 *   <li>{@link #asDouble()} rounds to the nearest {@code double} and throws
 *       {@link JsonValueException} if the value is outside the range of
 *       {@code double} (so {@code 1.8E309} is rejected instead of yielding
 *       infinity). Negative zero is representable and is preserved.</li>
 * </ul>
 *
 * <p>RFC 8259 cannot express {@code NaN} or infinities, so the factory
 * methods reject non-finite {@code double} arguments rather than producing a
 * {@code JsonNumber} that has no valid JSON rendering.
 *
 * <p>Numbers compare by numeric value: {@code 1}, {@code 1.0} and {@code 1e0}
 * are equal and generate identical JSON text. Negative zero is the one
 * exception, per IEEE 754 and JEP 540: it is distinct from positive zero, and
 * {@link #asDouble()} returns {@code -0.0} for it.
 */
public record JsonNumber(BigDecimal raw, boolean negativeZero) implements JsonValue {

    /**
     * Creates a number from a {@link BigDecimal}; {@code -0.0} is not
     * distinguishable at this level, so the result is never negative zero.
     * Use {@link #of(double)} or {@link #of(String)} to retain that sign.
     */
    public JsonNumber(BigDecimal raw) {
        this(raw, false);
    }

    public JsonNumber {
        Objects.requireNonNull(raw, "raw");
        // Only a zero value can be negative zero.
        negativeZero = negativeZero && raw.signum() == 0;
    }

    /**
     * Creates a number from its JSON lexical form.
     *
     * @throws JsonParseException if {@code num} is not a valid RFC 8259 number
     */
    public static JsonNumber of(String num) {
        Objects.requireNonNull(num, "num");
        try {
            var raw = new BigDecimal(num);
            return new JsonNumber(raw, num.stripLeading().startsWith("-") && raw.signum() == 0);
        } catch (NumberFormatException e) {
            throw new JsonParseException("Not a valid JSON number: " + num, null, -1, -1, e);
        }
    }

    public static JsonNumber of(int v) {
        return new JsonNumber(BigDecimal.valueOf(v));
    }

    public static JsonNumber of(long v) {
        return new JsonNumber(BigDecimal.valueOf(v));
    }

    /**
     * Creates a number from a {@code double}, preserving negative zero.
     *
     * @throws IllegalArgumentException if {@code v} is {@code NaN} or infinite,
     *         which JSON cannot represent
     */
    public static JsonNumber of(double v) {
        if (!Double.isFinite(v)) {
            throw new IllegalArgumentException("JSON cannot represent the non-finite value " + v);
        }
        boolean negZero = v == 0.0 && Double.doubleToRawLongBits(v) != 0L;
        return new JsonNumber(BigDecimal.valueOf(v), negZero);
    }

    /**
     * Creates a number from a {@code BigInteger}.
     */
    public static JsonNumber of(BigInteger v) {
        return new JsonNumber(new BigDecimal(v));
    }

    /**
     * Creates a number from a {@code BigDecimal}.
     */
    public static JsonNumber of(BigDecimal v) {
        return new JsonNumber(Objects.requireNonNull(v, "v"));
    }

    /** Whether this value is negative zero. */
    public boolean isNegativeZero() {
        return negativeZero;
    }

    @Override
    public int asInt() {
        var v = exactIntegral();
        if (v == null) {
            throw notIntegral("int");
        }
        if (!fitsInt(v)) {
            throw outOfRange("int");
        }
        return v.intValue();
    }

    @Override
    public long asLong() {
        var v = exactIntegral();
        if (v == null) {
            throw notIntegral("long");
        }
        if (!fitsLong(v)) {
            throw outOfRange("long");
        }
        return v.longValue();
    }

    @Override
    public double asDouble() {
        if (negativeZero) {
            return -0.0;
        }
        var d = raw.doubleValue();
        // JEP 540: a value outside the range of double must throw rather than
        // silently convert to infinity. BigDecimal.doubleValue() maps only
        // out-of-range magnitudes to infinity, and the value is finite by
        // construction, so any infinite result is a range violation.
        if (Double.isInfinite(d)) {
            throw new JsonValueException("JsonNumber " + raw + " is out of range for double");
        }
        return d;
    }

    /**
     * Returns the value as a {@code BigInteger} if it is mathematically
     * integral, regardless of whether it fits in a {@code long}.
     *
     * @throws JsonValueException if the value has a fractional part
     */
    public BigInteger asBigInteger() {
        var v = exactIntegral();
        if (v == null) {
            throw notIntegral("BigInteger");
        }
        return v.toBigIntegerExact();
    }

    /**
     * Returns the value as a {@code BigDecimal} without loss of precision.
     *
     * <p>JEP 540 deliberately omits an {@code asBigDecimal} conversion method
     * from the {@code JsonValue} interface and recommends
     * {@code new BigDecimal(jsonNumber.toString())}. This accessor is kept
     * only as a non-interface convenience and returns the value already held.
     */
    public BigDecimal asBigDecimal() {
        return raw;
    }

    private JsonValueException notIntegral(String target) {
        return new JsonValueException("JsonNumber " + raw.toPlainString()
                + " cannot be converted to " + target + " exactly: not integral");
    }

    private JsonValueException outOfRange(String target) {
        return new JsonValueException("JsonNumber " + raw.toPlainString()
                + " cannot be converted to " + target + " exactly: out of range");
    }

    /**
     * Returns the value with no fractional part if it is mathematically
     * integral, else {@code null}.
     */
    private BigDecimal exactIntegral() {
        var stripped = raw.stripTrailingZeros();
        return stripped.scale() <= 0 ? stripped : null;
    }

    private static boolean fitsInt(BigDecimal v) {
        return v.compareTo(INT_MAX) <= 0 && v.compareTo(INT_MIN) >= 0;
    }

    private static boolean fitsLong(BigDecimal v) {
        return v.compareTo(LONG_MAX) <= 0 && v.compareTo(LONG_MIN) >= 0;
    }

    private static final BigDecimal INT_MAX = BigDecimal.valueOf(Integer.MAX_VALUE);
    private static final BigDecimal INT_MIN = BigDecimal.valueOf(Integer.MIN_VALUE);
    private static final BigDecimal LONG_MAX = BigDecimal.valueOf(Long.MAX_VALUE);
    private static final BigDecimal LONG_MIN = BigDecimal.valueOf(Long.MIN_VALUE);

    @Override
    public boolean equals(Object o) {
        if (!(o instanceof JsonNumber(BigDecimal raw1, boolean zero))) {
            return false;
        }
        // Negative zero is equal only to negative zero; all other values
        // compare by numeric value, so 1, 1.0 and 1e0 are equal.
        if (negativeZero || zero) {
            return negativeZero && zero;
        }
        return raw.compareTo(raw1) == 0;
    }

    @Override
    public int hashCode() {
        return JsonValue.hashStruct(this);
    }

    /**
     * Returns this number in a form that is valid JSON text and round-trips
     * numerically through {@link Json#parse(CharSequence)}.
     *
     * <p>Integral values print without a fractional part or exponent
     * ({@code 1.0} prints as {@code 1}); negative zero prints as {@code -0}
     * so its sign survives a round trip; other values use
     * {@link BigDecimal#toString()}, whose exponent form ({@code 1E+3}) is
     * still valid JSON.
     */
    @Override
    public String toString() {
        if (negativeZero) {
            return "-0.0";
        }
        var integral = exactIntegral();
        return integral != null ? integral.toBigIntegerExact().toString() : raw.toString();
    }
}
