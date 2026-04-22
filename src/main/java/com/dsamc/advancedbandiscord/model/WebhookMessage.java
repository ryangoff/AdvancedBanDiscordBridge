package com.dsamc.advancedbandiscord.model;

import java.util.ArrayList;
import java.util.List;

public record WebhookMessage(String username, String avatarUrl, String content, Embed embed) {
    public String toJson() {
        List<String> values = new ArrayList<>();
        if (!username.isBlank()) {
            values.add("\"username\":\"" + JsonEscaper.escape(username) + "\"");
        }
        if (!avatarUrl.isBlank()) {
            values.add("\"avatar_url\":\"" + JsonEscaper.escape(avatarUrl) + "\"");
        }
        if (!content.isBlank()) {
            values.add("\"content\":\"" + JsonEscaper.escape(content) + "\"");
        }
        values.add("\"embeds\":[" + embed.toJson() + "]");
        return "{" + String.join(",", values) + "}";
    }

    public record Embed(String title, int color, List<Field> fields, String footerText, String timestamp) {
        public String toJson() {
            List<String> values = new ArrayList<>();
            values.add("\"title\":\"" + JsonEscaper.escape(title) + "\"");
            values.add("\"color\":" + color);
            values.add("\"fields\":[" + fields.stream().map(Field::toJson).reduce((left, right) -> left + "," + right).orElse("") + "]");
            values.add("\"footer\":{\"text\":\"" + JsonEscaper.escape(footerText) + "\"}");
            values.add("\"timestamp\":\"" + JsonEscaper.escape(timestamp) + "\"");
            return "{" + String.join(",", values) + "}";
        }
    }

    public record Field(String name, String value, boolean inline) {
        public String toJson() {
            return "{\"name\":\"" + JsonEscaper.escape(name) + "\",\"value\":\"" + JsonEscaper.escape(value) + "\",\"inline\":" + inline + "}";
        }
    }
}
