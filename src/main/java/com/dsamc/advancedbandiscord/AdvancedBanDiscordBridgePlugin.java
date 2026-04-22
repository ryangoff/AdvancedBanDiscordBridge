package com.dsamc.advancedbandiscord;

import com.dsamc.advancedbandiscord.data.StateStore;
import com.dsamc.advancedbandiscord.discord.DiscordWebhookClient;
import com.dsamc.advancedbandiscord.listener.AdvancedBanListener;
import com.dsamc.advancedbandiscord.service.PunishmentSyncService;
import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.java.JavaPlugin;

public final class AdvancedBanDiscordBridgePlugin extends JavaPlugin {
    private StateStore stateStore;
    private DiscordWebhookClient webhookClient;
    private PunishmentSyncService punishmentSyncService;

    @Override
    public void onEnable() {
        saveDefaultConfig();

        if (getServer().getPluginManager().getPlugin("AdvancedBan") == null) {
            getLogger().severe("AdvancedBan was not found. Disabling plugin.");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        this.stateStore = new StateStore(this);
        this.stateStore.load();
        this.webhookClient = new DiscordWebhookClient(this);
        this.punishmentSyncService = new PunishmentSyncService(this, stateStore, webhookClient);

        PluginManager pluginManager = getServer().getPluginManager();
        pluginManager.registerEvents(new AdvancedBanListener(punishmentSyncService), this);

        punishmentSyncService.startupImport();
        getLogger().info("AdvancedBanDiscordBridge enabled.");
    }

    @Override
    public void onDisable() {
        if (stateStore != null) {
            stateStore.save();
        }
    }
}
