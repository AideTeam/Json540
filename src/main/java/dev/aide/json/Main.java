package dev.aide.json;

import dev.aide.json.exception.JsonParseException;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;

public class Main {
    public static void main(String[] args) {
        try {
            String s = decodeStrictUtf8(System.in.readAllBytes());
            Json.parse(s);
            System.out.println("Correct JSON");
        } catch (JsonParseException e) {
            System.err.println("Wrong JSON: " + e.getMessage());
            System.exit(3);
        } catch (IOException e) {
            System.err.println("IO error: " + e.getMessage());
            System.exit(4);
        }
    }

    /**
     * Decodes stdin as UTF-8, rejecting malformed input instead of silently
     * replacing it. A leading byte order mark is ignored, as RFC 8259 permits
     * parsers to do.
     */
    static String decodeStrictUtf8(byte[] bytes) throws CharacterCodingException {
        var decoder = StandardCharsets.UTF_8.newDecoder()
                .onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT);
        String s = decoder.decode(ByteBuffer.wrap(bytes)).toString();
        if (!s.isEmpty() && s.charAt(0) == '\uFEFF') {
            s = s.substring(1);
        }
        return s;
    }
}
