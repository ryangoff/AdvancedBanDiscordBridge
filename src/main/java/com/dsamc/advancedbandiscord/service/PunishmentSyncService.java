package com.dsamc.advancedbandiscord.service;

import com.dsamc.advancedbandiscord.AdvancedBanDiscordBridgePlugin;
import com.dsamc.advancedbandiscord.data.StateStore;
import com.dsamc.advancedbandiscord.discord.DiscordWebhookClient;
import com.dsamc.advancedbandiscord.model.WebhookMessage;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import me.leoko.advancedban.manager.PunishmentManager;
import me.leoko.advancedban.utils.Punishment;
import me.leoko.advancedban.utils.SQLQuery;
import org.bukkit.Bukkit;

public final class PunishmentSyncService {
    private static final DateTimeFormatter ISO_FORMATTER = DateTimeFormatter.ISO_OFFSET_DATE_TIME.withZone(ZoneOffset.UTC);
    private static final int DEFAULT_MAX_CACHE_ENTRIES = 5000;

    private final AdvancedBanDiscordBridgePlugin plugin;
    private final StateStore stateStore;
    private final DiscordWebhookClient webhookClient;

    public PunishmentSyncService(AdvancedBanDiscordBridgePlugin plugin, StateStore stateStore, DiscordWebhookClient webhookClient) {
        this.plugin = plugin;
        this.stateStore = stateStore;
        this.webhookClient = webhookClient;
    }

    public void startupImport() {
        if (!plugin.getConfig().getBoolean("sync.import-on-startup", true)) {
            return;
        }

        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            List<Punishment> punishments = loadStartupPunishments();
            int queued = 0;
            for (Punishment punishment : punishments) {
                if (queuePunishment(punishment, true)) {
                    queued++;
                }
            }
            plugin.getLogger().info("Startup sync checked " + punishments.size() + " punishments and posted " + queued + " new entries.");
        });
    }

    public boolean queuePunishment(Punishment punishment, boolean startupSync) {
        if (punishment == null) {
            return false;
        }

        String fingerprint = fingerprint(punishment);
        if (stateStore.hasSent(fingerprint)) {
            return false;
        }

        WebhookMessage message = buildMessage(punishment, startupSync);
        boolean sent = webhookClient.send(message);
        if (sent) {
            stateStore.markSent(
                fingerprint,
                plugin.getConfig().getInt("sync.sent-cache-size", DEFAULT_MAX_CACHE_ENTRIES)
            );
        }
        return sent;
    }

    private List<Punishment> loadStartupPunishments() {
        Map<Integer, Punishment> punishments = new LinkedHashMap<>();
        PunishmentManager punishmentManager = PunishmentManager.get();

        if (plugin.getConfig().getBoolean("sync.include-active", true)) {
            for (Punishment punishment : punishmentManager.getPunishments(SQLQuery.SELECT_ALL_PUNISHMENTS)) {
                punishments.put(punishment.getId(), punishment);
            }
        }

        if (plugin.getConfig().getBoolean("sync.include-history", true)) {
            for (Punishment punishment : punishmentManager.getPunishments(SQLQuery.SELECT_ALL_PUNISHMENTS_HISTORY)) {
                punishments.put(punishment.getId(), punishment);
            }
        }

        return punishments.values().stream()
            .sorted(Comparator.comparingInt(Punishment::getId))
            .toList();
    }

    private WebhookMessage buildMessage(Punishment punishment, boolean startupSync) {
        String webhookName = plugin.getConfig().getString("webhook.username", "AdvancedBan");
        String avatarUrl = plugin.getConfig().getString("webhook.avatar-url", "");
        String contentPrefix = plugin.getConfig().getString("messages.content-prefix", "");
        String content = contentPrefix.isBlank() ? "" : contentPrefix + " " + punishment.getType().name();

        List<WebhookMessage.Field> fields = new ArrayList<>();
        fields.add(new WebhookMessage.Field("Player", safe(punishment.getName()), true));
        fields.add(new WebhookMessage.Field("UUID", code(safe(punishment.getUuid())), false));
        fields.add(new WebhookMessage.Field("Type", safe(punishment.getType().name()), true));
        fields.add(new WebhookMessage.Field("Staff", safe(punishment.getOperator()), true));
        fields.add(new WebhookMessage.Field("Reason", safe(punishment.getReason()), false));
        fields.add(new WebhookMessage.Field("Start", timestamp(punishment.getStart()), true));
        fields.add(new WebhookMessage.Field("End", punishment.getEnd() <= 0 ? "Permanent" : timestamp(punishment.getEnd()), true));
        fields.add(new WebhookMessage.Field("Punishment ID", "#" + punishment.getId(), true));
        fields.add(new WebhookMessage.Field("Calculation", safe(punishment.getCalculation()), true));

        String titlePrefix = startupSync ? "Imported punishment" : "New punishment";
        String footer = startupSync ? "AdvancedBan startup sync" : "AdvancedBan live event";
        int color = colorForType(punishment.getType().name());

        WebhookMessage.Embed embed = new WebhookMessage.Embed(
            titlePrefix + ": " + punishment.getType().name(),
            color,
            fields,
            footer,
            ISO_FORMATTER.format(Instant.now())
        );

        return new WebhookMessage(webhookName, avatarUrl, content, embed);
    }

    private String timestamp(long millis) {
        if (millis <= 0) {
            return "Unknown";
        }
        return "<t:" + (millis / 1000L) + ":F>";
    }

    private int colorForType(String type) {
        return switch (type.toUpperCase()) {
            case "BAN", "TEMPBAN", "IPBAN", "TEMPIPBAN" -> 0xE74C3C;
            case "MUTE", "TEMPMUTE" -> 0xF39C12;
            case "WARN", "TEMPWARN" -> 0xF1C40F;
            case "KICK" -> 0x3498DB;
            default -> 0x95A5A6;
        };
    }

    private String safe(String input) {
        return input == null || input.isBlank() ? "Unknown" : input;
    }

    private String code(String value) {
        return "`" + value + "`";
    }

    private String fingerprint(Punishment punishment) {
        String raw = String.join("|",
            safe(punishment.getUuid()),
            safe(punishment.getName()),
            safe(punishment.getType().name()),
            safe(punishment.getOperator()),
            safe(punishment.getReason()),
            String.valueOf(punishment.getStart()),
            String.valueOf(punishment.getEnd()),
            safe(punishment.getCalculation())
        );

        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(raw.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder(hash.length * 2);
            for (byte value : hash) {
                hex.append(String.format("%02x", value));
            }
            return hex.toString();
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is unavailable", exception);
        }
    }
}
