package com.dsamc.advancedbandiscord.listener;

import com.dsamc.advancedbandiscord.service.PunishmentSyncService;
import me.leoko.advancedban.bukkit.event.PunishmentEvent;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

public final class AdvancedBanListener implements Listener {
    private final PunishmentSyncService punishmentSyncService;

    public AdvancedBanListener(PunishmentSyncService punishmentSyncService) {
        this.punishmentSyncService = punishmentSyncService;
    }

    @EventHandler
    public void onPunishment(PunishmentEvent event) {
        punishmentSyncService.queuePunishment(event.getPunishment(), false);
    }
}
