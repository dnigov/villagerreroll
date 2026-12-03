package com.example.villagerreroll.util;

import org.bukkit.entity.Villager;
import org.bukkit.inventory.Merchant;
import org.bukkit.inventory.MerchantInventory;

/** Older CraftBukkit returns CraftMerchant, not the villager, from this API. */
public final class MerchantAccess {
    private MerchantAccess() {}

    public static Villager villager(MerchantInventory inventory) {
        Merchant merchant = inventory.getMerchant();
        if (merchant instanceof Villager) return (Villager) merchant;
        if (merchant == null) return null;
        try {
            // Public implementation methods, without any versioned NMS names.
            Object handle = merchant.getClass().getMethod("getMerchant").invoke(merchant);
            Object entity = handle.getClass().getMethod("getBukkitEntity").invoke(handle);
            return entity instanceof Villager ? (Villager) entity : null;
        } catch (ReflectiveOperationException | LinkageError | RuntimeException e) {
            return null;
        }
    }
}
