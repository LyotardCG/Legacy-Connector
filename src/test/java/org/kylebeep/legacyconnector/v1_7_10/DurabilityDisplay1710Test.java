package org.kylebeep.legacyconnector.v1_7_10;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Map;
import legacyconnector.v1_7_10.net.minecraft.item.Item;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * Forge 1.7.10's default durability bar is the display damage over the stack's maximum. Energy tools keep their charge in the stack's tag,
 * answer getDisplayDamage and getMaxDamage(stack) from it and leave the bar to that default; reading the stack's damage instead kept
 * their bar full whatever the charge.
 */
class DurabilityDisplay1710Test {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    /** An item whose charge is not its damage: 40 of 160 spent. */
    static final class ChargedItem extends Item {
        @Override
        public int getDisplayDamage(ItemStack stack) {
            return 40;
        }

        @Override
        public int getMaxDamage(ItemStack stack) {
            return 160;
        }

        @Override
        public boolean isDamaged(ItemStack stack) {
            return true;
        }
    }

    @Test
    void defaultBarFollowsTheDisplayDamage() {
        assertEquals(0.25, new ChargedItem().getDurabilityForDisplay(null), 1e-9);
    }

    /** Forge asked the stack's maximum and the item's isDamaged: an item without a fixed maximum shows its bar (#708, the 1.7.10 side). */
    @Test
    void defaultBarShowsForAMaximumPerStack() {
        org.junit.jupiter.api.Assertions.assertTrue(new ChargedItem().showDurabilityBar(null));
        org.junit.jupiter.api.Assertions.assertFalse(new Item().showDurabilityBar(null));
    }
}
