package com.example.villagerreroll.listener;

import com.example.villagerreroll.VillagerReroll;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;

/** Optionally sends the bundled resource pack so the button gets its texture. */
public final class ResourcePackListener implements Listener {

    private final VillagerReroll plugin;

    public ResourcePackListener(VillagerReroll plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        if (!plugin.getConfig().getBoolean("resource-pack.enabled", false)) {
            return;
        }
        String url = plugin.getConfig().getString("resource-pack.url", "");
        if (url == null || url.trim().isEmpty()) {
            return;
        }

        Player player = event.getPlayer();
        player.setResourcePack(url.trim(), sha1(plugin.getConfig().getString("resource-pack.sha1", "")));
    }

    private static byte[] sha1(String hex) {
        if (hex == null) {
            return new byte[0];
        }
        String clean = hex.replaceAll("[^0-9a-fA-F]", "");
        if (clean.length() != 40) {
            return new byte[0];
        }
        byte[] out = new byte[20];
        for (int i = 0; i < 20; i++) {
            out[i] = (byte) Integer.parseInt(clean.substring(i * 2, i * 2 + 2), 16);
        }
        return out;
    }
}
