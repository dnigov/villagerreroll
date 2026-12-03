package com.example.villagerreroll.util;

import com.example.villagerreroll.VillagerReroll;
import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Villager;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.MerchantRecipe;
import org.bukkit.inventory.meta.EnchantmentStorageMeta;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Generates a fresh set of vanilla-style trades for a villager.
 * No fake "button trade" is added here - the reroll lives in the GUI.
 */
public final class TradeReroll {

    private final VillagerReroll plugin;
    private final Random random = new Random();

    public TradeReroll(VillagerReroll plugin) {
        this.plugin = plugin;
    }

    public void reroll(Villager villager) {
        villager.setRecipes(generate(villager));
    }

    public List<MerchantRecipe> generate(Villager villager) {
        int level = villager.getVillagerLevel();
        Villager.Profession profession = villager.getProfession();
        List<MerchantRecipe> recipes = new ArrayList<>();

        switch (profession == null ? Villager.Profession.NONE : profession) {
            case LIBRARIAN:    librarian(recipes, level); break;
            case FARMER:       farmer(recipes, level); break;
            case BUTCHER:      butcher(recipes, level); break;
            case CLERIC:       cleric(recipes, level); break;
            case FLETCHER:     fletcher(recipes, level); break;
            case LEATHERWORKER: leatherworker(recipes, level); break;
            case MASON:        mason(recipes, level); break;
            case SHEPHERD:     shepherd(recipes, level); break;
            case TOOLSMITH:
            case WEAPONSMITH:
            case ARMORER:      smith(recipes, profession, level); break;
            case CARTOGRAPHER: cartographer(recipes, level); break;
            default:           generic(recipes, level); break;
        }

        // Vanilla always keeps at least two offers.
        if (recipes.isEmpty()) {
            recipes.add(buy(Material.WHEAT, 20, 1));
            recipes.add(sell(Material.BREAD, 1, 6));
        }
        return recipes;
    }

    // ---- professions -------------------------------------------------------

    private void librarian(List<MerchantRecipe> out, int level) {
        out.add(buy(Material.PAPER, 24, 1));
        out.add(buy(Material.BOOK, 4 - Math.min(3, level / 2), 1));
        out.add(book(level));
        if (level >= 2) out.add(book(level));
        if (level >= 4) out.add(buy(Material.INK_SAC, 5, 1));
        if (level >= 5) out.add(sell(Material.LANTERN, 1, 1));
    }

    private void farmer(List<MerchantRecipe> out, int level) {
        out.add(buy(Material.WHEAT, 20, 1));
        out.add(buy(Material.POTATO, 26, 1));
        out.add(buy(Material.CARROT, 22, 1));
        if (level >= 2) out.add(buy(Material.BEETROOT, 15, 1));
        if (level >= 2) out.add(sell(Material.BREAD, 3, 6));
        if (level >= 3) out.add(sell(Material.PUMPKIN_PIE, 1, 4));
        if (level >= 4) out.add(buy(Material.PUMPKIN, 6, 1));
    }

    private void butcher(List<MerchantRecipe> out, int level) {
        out.add(buy(Material.CHICKEN, 14, 1));
        out.add(buy(Material.PORKCHOP, 7, 1));
        if (level >= 2) out.add(buy(Material.COAL, 15, 1));
        if (level >= 2) out.add(sell(Material.COOKED_PORKCHOP, 1, 5));
        if (level >= 3) out.add(sell(Material.COOKED_CHICKEN, 1, 8));
        if (level >= 4) out.add(sell(Material.COOKED_MUTTON, 1, 7));
    }

    private void cleric(List<MerchantRecipe> out, int level) {
        out.add(buy(Material.ROTTEN_FLESH, 32, 1));
        out.add(buy(Material.GOLD_INGOT, 3, 1));
        if (level >= 2) out.add(sell(Material.REDSTONE, 1, 4));
        if (level >= 3) out.add(buy(Material.RABBIT_FOOT, 2, 1));
        if (level >= 3) out.add(sell(Material.LAPIS_LAZULI, 1, 4));
        if (level >= 4) out.add(sell(Material.ENDER_PEARL, 5, 1));
        if (level >= 5) out.add(sell(Material.GLOWSTONE, 4, 1));
    }

    private void fletcher(List<MerchantRecipe> out, int level) {
        out.add(buy(Material.STICK, 32, 1));
        out.add(buy(Material.FLINT, 26, 1));
        if (level >= 2) out.add(sell(Material.BOW, 2, 1));
        if (level >= 2) out.add(sell(Material.ARROW, 1, 16));
        if (level >= 4) out.add(sell(Material.CROSSBOW, 3, 1));
    }

    private void leatherworker(List<MerchantRecipe> out, int level) {
        out.add(buy(Material.LEATHER, 6, 1));
        out.add(buy(Material.FLINT, 26, 1));
        if (level >= 2) out.add(sell(Material.LEATHER_LEGGINGS, 3, 1));
        if (level >= 4) out.add(sell(Material.LEATHER_CHESTPLATE, 7, 1));
        if (level >= 5) out.add(sell(Material.SADDLE, 6, 1));
    }

