package com.dsamc.advancedbandiscord.data;

import java.io.File;
import java.io.IOException;
import java.util.List;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

public final class StateStore {
    private final JavaPlugin plugin;
    private final File file;
    private BridgeState state = new BridgeState();

    public StateStore(JavaPlugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "state.yml");
    }

    public void load() {
        this.state = new BridgeState();
        if (!file.exists()) {
            return;
        }

        YamlConfiguration config = YamlConfiguration.loadConfiguration(file);
        List<String> sentPunishments = config.getStringList("sent-punishments");
        state.getSentPunishments().addAll(sentPunishments);
    }

    public void save() {
        YamlConfiguration config = new YamlConfiguration();
        config.set("sent-punishments", state.getSentPunishments().stream().toList());
        try {
            config.save(file);
        } catch (IOException exception) {
            plugin.getLogger().severe("Could not save state.yml: " + exception.getMessage());
        }
    }

    public synchronized boolean hasSent(String fingerprint) {
        return state.getSentPunishments().contains(fingerprint);
    }

    public synchronized void markSent(String fingerprint, int maxEntries) {
        if (state.getSentPunishments().contains(fingerprint)) {
            return;
        }

        state.getSentPunishments().add(fingerprint);
        while (state.getSentPunishments().size() > maxEntries) {
            String oldest = state.getSentPunishments().iterator().next();
            state.getSentPunishments().remove(oldest);
        }
        save();
    }
}
