package com.example.villagerreroll.util;

import com.example.villagerreroll.VillagerReroll;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Villager;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.MerchantRecipe;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.logging.Logger;

/** Uses the running server's vanilla tables, with a safe legacy fallback. */
public final class TradeReroll {
    private static final int MAX_ATTEMPTS = 8;
    private final Function<Villager, List<MerchantRecipe>> vanilla;
    private final Function<Villager, List<MerchantRecipe>> fallback;
    private final Logger logger;
    private final NamespacedKey buttonKey;
    private volatile boolean useVanilla;

    public TradeReroll(VillagerReroll plugin) {
        this(new VanillaTrades()::generate, new LegacyTrades(plugin)::generate,
                VanillaTrades.available(Bukkit.getServer().getClass()),
                plugin.getLogger(), new NamespacedKey(plugin, "reroll_button"));
    }

    TradeReroll(Function<Villager, List<MerchantRecipe>> vanilla,
                Function<Villager, List<MerchantRecipe>> fallback, boolean available,
                Logger logger, NamespacedKey buttonKey) {
        this.vanilla = vanilla;
        this.fallback = fallback;
        this.logger = logger;
        this.buttonKey = buttonKey;
        useVanilla = available;
        if (available) {
            logger.info("Trade source: server vanilla tables (profession-reset generation, levels 1..current)");
        } else {
            logger.warning("Vanilla trade generation unavailable; using legacy limited trade lists.");
        }
    }

    public void reroll(Villager villager) {
        villager.setRecipes(generate(villager));
    }

    public List<MerchantRecipe> generate(Villager villager) {
        if (!useVanilla) return fallback.apply(villager);
        List<MerchantRecipe> previous = new ArrayList<>();
        for (MerchantRecipe recipe : villager.getRecipes()) {
            ItemStack result = recipe.getResult();
            if (!result.hasItemMeta() || !result.getItemMeta().getPersistentDataContainer()
                    .has(buttonKey, PersistentDataType.BYTE)) previous.add(recipe);
        }
        try {
            for (int attempt = 0; attempt < MAX_ATTEMPTS; attempt++) {
                List<MerchantRecipe> recipes = vanilla.apply(villager);
                if (!sameOffers(previous, recipes)) return recipes;
            }
        } catch (RuntimeException | LinkageError e) {
            // VanillaTrades restores entity state before this fallback is used.
            // Warn once, then use the stable old path for the rest of this enable.
            disableVanilla(e);
            return fallback.apply(villager);
        }
        // A finite/customised table may genuinely have no other combination.
        // Do not charge for the same offers just because their order changed.
        throw new UnchangedTradesException();
    }

    private synchronized void disableVanilla(Throwable cause) {
        if (useVanilla) {
            useVanilla = false;
            logger.warning("Vanilla trade generation failed (" + cause.getClass().getSimpleName()
                    + ": " + cause.getMessage() + "); using legacy limited trade lists until restart.");
        }
    }

    static boolean sameOffers(List<MerchantRecipe> first, List<MerchantRecipe> second) {
        if (first.size() != second.size()) return false;
        List<MerchantRecipe> remaining = new ArrayList<>(second);
        for (MerchantRecipe recipe : first) {
            boolean found = false;
            for (int i = 0; i < remaining.size(); i++) {
                MerchantRecipe other = remaining.get(i);
                if (recipe.getResult().equals(other.getResult())
                        && recipe.getIngredients().equals(other.getIngredients())) {
                    remaining.remove(i);
                    found = true;
                    break;
                }
            }
            if (!found) return false;
        }
        return true;
    }

    public static final class UnchangedTradesException extends IllegalStateException {
        private static final long serialVersionUID = 1L;

        UnchangedTradesException() {
            super("No different vanilla offers found after " + MAX_ATTEMPTS + " attempts");
        }
    }
}
