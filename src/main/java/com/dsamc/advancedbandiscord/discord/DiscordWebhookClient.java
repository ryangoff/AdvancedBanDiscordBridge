package com.dsamc.advancedbandiscord.discord;

import com.dsamc.advancedbandiscord.AdvancedBanDiscordBridgePlugin;
import com.dsamc.advancedbandiscord.model.WebhookMessage;
import java.io.IOException;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URL;
import java.nio.charset.StandardCharsets;

public final class DiscordWebhookClient {
    private final AdvancedBanDiscordBridgePlugin plugin;

    public DiscordWebhookClient(AdvancedBanDiscordBridgePlugin plugin) {
        this.plugin = plugin;
    }

    public boolean send(WebhookMessage message) {
        String webhookUrl = plugin.getConfig().getString("webhook.url", "").trim();
        if (webhookUrl.isEmpty()) {
            plugin.getLogger().warning("Webhook URL is empty; skipping Discord message.");
            return false;
        }

        try {
            return sendInternal(webhookUrl, message.toJson(), 0);
        } catch (IOException exception) {
            plugin.getLogger().warning("Failed to send Discord webhook: " + exception.getMessage());
            return false;
        }
    }

    private boolean sendInternal(String webhookUrl, String payload, int attempt) throws IOException {
        HttpURLConnection connection = (HttpURLConnection) new URL(URI.create(webhookUrl).toString()).openConnection();
        connection.setRequestMethod("POST");
        connection.setRequestProperty("Content-Type", "application/json");
        connection.setDoOutput(true);

        byte[] bytes = payload.getBytes(StandardCharsets.UTF_8);
        try (OutputStream outputStream = connection.getOutputStream()) {
            outputStream.write(bytes);
        }

        int responseCode = connection.getResponseCode();
        if (responseCode == 429 && attempt < 3) {
            String retryAfter = connection.getHeaderField("Retry-After");
            long delay = retryAfter == null ? 1000L : (long) (Double.parseDouble(retryAfter) * 1000L);
            try {
                Thread.sleep(Math.max(delay, 250L));
            } catch (InterruptedException interruptedException) {
                Thread.currentThread().interrupt();
                return false;
            }
            return sendInternal(webhookUrl, payload, attempt + 1);
        }

        if (responseCode >= 200 && responseCode < 300) {
            return true;
        }

        plugin.getLogger().warning("Discord webhook returned HTTP " + responseCode + ".");
        return false;
    }
}
