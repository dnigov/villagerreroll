package com.example.villagerreroll.listener;

import com.example.villagerreroll.VillagerReroll;
import com.example.villagerreroll.util.TradeReroll;
import com.example.villagerreroll.util.MerchantAccess;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.entity.Villager;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.inventory.TradeSelectEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.MerchantInventory;
import org.bukkit.inventory.MerchantRecipe;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** A temporary, non-purchasable action row in the real merchant screen. */
public final class VillagerListener implements Listener {
    private final VillagerReroll plugin;
    private final NamespacedKey buttonKey;
    private final Set<UUID> pending = ConcurrentHashMap.newKeySet();
    private final java.util.Map<UUID, Object> sessions = new ConcurrentHashMap<>();

    public VillagerListener(VillagerReroll plugin) {
        this.plugin = plugin;
        buttonKey = new NamespacedKey(plugin, "reroll_button");
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onInteract(PlayerInteractEntityEvent event) {
        if (event.getHand() != EquipmentSlot.HAND || event.getPlayer().isSneaking()
                || !(event.getRightClicked() instanceof Villager)) return;
        Villager villager = (Villager) event.getRightClicked();
        if (!plugin.scheduler().owns(villager) || villager.isTrading()) return;
        // 1.16.5 captures the outgoing offers BEFORE InventoryOpenEvent.
        // Prepare them before vanilla handles the normal right-click.
        prepare(event.getPlayer(), villager);
        plugin.scheduler().runAtEntity(villager, () -> {
            // Also undo preparation if another plugin cancels opening the menu.
            if (!villager.isTrading()) stripButton(villager);
        });
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onOpen(InventoryOpenEvent event) {
        if (!(event.getInventory() instanceof MerchantInventory)
                || !(event.getPlayer() instanceof Player)) return;
        MerchantInventory inventory = (MerchantInventory) event.getInventory();
        Villager villager = MerchantAccess.villager(inventory);
        if (villager == null) return;
        if (!plugin.scheduler().owns(villager)) return;
        sessions.put(event.getPlayer().getUniqueId(), new Object());
        prepare((Player) event.getPlayer(), villager);
    }

    private void prepare(Player player, Villager villager) {
        // Also recover action rows saved by a crash or plugin reload.
        stripButton(villager);
        if (eligible(player, villager)) {
            List<MerchantRecipe> recipes = new ArrayList<>(villager.getRecipes());
            recipes.add(0, button());
            villager.setRecipes(recipes);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onSelect(TradeSelectEvent event) {
        int index = event.getIndex();
        if (index >= 0 && index < event.getInventory().getMerchant().getRecipeCount()
                && isButton(event.getInventory().getMerchant().getRecipe(index))) {
            event.setCancelled(true);
            request((Player) event.getWhoClicked(), event.getInventory());
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        // Folia may retire the deferred entity task instead of running it.
        pending.remove(event.getPlayer().getUniqueId());
        sessions.remove(event.getPlayer().getUniqueId());
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onClick(InventoryClickEvent event) {
        if (!(event.getInventory() instanceof MerchantInventory)) return;
        MerchantInventory inventory = (MerchantInventory) event.getInventory();
        // Defence in depth: never let the action item be purchased, shift-clicked,
        // number-key swapped or collected. Normal trades stay entirely vanilla.
        if (event.getRawSlot() == 2 && isButton(inventory.getSelectedRecipe())) {
            event.setCancelled(true);
            request((Player) event.getWhoClicked(), inventory);
        } else if (isButtonItem(event.getCurrentItem())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onClose(InventoryCloseEvent event) {
        sessions.remove(event.getPlayer().getUniqueId());
        if (!(event.getInventory() instanceof MerchantInventory)) return;
        MerchantInventory inventory = (MerchantInventory) event.getInventory();
        Villager villager = MerchantAccess.villager(inventory);
        if (villager == null) return;
        if (plugin.scheduler().owns(villager)) {
            stripButton(villager);
        } else {
            plugin.scheduler().runAtEntity(villager, () -> {
                // Do not strip a new customer's live action row.
                if (!villager.isTrading()) stripButton(villager);
            });
        }
    }

    private boolean eligible(Player player, Villager villager) {
        return player.hasPermission("villagerreroll.use") && villager.isAdult()
                && (!plugin.getConfig().getBoolean("require-profession", true)
                    || (villager.getProfession() != Villager.Profession.NONE
                        && villager.getProfession() != Villager.Profession.NITWIT));
    }

    private void request(Player player, MerchantInventory inventory) {
        Villager villager = MerchantAccess.villager(inventory);
        if (villager == null || !pending.add(player.getUniqueId())) return;
        Object session = sessions.computeIfAbsent(player.getUniqueId(), id -> new Object());
        // Inventory mutations/openMerchant must happen AFTER the inventory event.
        plugin.scheduler().runAtEntity(player, () -> {
            try {
                org.bukkit.inventory.Inventory current = player.getOpenInventory().getTopInventory();
                if (!player.isOnline() || sessions.get(player.getUniqueId()) != session
                        || !(current instanceof MerchantInventory)
                        || MerchantAccess.villager((MerchantInventory) current) != villager
                        || !plugin.scheduler().owns(villager) || !villager.isValid()
                        || !eligible(player, villager)) return;
                returnInputs(player, (MerchantInventory) current);
                long now = System.currentTimeMillis();
                long remaining = plugin.cooldowns().getOrDefault(player.getUniqueId(), 0L) - now;
                if (remaining > 0) {
                    player.sendMessage("§cWait " + ((remaining + 999) / 1000) + "s before rerolling again.");
                    return;
                }
                int cost = cost();
                ItemStack emeralds = new ItemStack(Material.EMERALD, Math.max(1, cost));
                if (cost > 0 && !player.getInventory().containsAtLeast(emeralds, cost)) {
                    player.sendMessage("§cYou need " + cost + " emerald(s) to reroll.");
                    return;
                }
                // Generate before taking payment; a failed generator must not charge.
                List<MerchantRecipe> recipes;
                try {
                    recipes = plugin.trades().generate(villager);
                } catch (TradeReroll.UnchangedTradesException e) {
                    player.sendMessage("§eNo other offers were found for this villager at its level. You have not been charged.");
                    return;
                }
                if (cost > 0) player.getInventory().removeItem(emeralds);
                // Closing returns any auto-filled ingredients before reopening.
                player.closeInventory();
                villager.setRecipes(recipes);
                long cooldown = Math.max(0, plugin.getConfig().getInt("cooldown-seconds", 0));
                if (cooldown > 0) plugin.cooldowns().put(player.getUniqueId(), now + cooldown * 1000L);
                prepare(player, villager);
                player.openMerchant(villager, false);
                if (plugin.getConfig().getBoolean("sounds", true)) {
                    player.playSound(player.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 1f, 1f);
                }
                player.sendMessage("§aVillager trades rerolled!");
            } finally {
                pending.remove(player.getUniqueId());
            }
        });
    }

    private int cost() {
        return Math.max(0, plugin.getConfig().getInt("reroll-cost", 1));
    }

    private void returnInputs(Player player, MerchantInventory inventory) {
        // Old Spigot/Paper still auto-fills the selected trade after firing the
        // event even when it is cancelled. Return those items before checking
        // the player's balance; never take payment twice or lose input items.
        for (int slot = 0; slot < 2; slot++) {
            ItemStack item = inventory.getItem(slot);
            if (item == null || item.getType() == Material.AIR) continue;
            int remaining = 0;
            for (ItemStack leftover : player.getInventory().addItem(item.clone()).values()) {
                remaining += leftover.getAmount();
            }
            ItemStack rest = remaining == 0 ? null : item.clone();
            if (rest != null) rest.setAmount(remaining);
            inventory.setItem(slot, rest);
        }
    }

    MerchantRecipe button() {
        Material material = Material.matchMaterial(plugin.getConfig().getString("button-material", "PAPER"));
        if (material == null || !material.isItem() || material == Material.AIR) material = Material.PAPER;
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(colored(plugin.getConfig().getString("button-name", "&e&lReroll Trades")));
            List<String> lore = new ArrayList<>();
            for (String line : plugin.getConfig().getStringList("button-lore")) {
                lore.add(colored(line.replace("%cost%", String.valueOf(cost()))));
            }
            meta.setLore(lore);
            meta.setCustomModelData(plugin.getConfig().getInt("button-custom-model-data", 10001));
            meta.getPersistentDataContainer().set(buttonKey, PersistentDataType.BYTE, (byte) 1);
            item.setItemMeta(meta);
        }
        // Exhausted deliberately: this is a selectable action, NEVER a real trade.
        MerchantRecipe recipe = new MerchantRecipe(item, 0, 0, false);
        recipe.addIngredient(new ItemStack(Material.EMERALD, Math.max(1, Math.min(64, cost()))));
        return recipe;
    }

    boolean isButton(MerchantRecipe recipe) {
        return recipe != null && isButtonItem(recipe.getResult());
    }

    private boolean isButtonItem(ItemStack item) {
        return item != null && item.hasItemMeta()
                && item.getItemMeta().getPersistentDataContainer().has(buttonKey, PersistentDataType.BYTE);
    }

    void stripButton(Villager villager) {
        List<MerchantRecipe> recipes = new ArrayList<>(villager.getRecipes());
        if (recipes.removeIf(this::isButton)) villager.setRecipes(recipes);
    }

    private static String colored(String text) {
        return ChatColor.translateAlternateColorCodes('&', text == null ? "" : text);
    }
}
