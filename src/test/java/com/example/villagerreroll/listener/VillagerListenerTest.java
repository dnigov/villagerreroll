package com.example.villagerreroll.listener;

import com.example.villagerreroll.VillagerReroll;
import com.example.villagerreroll.util.Scheduler;
import com.example.villagerreroll.util.TradeReroll;
import org.bukkit.Material;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.entity.Villager;
import org.bukkit.event.inventory.*;
import org.bukkit.inventory.*;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.junit.Before;
import org.junit.Test;
import org.mockito.ArgumentCaptor;

import java.util.*;

import static org.junit.Assert.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

public class VillagerListenerTest {
    private VillagerReroll plugin;
    private VillagerListener listener;
    private Villager villager;
    private Player player;
    private MerchantInventory inventory;
    private YamlConfiguration config;
    private MerchantRecipe action, normal;
    private Scheduler scheduler;
    private InventoryView view;

    @Before public void setup() {
        plugin = mock(VillagerReroll.class);
        when(plugin.getName()).thenReturn("VillagerReroll");
        config = new YamlConfiguration();
        when(plugin.getConfig()).thenReturn(config);
        when(plugin.cooldowns()).thenReturn(new HashMap<>());
        scheduler = mock(Scheduler.class);
        when(plugin.scheduler()).thenReturn(scheduler);
        when(scheduler.owns(any())).thenReturn(true);
        when(plugin.trades()).thenReturn(mock(TradeReroll.class));
        villager = mock(Villager.class);
        when(villager.isAdult()).thenReturn(true);
        when(villager.isValid()).thenReturn(true);
        when(villager.getProfession()).thenReturn(Villager.Profession.LIBRARIAN);
        player = mock(Player.class);
        when(player.hasPermission("villagerreroll.use")).thenReturn(true);
        when(player.isOnline()).thenReturn(true);
        when(player.getUniqueId()).thenReturn(UUID.randomUUID());
        when(player.getInventory()).thenReturn(mock(PlayerInventory.class));
        inventory = mock(MerchantInventory.class);
        when(inventory.getMerchant()).thenReturn(villager);
        view = mock(InventoryView.class);
        when(view.getTopInventory()).thenReturn(inventory);
        when(player.getOpenInventory()).thenReturn(view);
        action = recipe(true);
        normal = recipe(false);
        java.util.concurrent.atomic.AtomicReference<List<MerchantRecipe>> current =
                new java.util.concurrent.atomic.AtomicReference<>(new ArrayList<>(Arrays.asList(action, normal)));
        when(villager.getRecipes()).thenAnswer(i -> current.get());
        doAnswer(i -> { current.set(new ArrayList<>(i.getArgument(0))); return null; })
                .when(villager).setRecipes(anyList());
        when(villager.getRecipe(0)).thenReturn(action);
        when(villager.getRecipeCount()).thenReturn(2);
        listener = spy(new VillagerListener(plugin));
        doReturn(action).when(listener).button();
    }

    private MerchantRecipe recipe(boolean marked) {
        MerchantRecipe recipe = mock(MerchantRecipe.class);
        ItemStack item = mock(ItemStack.class);
        ItemMeta meta = mock(ItemMeta.class);
        PersistentDataContainer data = mock(PersistentDataContainer.class);
        when(recipe.getResult()).thenReturn(item);
        when(item.hasItemMeta()).thenReturn(true);
        when(item.getItemMeta()).thenReturn(meta);
        when(meta.getPersistentDataContainer()).thenReturn(data);
        when(data.has(any(), eq(PersistentDataType.BYTE))).thenReturn(marked);
        return recipe;
    }

    private TradeSelectEvent select(int index) {
        TradeSelectEvent event = mock(TradeSelectEvent.class);
        when(event.getInventory()).thenReturn(inventory);
        when(event.getWhoClicked()).thenReturn(player);
        when(event.getIndex()).thenReturn(index);
        listener.onSelect(event);
        return event;
    }

    private void runPending() {
        ArgumentCaptor<Runnable> task = ArgumentCaptor.forClass(Runnable.class);
        verify(scheduler).runAtEntity(eq(player), task.capture());
        task.getValue().run();
    }

    @Test public void removesOnlyMarkedRecipesIncludingCrashLeftovers() {
        listener.stripButton(villager);
        verify(villager).setRecipes(Collections.singletonList(normal));
    }

