package com.example.villagerreroll.util;

import org.bukkit.entity.Villager;
import org.bukkit.inventory.MerchantRecipe;
import org.junit.Test;

import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

public class VanillaTradesTest {
    private final AtomicInteger level = new AtomicInteger(4);
    private final AtomicInteger xp = new AtomicInteger(178);
    private final AtomicReference<Villager.Profession> profession = new AtomicReference<>(Villager.Profession.FARMER);
    private final AtomicReference<Villager.Type> type = new AtomicReference<>(Villager.Type.SWAMP);
    private final List<MerchantRecipe> original = Collections.singletonList(mock(MerchantRecipe.class));
    private final AtomicReference<List<MerchantRecipe>> recipes = new AtomicReference<>(original);
    private final List<Integer> generatedLevels = new ArrayList<>();

    private Villager villager(boolean resets, int failAt) {
        Villager villager = mock(Villager.class);
        when(villager.getVillagerLevel()).thenAnswer(i -> level.get());
        when(villager.getVillagerExperience()).thenAnswer(i -> xp.get());
        when(villager.getProfession()).thenAnswer(i -> profession.get());
        when(villager.getVillagerType()).thenAnswer(i -> type.get());
        doAnswer(i -> { level.set(i.getArgument(0)); xp.set(0); return null; })
                .when(villager).setVillagerLevel(anyInt());
        doAnswer(i -> { xp.set(i.getArgument(0)); return null; })
                .when(villager).setVillagerExperience(anyInt());
        doAnswer(i -> { type.set(i.getArgument(0)); return null; })
                .when(villager).setVillagerType(any());
        doAnswer(i -> {
            Villager.Profession next = i.getArgument(0);
            if (resets && profession.get() != next) recipes.set(null);
            profession.set(next);
            return null;
        }).when(villager).setProfession(any());
        doAnswer(i -> { recipes.set(new ArrayList<>(i.getArgument(0))); return null; })
                .when(villager).setRecipes(anyList());
        when(villager.getRecipes()).thenAnswer(i -> {
            if (recipes.get() == null) {
                if (level.get() == failAt) throw new UnsupportedOperationException("test server error");
                generatedLevels.add(level.get());
                recipes.set(Arrays.asList(mock(MerchantRecipe.class), mock(MerchantRecipe.class)));
            }
            return recipes.get();
        });
        return villager;
    }

    private void assertRestored(Villager villager) {
        assertEquals(4, villager.getVillagerLevel());
        assertEquals(178, villager.getVillagerExperience());
        assertEquals(Villager.Profession.FARMER, villager.getProfession());
        assertEquals(Villager.Type.SWAMP, villager.getVillagerType());
        assertEquals(original, villager.getRecipes());
    }

    @Test public void accumulatesEveryUnlockedLevelAndRestoresAllState() {
        Villager villager = villager(true, -1);
        List<MerchantRecipe> result = new VanillaTrades().generate(villager);
        assertEquals(Arrays.asList(1, 2, 3, 4), generatedLevels);
        assertEquals(8, result.size());
        assertFalse(result.contains(original.get(0)));
        assertRestored(villager);
    }

    @Test public void restoresOffersLevelExperienceProfessionAndTypeOnFailure() {
        Villager villager = villager(true, 2);
        assertThrows(UnsupportedOperationException.class, () -> new VanillaTrades().generate(villager));
        assertRestored(villager);
    }

    @Test public void detectsServerWhichDoesNotInvalidateOffers() {
        Villager villager = villager(false, -1);
        assertThrows(UnsupportedOperationException.class, () -> new VanillaTrades().generate(villager));
        assertRestored(villager);
    }

    @Test public void unsupportedImplementationFailsCapabilityProbe() {
        assertFalse(VanillaTrades.available(String.class));
    }
}
