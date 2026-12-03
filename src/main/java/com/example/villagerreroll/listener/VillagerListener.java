package com.example.villagerreroll.listener;

import com.example.villagerreroll.VillagerReroll;
import com.example.villagerreroll.gui.RerollGui;
import org.bukkit.entity.Player;
import org.bukkit.entity.Villager;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.InventoryHolder;

public final class VillagerListener implements Listener {

    private final VillagerReroll plugin;

    public VillagerListener(VillagerReroll plugin) {
        this.plugin = plugin;
    }

    /**
     * Opens the reroll screen. Shift-right-click by default so plain
     * right-click keeps opening the normal vanilla trade screen.
     */
    @EventHandler
    public void onInteract(PlayerInteractEntityEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) {
            return;
        }
        if (!(event.getRightClicked() instanceof Villager)) {
            return;
        }

        Player player = event.getPlayer();
        if (plugin.getConfig().getBoolean("require-sneak", true) && !player.isSneaking()) {
            return;
        }
        if (!player.hasPermission("villagerreroll.use")) {
            return;
        }

        Villager villager = (Villager) event.getRightClicked();
        if (!villager.isAdult()) {
            return;
        }
        if (plugin.getConfig().getBoolean("require-profession", true)
                && (villager.getProfession() == null
                    || villager.getProfession() == Villager.Profession.NONE)) {
            player.sendMessage("§cThis villager has no profession yet.");
            return;
        }

        event.setCancelled(true);
        new RerollGui(plugin, villager, player).open();
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        InventoryHolder holder = event.getView().getTopInventory().getHolder();
        if (holder instanceof RerollGui) {
            ((RerollGui) holder).handleClick(event);
        }
    }

    @EventHandler
    public void onDrag(InventoryDragEvent event) {
        InventoryHolder holder = event.getView().getTopInventory().getHolder();
        if (holder instanceof RerollGui) {
            ((RerollGui) holder).handleDrag(event);
        }
    }
}
