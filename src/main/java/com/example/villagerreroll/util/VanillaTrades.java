package com.example.villagerreroll.util;

import org.bukkit.entity.Villager;
import org.bukkit.inventory.MerchantRecipe;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Requests fresh offers from the server itself using the 1.16.5 Bukkit API.
 * CraftBukkit invalidates vanilla offers when the profession changes. Each
 * lazy recipes read generates ONLY that level, so collect levels 1..current.
 */
final class VanillaTrades {
    static boolean available(Class<?> serverClass) {
        try {
            Class<?> implementation = Class.forName(serverClass.getPackage().getName() + ".entity.CraftVillager");
            return Villager.class.isAssignableFrom(implementation)
                    && implementation.getMethod("setProfession", Villager.Profession.class) != null
                    && implementation.getMethod("getRecipes") != null;
        } catch (ReflectiveOperationException | LinkageError e) {
            return false;
        }
    }

    List<MerchantRecipe> generate(Villager villager) {
        Villager.Profession profession = villager.getProfession();
        if (profession == null || profession == Villager.Profession.NONE
                || profession == Villager.Profession.NITWIT) {
            throw new UnsupportedOperationException("This profession has no vanilla trades");
        }
        int level = villager.getVillagerLevel();
        int experience = villager.getVillagerExperience();
        Villager.Type type = villager.getVillagerType();
        List<MerchantRecipe> previous = new ArrayList<>(villager.getRecipes());
        List<MerchantRecipe> generated = new ArrayList<>();
        try {
            for (int current = 1; current <= level; current++) {
                // The empty sentinel also detects implementations which do not
                // invalidate offers on a profession change: never silently reuse.
                villager.setRecipes(Collections.emptyList());
                villager.setProfession(Villager.Profession.NONE);
                villager.setVillagerLevel(current);
                villager.setProfession(profession);
                List<MerchantRecipe> offers = new ArrayList<>(villager.getRecipes());
                if (offers.isEmpty()) {
                    throw new UnsupportedOperationException("Server did not regenerate level " + current + " offers");
                }
                generated.addAll(offers);
            }
            return generated;
        } finally {
            // Generation is a transaction. The caller decides when to charge and
            // replace offers; exceptions must leave the live merchant unchanged.
            villager.setProfession(profession);
            villager.setVillagerType(type);
            villager.setVillagerLevel(level);
            villager.setVillagerExperience(experience);
            villager.setRecipes(previous);
        }
    }
}
