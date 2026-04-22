package com.dsamc.advancedbandiscord.model;

public final class JsonEscaper {
    private JsonEscaper() {
    }

    public static String escape(String input) {
        return input
            .replace("\\", "\\\\")
            .replace("\"", "\\\"")
            .replace("\r", "\\r")
            .replace("\n", "\\n");
    }
}