    @Test public void normalTradesRemainVanilla() {
        when(villager.getRecipe(1)).thenReturn(normal);
        TradeSelectEvent event = select(1);
        verify(event, never()).setCancelled(anyBoolean());
        verify(scheduler, never()).runAtEntity(any(), any());
    }

    @Test public void buttonIsCancelledAndRepeatedPacketsAreDebounced() {
        verify(select(0)).setCancelled(true);
        select(0);
        verify(scheduler, times(1)).runAtEntity(eq(player), any());
    }

    @Test public void insufficientFundsDoesNotChangeTradesOrCharge() {
        select(0);
        runPending();
        verify(plugin.trades(), never()).generate(any());
        verify(player.getInventory(), never()).removeItem(any(ItemStack.class));
    }

    @Test public void paidRerollChargesExactlyConfiguredCostAndReopensMerchant() {
        config.set("reroll-cost", 7);
        config.set("cooldown-seconds", 5);
        when(player.getInventory().containsAtLeast(any(), eq(7))).thenReturn(true);
        when(plugin.trades().generate(villager)).thenReturn(Collections.singletonList(normal));
        select(0);
        runPending();
        ArgumentCaptor<ItemStack> payment = ArgumentCaptor.forClass(ItemStack.class);
        verify(player.getInventory()).removeItem(payment.capture());
        assertEquals(Material.EMERALD, payment.getValue().getType());
        assertEquals(7, payment.getValue().getAmount());
        verify(villager).setRecipes(Collections.singletonList(normal));
        verify(player).closeInventory();
        verify(player).openMerchant(villager, false);
        assertTrue(plugin.cooldowns().get(player.getUniqueId()) > System.currentTimeMillis());
    }

    @Test public void freeRerollDoesNotRemoveItems() {
        config.set("reroll-cost", 0);
        select(0);
        runPending();
        verify(plugin.trades()).generate(villager);
        verify(player.getInventory(), never()).removeItem(any(ItemStack.class));
    }

    @Test public void permissionAndClosedWindowAreRecheckedBeforeCharging() {
        select(0);
        when(player.hasPermission(anyString())).thenReturn(false);
        runPending();
        verify(plugin.trades(), never()).generate(any());
    }

    @Test public void closedWindowDoesNotCharge() {
        select(0);
        when(view.getTopInventory()).thenReturn(mock(Inventory.class));
        runPending();
        verify(plugin.trades(), never()).generate(any());
    }

    @Test public void cooldownDoesNotCharge() {
        plugin.cooldowns().put(player.getUniqueId(), System.currentTimeMillis() + 10000);
        select(0);
        runPending();
        verify(plugin.trades(), never()).generate(any());
    }

    @Test public void otherFoliaRegionIsNotAccessed() {
        select(0);
        when(scheduler.owns(villager)).thenReturn(false);
        runPending();
        verify(plugin.trades(), never()).generate(any());
    }

    @Test public void closeStripsActionWithoutDiscardingNormalOffers() {
        InventoryCloseEvent event = mock(InventoryCloseEvent.class);
        when(event.getInventory()).thenReturn(inventory);
        when(event.getPlayer()).thenReturn(player);
        listener.onClose(event);
        verify(villager).setRecipes(Collections.singletonList(normal));
    }

    @Test public void outputShiftClickIsCancelled() {
        InventoryClickEvent event = mock(InventoryClickEvent.class);
        when(event.getInventory()).thenReturn(inventory);
        when(event.getWhoClicked()).thenReturn(player);
        when(event.getRawSlot()).thenReturn(2);
        when(inventory.getSelectedRecipe()).thenReturn(action);
        listener.onClick(event);
        verify(event).setCancelled(true);
    }

    @Test public void quitClearsRetiredTaskDebounce() {
        select(0);
        org.bukkit.event.player.PlayerQuitEvent event = mock(org.bukkit.event.player.PlayerQuitEvent.class);
        when(event.getPlayer()).thenReturn(player);
        listener.onQuit(event);
        select(0);
        verify(scheduler, times(2)).runAtEntity(eq(player), any());
    }

    @Test public void invalidSelectionIsIgnored() {
        select(-1);
        select(999);
        verify(scheduler, never()).runAtEntity(any(), any());
    }

