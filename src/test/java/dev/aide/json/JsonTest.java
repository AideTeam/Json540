package dev.aide.json;

import dev.aide.json.exception.JsonParseException;
import dev.aide.json.exception.JsonValueException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.nio.charset.CharacterCodingException;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JsonTest {

    @Test
    void parsesAllValueTypes() {
        var v = Json.parse("""
                {"s":"x","n":1.5,"b":true,"z":null,"a":[1,2],"o":{}}
                """);
        assertEquals("x", v.get("s").asString());
        assertEquals(1.5, v.get("n").asDouble());
        assertTrue(v.get("b").asBoolean());
        assertTrue(v.get("z").tryValue().isEmpty());
        assertEquals(2, v.get("a").asList().size());
        assertTrue(v.get("o").asMap().isEmpty());
    }

    @Test
    void rejectsInvalidDocuments() {
        assertThrows(JsonParseException.class, () -> Json.parse("{\"a\":1,}"));
        assertThrows(JsonParseException.class, () -> Json.parse("[1,]"));
        assertThrows(JsonParseException.class, () -> Json.parse("{\"a\":1}//x"));
        assertThrows(JsonParseException.class, () -> Json.parse("01"));
        assertThrows(JsonParseException.class, () -> Json.parse("{\"a\":1} x"));
        assertThrows(JsonParseException.class, () -> Json.parse(""));
    }

    @Test
    void duplicateMemberNameReportsPathAndLocation() {
        var e = assertThrows(JsonParseException.class,
                () -> Json.parse("{\"providers\":1,\"providers\":2}"));
        assertEquals("{", e.getPath());
        assertEquals(1, e.getLine());
        assertEquals(16, e.getPosition());
        assertTrue(e.getMessage().contains("The duplicate member name: \"providers\" was already parsed."));
        assertTrue(e.getMessage().contains("Path: \"{\"."));
        assertTrue(e.getMessage().contains("Location: line 1, position 16."));
    }

    @Test
    void hugeExponentsAreAccepted() {
        var v = Json.parse("1e10001");
        assertEquals("1E+10001", v.toString());
        assertEquals(v, Json.parse("1e10001"));
        assertEquals("1E+2147483648", Json.parse("1e2147483648").toString());
        var e = assertThrows(JsonParseException.class, () -> Json.parse("1e2147483649"));
        assertTrue(e.getMessage().contains("exponent"));
    }

    @Test
    void unpairedSurrogatesAreAcceptedAndEscapedOnOutput() {
        var fromEscape = Json.parse("\"\\uDEAD\"");
        assertEquals("\uDEAD", fromEscape.asString());
        assertEquals("\"\\udead\"", fromEscape.toString());
        assertEquals(fromEscape, Json.parse(fromEscape.toString()));

        var literal = Json.parse("\"\uD800\"");
        assertEquals("\uD800", literal.asString());
        assertEquals("\"\\ud800\"", literal.toString());
        assertEquals(literal, Json.parse(literal.toString()));

        var s = JsonString.of("\u0001\uD800x");
        assertEquals("\"\\u0001\\ud800x\"", s.toString());
        assertEquals(s, Json.parse(s.toString()));
    }

    @Test
    void rejectsNonAsciiDigitsInUnicodeEscape() {
        assertThrows(JsonParseException.class,
                () -> Json.parse("\"\\u\u0660\u0660\u0664\u0661\""));
    }

    @Test
    void valueExceptionCarriesPathAndLocation() {
        var root = Json.parse("""
                {
                  "a": {
                    "b": [10]
                  }
                }
                """);
        var e = assertThrows(JsonValueException.class,
                () -> root.get("a").get("b").get(0).asBoolean());
        assertEquals("{a{b[0", e.getPath());
        assertEquals(3, e.getLine());
        assertEquals(11, e.getPosition());
        assertEquals("JsonNumber is not a JsonBoolean. Path: \"{a{b[0\". "
                + "Location: line 3, position 11.", e.getMessage());

        var missing = assertThrows(JsonValueException.class, () -> root.get("nope"));
        assertEquals("{nope", missing.getPath());
        assertEquals(1, missing.getLine());
        assertEquals(1, missing.getPosition());

        var outOfRange = assertThrows(JsonValueException.class,
                () -> Json.parse("[1,2]").get(5));
        assertEquals("[5", outOfRange.getPath());
        assertEquals(1, outOfRange.getLine());
        assertEquals(1, outOfRange.getPosition());
    }

    @Test
    void valuesNotFromParserHaveNoSourceInfo() {
        var e = assertThrows(JsonValueException.class,
                () -> JsonObject.of(Map.of("a", JsonNumber.of(1))).get("a").asBoolean());
        assertNull(e.getPath());
        assertEquals(-1, e.getLine());
        assertEquals(-1, e.getPosition());
        assertFalse(e.getMessage().contains("Location:"));
    }

    @Test
    void depthLimitIsExact() {
        String ok = "[".repeat(512) + "1" + "]".repeat(512);
        assertEquals(512, depth(Json.parse(ok)));
        String tooDeep = "[".repeat(513) + "1" + "]".repeat(513);
        var e = assertThrows(JsonParseException.class, () -> Json.parse(tooDeep));
        assertTrue(e.getMessage().contains("Nesting depth"));
    }

    private static int depth(JsonValue v) {
        int d = 0;
        while (v instanceof JsonArray a && !a.elements().isEmpty()) {
            d++;
            v = a.get(0);
        }
        return d;
    }

    @Test
    void crOnlyLineEndingsUpdateLineNumbers() {
        var e = assertThrows(JsonParseException.class, () -> Json.parse("{\r\"a\" : }"));
        assertEquals(2, e.getLine());
        assertEquals(7, e.getPosition());
    }

    @Test
    void illegalEscapeNewlineHasSensibleLocation() {
        var e = assertThrows(JsonParseException.class, () -> Json.parse("\"\\\n\""));
        assertEquals(1, e.getLine());
        assertEquals(3, e.getPosition());
    }

    @Test
    void numberLexicalValidation() {
        assertEquals(JsonNumber.of(1), JsonNumber.of("1"));
        assertTrue(JsonNumber.of("-0").isNegativeZero());
        for (var bad : List.of("+1", ".5", "1.", "001", "", " 1", "1 ", "NaN", "Infinity",
                "0x10", "1e", "1e+", "1e2147483649", "1e-2147483648")) {
            assertThrows(JsonParseException.class, () -> JsonNumber.of(bad), bad);
        }
        assertEquals("1.0", new JsonNumber(new BigDecimal("1.0")).toString());
        assertEquals("1E+2", JsonNumber.of("1e2").toString());
    }

    @Test
    void numericConversionsFollowJep() {
        assertEquals(123, Json.parse("123.0").asInt());
        assertEquals(23456, Json.parse("234.56E2").asInt());
        assertThrows(JsonValueException.class, () -> Json.parse("345.6").asInt());
        assertThrows(JsonValueException.class, () -> Json.parse("2147483648").asInt());
        assertThrows(JsonValueException.class, () -> Json.parse("1.8E309").asDouble());
        assertEquals(-0.0, Json.parse("-0.0").asDouble());
        assertEquals(3.141592653589793, Json.parse("3.141592653589793238462643383279").asDouble());

        // Converting an out-of-range value must not expand a huge exponent.
        var huge = Json.parse("1e2147483648");
        var e = assertThrows(JsonValueException.class, huge::asInt);
        assertTrue(e.getMessage().contains("out of range"));
        assertThrows(JsonValueException.class, huge::asDouble);
        assertThrows(JsonValueException.class, () -> Json.parse("1e-2147483647").asInt());
    }

    @Test
    void numericEqualityAndHashing() {
        var one = Json.parse("1");
        var onePointZero = Json.parse("1.0");
        var oneExp = Json.parse("1e0");
        assertEquals(one, onePointZero);
        assertEquals(one, oneExp);
        assertEquals(one.hashCode(), onePointZero.hashCode());
        assertEquals(one.hashCode(), oneExp.hashCode());

        var posZero = Json.parse("0");
        var negZero = Json.parse("-0");
        assertNotEquals(posZero, negZero);
        assertNotEquals(posZero.hashCode(), negZero.hashCode());
        assertEquals(negZero, Json.parse("-0.0"));
        assertEquals(-0.0, negZero.asDouble());

        Set<JsonValue> set = new HashSet<>(List.of(one, onePointZero, oneExp));
        assertEquals(1, set.size());
    }

    @Test
    void nullValuesAreEqualRegardlessOfOrigin() {
        var parsed = Json.parse("null");
        assertEquals(JsonNull.INSTANCE, parsed);
        assertEquals(JsonNull.INSTANCE.hashCode(), parsed.hashCode());
        assertTrue(parsed.tryValue().isEmpty());
    }

    @Test
    void nullMemberNamesAreRejected() {
        var obj = Json.parse("{}");
        assertThrows(NullPointerException.class, () -> obj.get((String) null));
        assertThrows(NullPointerException.class, () -> obj.tryGet(null));
    }

    @Test
    void manuallyBuiltDeepValuesDoNotOverflowWhenGenerated() {
        JsonValue v = JsonString.of("x");
        for (int i = 0; i < 600; i++) {
            v = JsonArray.of(v);
        }
        assertThrows(IllegalArgumentException.class, v::toString);
        var deep = v;
        assertThrows(IllegalArgumentException.class, () -> Json.toDisplayString(deep, " "));
    }

    @Test
    void displayStringRoundTrips() {
        var v = Json.parse("{\"a\":[1,{\"b\":\"c\"}],\"d\":null}");
        var pretty = Json.toDisplayString(v, "  ");
        assertEquals(v, Json.parse(pretty));
        assertEquals(v.toString(), Json.parse(v.toString()).toString());
    }

    @Test
    void strictUtf8DecodingAndBom() throws Exception {
        assertEquals("{}", Main.decodeStrictUtf8(new byte[]{'{', '}'}));
        assertEquals("{}", Main.decodeStrictUtf8(new byte[]{(byte) 0xEF, (byte) 0xBB, (byte) 0xBF, '{', '}'}));
        assertThrows(CharacterCodingException.class,
                () -> Main.decodeStrictUtf8(new byte[]{(byte) 0xC3, (byte) 0x28}));
    }

    @Test
    void toStringOfContainersIsCompact() {
        var v = Json.parse("{\"service\":\"web_server\",\"id\":3}");
        assertEquals("{\"service\":\"web_server\",\"id\":3}", v.toString());
    }
}
