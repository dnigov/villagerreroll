package com.example.villagerreroll.util;

import org.bukkit.NamespacedKey;
import org.bukkit.entity.Villager;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.MerchantRecipe;
import org.junit.Test;

import java.util.*;
import java.util.function.Function;
import java.util.logging.Logger;

import static org.junit.Assert.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

public class TradeRerollTest {
    @SuppressWarnings("unchecked")
    private final Function<Villager, List<MerchantRecipe>> vanilla = mock(Function.class);
    @SuppressWarnings("unchecked")
    private final Function<Villager, List<MerchantRecipe>> fallback = mock(Function.class);
    private final Logger logger = mock(Logger.class);
    private final Villager villager = mock(Villager.class);

    private MerchantRecipe recipe() {
        MerchantRecipe recipe = mock(MerchantRecipe.class);
        when(recipe.getResult()).thenReturn(mock(ItemStack.class));
        when(recipe.getIngredients()).thenReturn(Collections.singletonList(mock(ItemStack.class)));
        return recipe;
    }

    private TradeReroll source(boolean available) {
        return new TradeReroll(vanilla, fallback, available, logger,
                NamespacedKey.minecraft("test_button"));
    }

    @Test public void prefersVanillaWhenAvailable() {
        List<MerchantRecipe> generated = Collections.singletonList(recipe());
        when(vanilla.apply(villager)).thenReturn(generated);
        assertSame(generated, source(true).generate(villager));
        verifyNoInteractions(fallback);
    }

    @Test public void unavailablePathWarnsAtEnableAndUsesLegacy() {
        List<MerchantRecipe> generated = Collections.singletonList(recipe());
        when(fallback.apply(villager)).thenReturn(generated);
        TradeReroll source = source(false);
        assertSame(generated, source.generate(villager));
        verify(logger).warning(contains("unavailable"));
        verifyNoInteractions(vanilla);
    }

    @Test public void runtimeFailureFallsBackOnceAndDisablesFailingPath() {
        when(vanilla.apply(villager)).thenThrow(new UnsupportedOperationException("test"));
        TradeReroll source = source(true);
        source.generate(villager);
        source.generate(villager);
        verify(vanilla, times(1)).apply(villager);
        verify(fallback, times(2)).apply(villager);
        verify(logger, times(1)).warning(contains("failed"));
    }

    @Test public void identicalOffersAreRetriedIgnoringRowOrder() {
        MerchantRecipe first = recipe(), second = recipe(), different = recipe();
        List<MerchantRecipe> original = Arrays.asList(first, second);
        List<MerchantRecipe> changed = Arrays.asList(first, different);
        when(villager.getRecipes()).thenReturn(original);
        when(vanilla.apply(villager)).thenReturn(Arrays.asList(second, first), original, changed);
        assertSame(changed, source(true).generate(villager));
        verify(vanilla, times(3)).apply(villager);
    }

    @Test public void noDifferentOffersFailsWithoutUsingNonVanillaFallback() {
        MerchantRecipe original = recipe();
        when(villager.getRecipes()).thenReturn(Collections.singletonList(original));
        when(vanilla.apply(villager)).thenReturn(Collections.singletonList(original));
        assertThrows(TradeReroll.UnchangedTradesException.class, () -> source(true).generate(villager));
        verify(vanilla, times(8)).apply(villager);
        verifyNoInteractions(fallback);
    }

    @Test public void temporaryButtonDoesNotMakeAnIdenticalSetLookDifferent() {
        MerchantRecipe button = recipe(), original = recipe();
        ItemStack result = button.getResult();
        org.bukkit.inventory.meta.ItemMeta meta = mock(org.bukkit.inventory.meta.ItemMeta.class);
        org.bukkit.persistence.PersistentDataContainer data = mock(org.bukkit.persistence.PersistentDataContainer.class);
        when(result.hasItemMeta()).thenReturn(true);
        when(result.getItemMeta()).thenReturn(meta);
        when(meta.getPersistentDataContainer()).thenReturn(data);
        when(data.has(any(), eq(org.bukkit.persistence.PersistentDataType.BYTE))).thenReturn(true);
        when(villager.getRecipes()).thenReturn(Arrays.asList(button, original));
        when(vanilla.apply(villager)).thenReturn(Collections.singletonList(original));
        assertThrows(TradeReroll.UnchangedTradesException.class, () -> source(true).generate(villager));
        verify(vanilla, times(8)).apply(villager);
    }
}
