package com.example.villagerreroll.util;

import org.bukkit.entity.Villager;
import org.bukkit.inventory.Merchant;
import org.bukkit.inventory.MerchantInventory;
import org.junit.Test;
import static org.junit.Assert.*;
import static org.mockito.Mockito.*;

public class MerchantAccessTest {
    public interface LegacyMerchant extends Merchant { Object getMerchant(); }
    public static class LegacyHandle {
        private final Villager villager;
        LegacyHandle(Villager villager) { this.villager = villager; }
        public Villager getBukkitEntity() { return villager; }
    }

    @Test public void modernMerchantIsTheEntity() {
        Villager villager = mock(Villager.class);
        MerchantInventory inventory = mock(MerchantInventory.class);
        when(inventory.getMerchant()).thenReturn(villager);
        assertSame(villager, MerchantAccess.villager(inventory));
    }

    @Test public void legacyPublicHandleResolvesTheEntityWithoutVersionedClassNames() {
        Villager villager = mock(Villager.class);
        LegacyMerchant wrapper = mock(LegacyMerchant.class);
        when(wrapper.getMerchant()).thenReturn(new LegacyHandle(villager));
        MerchantInventory inventory = mock(MerchantInventory.class);
        when(inventory.getMerchant()).thenReturn(wrapper);
        assertSame(villager, MerchantAccess.villager(inventory));
    }

    @Test public void customUnsupportedMerchantIsIgnored() {
        MerchantInventory inventory = mock(MerchantInventory.class);
        when(inventory.getMerchant()).thenReturn(mock(Merchant.class));
        assertNull(MerchantAccess.villager(inventory));
    }
}
