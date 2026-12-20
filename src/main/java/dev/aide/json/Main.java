package dev.aide.json;

import dev.aide.json.exception.JsonParseException;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

public class Main {
    public static void main(String[] args) {
        try {
            String s = new String(System.in.readAllBytes(), StandardCharsets.UTF_8);
            Json.parse(s);
            System.out.println("Correct JSON");
        } catch (JsonParseException e) {
            System.err.println("Wrong JSON: " + e.getMessage());
            System.exit(3);
        }catch (IOException e) {
            System.err.println("IO error: " + e.getMessage());
            System.exit(4);
        }
    }
}
