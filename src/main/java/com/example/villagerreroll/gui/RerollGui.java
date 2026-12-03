package com.example.villagerreroll.gui;

import com.example.villagerreroll.VillagerReroll;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.entity.Villager;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.MerchantRecipe;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Custom villager GUI: shows the current offers plus a real, clickable
 * reroll button (skinned by the resource pack through CustomModelData).
 *
 * The vanilla merchant screen has no free slot outside the trade list, which
 * is why this screen exists at all.
 */
public final class RerollGui implements InventoryHolder {

    private static final int SIZE = 54;
    private static final int INFO_SLOT = 4;
    private static final int FIRST_TRADE_SLOT = 9;
    private static final int LAST_TRADE_SLOT = 44;
    private static final int REROLL_SLOT_DEFAULT = 49;
    private static final int FILLER_MODEL = 10000;

    private final VillagerReroll plugin;
    private final Villager villager;
    private final Player player;
    private final Map<Integer, Integer> slotToRecipe = new HashMap<>();

    private Inventory inventory;
    private List<MerchantRecipe> recipes = new ArrayList<>();

    public RerollGui(VillagerReroll plugin, Villager villager, Player player) {
        this.plugin = plugin;
        this.villager = villager;
        this.player = player;
    }

    public Villager villager() {
        return villager;
    }

    public void open() {
        // Reads villager state on its owning thread, then opens on the player's.
        plugin.scheduler().runAtEntity(villager, () -> {
            recipes = new ArrayList<>(villager.getRecipes());
            plugin.scheduler().runAtEntity(player, () -> {
                inventory = Bukkit.createInventory(this, SIZE, colored(plugin.getConfig()
                        .getString("gui.title", "&8Villager Trades")));
                render();
                player.openInventory(inventory);
            });
        });
    }

    /** Re-renders the open screen after a reroll. */
    public void refresh() {
        plugin.scheduler().runAtEntity(villager, () -> {
            recipes = new ArrayList<>(villager.getRecipes());
            plugin.scheduler().runAtEntity(player, this::render);
        });
    }

    private void render() {
        if (inventory == null) {
            return;
        }
        slotToRecipe.clear();

        ItemStack filler = filler();
        for (int i = 0; i < SIZE; i++) {
            inventory.setItem(i, filler);
        }

        inventory.setItem(INFO_SLOT, villagerInfo());

        int slot = FIRST_TRADE_SLOT;
        for (int i = 0; i < recipes.size() && slot <= LAST_TRADE_SLOT; i++, slot++) {
            inventory.setItem(slot, tradeIcon(recipes.get(i)));
            slotToRecipe.put(slot, i);
        }

        inventory.setItem(rerollSlot(), rerollButton());
    }

    private int rerollSlot() {
        int configured = plugin.getConfig().getInt("gui.reroll-slot", REROLL_SLOT_DEFAULT);
        return Math.max(0, Math.min(SIZE - 1, configured));
    }

    private int cost() {
        return Math.max(0, plugin.getConfig().getInt("reroll-cost", 1));
    }

    // ---- click handling ----------------------------------------------------

    /** @return true if the click was ours and must be cancelled. */
    public boolean handleClick(InventoryClickEvent event) {
        if (inventory == null || event.getView().getTopInventory() != inventory) {
            return false;
        }
        // Block every click, including shift-clicks from the player inventory.
        event.setCancelled(true);

        if (event.getClickedInventory() != inventory) {
            return true;
        }

        int slot = event.getRawSlot();
        if (slot == rerollSlot()) {
            reroll();
        } else if (slotToRecipe.containsKey(slot)) {
            openVanillaTrades();
        }
        return true;
    }

    public boolean handleDrag(org.bukkit.event.inventory.InventoryDragEvent event) {
        if (inventory == null || event.getView().getTopInventory() != inventory) {
            return false;
        }
        event.setCancelled(true);
        return true;
    }