    private void mason(List<MerchantRecipe> out, int level) {
        out.add(buy(Material.CLAY_BALL, 10, 1));
        out.add(sell(Material.BRICK, 1, 10));
        if (level >= 2) out.add(sell(Material.CHISELED_STONE_BRICKS, 1, 4));
        if (level >= 3) out.add(sell(Material.QUARTZ_BLOCK, 1, 1));
        if (level >= 4) out.add(sell(Material.QUARTZ_PILLAR, 1, 1));
    }

    private void shepherd(List<MerchantRecipe> out, int level) {
        out.add(buy(Material.WHITE_WOOL, 18, 1));
        out.add(buy(Material.BLACK_DYE, 12, 1));
        if (level >= 2) out.add(sell(Material.SHEARS, 2, 1));
        if (level >= 3) out.add(sell(Material.WHITE_CARPET, 1, 4));
        if (level >= 4) out.add(sell(Material.PAINTING, 2, 1));
    }

    private void smith(List<MerchantRecipe> out, Villager.Profession profession, int level) {
        out.add(buy(Material.COAL, 15, 1));
        out.add(buy(Material.IRON_INGOT, 4, 1));
        if (level >= 3) out.add(sell(Material.IRON_INGOT, 4, 1));
        if (level >= 4) out.add(sell(Material.LAVA_BUCKET, 4, 1));

        Material tool;
        switch (profession) {
            case ARMORER:     tool = Material.IRON_CHESTPLATE; break;
            case WEAPONSMITH: tool = Material.IRON_SWORD; break;
            default:          tool = Material.IRON_PICKAXE; break;
        }
        out.add(sell(tool, 3 + Math.max(0, level - 2), 1));
    }

    private void cartographer(List<MerchantRecipe> out, int level) {
        out.add(buy(Material.PAPER, 24, 1));
        out.add(sell(Material.MAP, 7, 1));
        if (level >= 2) out.add(sell(Material.COMPASS, 2, 1));
        if (level >= 3) out.add(sell(Material.ITEM_FRAME, 3, 1));
    }

    private void generic(List<MerchantRecipe> out, int level) {
        out.add(buy(Material.WHEAT, 20, 1));
        out.add(sell(Material.BREAD, 1, 6));
        if (level >= 2) out.add(buy(Material.COAL, 16, 1));
    }

    // ---- helpers -----------------------------------------------------------

    /** Player sells {@code amount} of {@code item} for {@code emeralds}. */
    private MerchantRecipe buy(Material item, int amount, int emeralds) {
        MerchantRecipe recipe = new MerchantRecipe(
                new ItemStack(Material.EMERALD, Math.max(1, emeralds)), 0, 12, true);
        recipe.addIngredient(new ItemStack(item, Math.max(1, amount)));
        return recipe;
    }

    /** Player buys {@code result} for {@code emeralds}. */
    private MerchantRecipe sell(Material result, int emeralds, int amount) {
        MerchantRecipe recipe = new MerchantRecipe(
                new ItemStack(result, Math.max(1, amount)), 0, 12, true);
        recipe.addIngredient(new ItemStack(Material.EMERALD, Math.max(1, emeralds)));
        return recipe;
    }

    private MerchantRecipe book(int level) {
        Enchantment enchant = randomEnchantment();
        int enchantLevel = 1 + random.nextInt(Math.max(1, Math.min(enchant.getMaxLevel(), 1 + level / 2)));

        ItemStack book = new ItemStack(Material.ENCHANTED_BOOK);
        EnchantmentStorageMeta meta = (EnchantmentStorageMeta) book.getItemMeta();
        meta.addStoredEnchant(enchant, enchantLevel, true);
        book.setItemMeta(meta);

        int price = 2 + enchantLevel * 3 + random.nextInt(5);
        MerchantRecipe recipe = new MerchantRecipe(book, 0, 12, true);
        recipe.addIngredient(new ItemStack(Material.EMERALD, Math.min(64, price)));
        recipe.addIngredient(new ItemStack(Material.BOOK, 1));
        return recipe;
    }

    /** Weighted pick: common enchants appear often, treasure enchants rarely. */
    private Enchantment randomEnchantment() {
        String[] common = {
                "protection", "sharpness", "efficiency", "unbreaking", "fortune",
                "silk_touch", "looting", "aqua_affinity", "respiration",
                "feather_falling", "depth_strider", "power", "punch", "flame"
        };
        String[] rare = { "mending", "infinity", "frost_walker", "swift_sneak" };
        String[] pool = random.nextInt(100) < 12 ? rare : common;
        return enchantment(pool[random.nextInt(pool.length)]);
    }

    /**
     * Resolve by registry key rather than a compile-time constant, so the same
     * jar keeps working after Mojang renamed the Enchantment fields.
     */
    private Enchantment enchantment(String key) {
        Enchantment enchantment = Enchantment.getByKey(org.bukkit.NamespacedKey.minecraft(key));
        if (enchantment == null) {
            // Extremely old/new servers: skip unknown enchants gracefully.
            enchantment = Enchantment.getByKey(org.bukkit.NamespacedKey.minecraft("unbreaking"));
        }
        return enchantment;
    }
}