    @Test public void identicalVanillaOffersAreNotChargedAndDoNotStartCooldown() {
        when(player.getInventory().containsAtLeast(any(), eq(1))).thenReturn(true);
        when(plugin.trades().generate(villager))
                .thenThrow(com.example.villagerreroll.util.TradeReroll.UnchangedTradesException.class);
        select(0);
        runPending();
        verify(player.getInventory(), never()).removeItem(any(ItemStack.class));
        verify(player, never()).closeInventory();
        assertTrue(plugin.cooldowns().isEmpty());
        verify(player).sendMessage(contains("not been charged"));
    }

    private org.bukkit.event.player.PlayerInteractEntityEvent interaction() {
        org.bukkit.event.player.PlayerInteractEntityEvent event =
                mock(org.bukkit.event.player.PlayerInteractEntityEvent.class);
        when(event.getPlayer()).thenReturn(player);
        when(event.getRightClicked()).thenReturn(villager);
        when(event.getHand()).thenReturn(EquipmentSlot.HAND);
        return event;
    }

    @Test public void normalRightClickPreparesRowBeforeVanillaCapturesOffersAndCleansCancelledOpen() {
        org.bukkit.event.player.PlayerInteractEntityEvent event = interaction();
        listener.onInteract(event);
        assertEquals(Arrays.asList(action, normal), villager.getRecipes());
        verify(event, never()).setCancelled(anyBoolean());
        ArgumentCaptor<Runnable> cleanup = ArgumentCaptor.forClass(Runnable.class);
        verify(scheduler).runAtEntity(eq(villager), cleanup.capture());
        cleanup.getValue().run();
        assertEquals(Collections.singletonList(normal), villager.getRecipes());
    }

    @Test public void deferredPreparationCleanupPreservesAnOpenMerchantRow() {
        listener.onInteract(interaction());
        when(villager.isTrading()).thenReturn(true);
        ArgumentCaptor<Runnable> cleanup = ArgumentCaptor.forClass(Runnable.class);
        verify(scheduler).runAtEntity(eq(villager), cleanup.capture());
        cleanup.getValue().run();
        assertEquals(Arrays.asList(action, normal), villager.getRecipes());
    }

    @Test public void offhandDoesNotPrepareOrCancelVanillaInteraction() {
        org.bukkit.event.player.PlayerInteractEntityEvent event = interaction();
        when(event.getHand()).thenReturn(EquipmentSlot.OFF_HAND);
        listener.onInteract(event);
        verify(scheduler, never()).runAtEntity(any(), any());
        verify(event, never()).setCancelled(anyBoolean());
    }

    @Test public void anotherCustomersMerchantIsNotMutated() {
        when(villager.isTrading()).thenReturn(true);
        listener.onInteract(interaction());
        verify(villager, never()).setRecipes(anyList());
    }

    @Test public void oldServerInventoryWrappersCanDifferForTheSameOpenMerchant() {
        config.set("reroll-cost", 0);
        select(0);
        MerchantInventory otherWrapper = mock(MerchantInventory.class);
        when(otherWrapper.getMerchant()).thenReturn(villager);
        when(view.getTopInventory()).thenReturn(otherWrapper);
        runPending();
        verify(plugin.trades()).generate(villager);
    }

    @Test public void closeAndReopenSameVillagerInvalidatesQueuedOldClick() {
        select(0);
        InventoryCloseEvent close = mock(InventoryCloseEvent.class);
        when(close.getPlayer()).thenReturn(player);
        when(close.getInventory()).thenReturn(inventory);
        listener.onClose(close);
        InventoryOpenEvent open = mock(InventoryOpenEvent.class);
        when(open.getPlayer()).thenReturn(player);
        when(open.getInventory()).thenReturn(inventory);
        listener.onOpen(open);
        runPending();
        verify(plugin.trades(), never()).generate(any());
    }

    @Test public void legacyAutoFilledEmeraldsAreReturnedBeforePayment() {
        ItemStack autoFilled = new ItemStack(Material.EMERALD, 8);
        when(inventory.getItem(0)).thenReturn(autoFilled);
        java.util.concurrent.atomic.AtomicBoolean returned = new java.util.concurrent.atomic.AtomicBoolean();
        when(player.getInventory().addItem(any(ItemStack.class))).thenAnswer(i -> {
            returned.set(true);
            return new HashMap<Integer, ItemStack>();
        });
        when(player.getInventory().containsAtLeast(any(), eq(1))).thenAnswer(i -> returned.get());
        select(0);
        runPending();
        assertTrue(returned.get());
        verify(inventory).setItem(0, null);
        verify(player.getInventory()).removeItem(any(ItemStack.class));
        verify(plugin.trades()).generate(villager);
    }
}