    private void reroll() {
        if (!player.hasPermission("villagerreroll.use")) {
            player.sendMessage(colored("&cYou don't have permission to reroll trades."));
            return;
        }

        long now = System.currentTimeMillis();
        long remaining = plugin.cooldowns().getOrDefault(player.getUniqueId(), 0L) - now;
        if (remaining > 0) {
            player.sendMessage(colored("&cWait &e" + ((remaining + 999) / 1000) + "s&c before rerolling again."));
            return;
        }

        int cost = cost();
        if (cost > 0) {
            ItemStack emeralds = new ItemStack(Material.EMERALD, cost);
            if (!player.getInventory().containsAtLeast(emeralds, cost)) {
                player.sendMessage(colored("&cYou need &a" + cost + " emerald(s)&c to reroll."));
                return;
            }
            player.getInventory().removeItem(emeralds);
        }

        int cooldown = plugin.getConfig().getInt("cooldown-seconds", 0);
        if (cooldown > 0) {
            plugin.cooldowns().put(player.getUniqueId(), now + cooldown * 1000L);
        }

        plugin.scheduler().runAtEntity(villager, () -> {
            plugin.trades().reroll(villager);
            refresh();
        });

        if (plugin.getConfig().getBoolean("sounds", true)) {
            player.playSound(player.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 1f, 1f);
        }
        player.sendMessage(colored("&aVillager trades rerolled!"));
    }

    private void openVanillaTrades() {
        player.closeInventory();
        player.openMerchant(villager, true);
    }

    // ---- item builders -----------------------------------------------------

    private ItemStack rerollButton() {
        Material material = Material.matchMaterial(
                plugin.getConfig().getString("button-material", "PAPER"));
        if (material == null) {
            material = Material.PAPER;
        }
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(colored(plugin.getConfig()
                    .getString("button-name", "&e&lReroll Trades")));
            List<String> lore = new ArrayList<>();
            for (String line : plugin.getConfig().getStringList("button-lore")) {
                lore.add(colored(line.replace("%cost%", String.valueOf(cost()))));
            }
            if (lore.isEmpty()) {
                lore.add(colored("&7Click to reroll villager trades"));
                lore.add(colored("&7Cost: &a" + cost() + " Emerald(s)"));
            }
            meta.setLore(lore);
            setModelData(meta, plugin.getConfig().getInt("button-custom-model-data", 10001));
            item.setItemMeta(meta);
        }
        return item;
    }

    private ItemStack filler() {
        ItemStack item = new ItemStack(Material.GRAY_STAINED_GLASS_PANE);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(" ");
            setModelData(meta, FILLER_MODEL);
            item.setItemMeta(meta);
        }
        return item;
    }

    private ItemStack villagerInfo() {
        ItemStack item = new ItemStack(Material.EMERALD);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            String profession = villager.getProfession() == null
                    ? "None" : prettify(villager.getProfession().name());
            meta.setDisplayName(colored("&e" + profession + " &7- &aLevel " + villager.getVillagerLevel()));
            List<String> lore = new ArrayList<>();
            lore.add(colored("&7Experience: &f" + villager.getVillagerExperience() + " XP"));
            lore.add(colored("&7Trades: &f" + recipes.size()));
            lore.add("");
            lore.add(colored("&8Click a trade to open it"));
            meta.setLore(lore);
            item.setItemMeta(meta);
        }
        return item;
    }

    private ItemStack tradeIcon(MerchantRecipe recipe) {
        ItemStack item = recipe.getResult().clone();
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            List<String> lore = meta.hasLore() && meta.getLore() != null
                    ? new ArrayList<>(meta.getLore()) : new ArrayList<>();
            lore.add("");
            for (ItemStack ingredient : recipe.getIngredients()) {
                if (ingredient != null && ingredient.getType() != Material.AIR) {
                    lore.add(colored("&7Cost: &f" + ingredient.getAmount() + "x "
                            + prettify(ingredient.getType().name())));
                }
            }
            lore.add(colored("&7Uses: &f" + recipe.getUses() + "/" + recipe.getMaxUses()));
            lore.add(colored("&8Click to trade"));
            meta.setLore(lore);
            item.setItemMeta(meta);
        }
        return item;
    }

    private static void setModelData(ItemMeta meta, int data) {
        try {
            meta.getClass().getMethod("setCustomModelData", Integer.class).invoke(meta, data);
        } catch (ReflectiveOperationException ignored) {
            // Older API or an implementation without CustomModelData support.
        }
    }

    private static String prettify(String enumName) {
        String lower = enumName.toLowerCase().replace('_', ' ');
        StringBuilder out = new StringBuilder(lower.length());
        for (String word : lower.split(" ")) {
            if (word.isEmpty()) {
                continue;
            }
            if (out.length() > 0) {
                out.append(' ');
            }
            out.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
        }
        return out.toString();
    }

    private static String colored(String text) {
        return ChatColor.translateAlternateColorCodes('&', text == null ? "" : text);
    }
}
