package org.kylebeep.legacyconnector.v1_12_2.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** What mods' hooks on the enchantment getters change of the modern values (#717). */
class EnchantmentGetters1122Test {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), java.util.Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    @Test
    void theHooksDifferenceIsAdded() {
        assertEquals(5.0F, EnchantmentGetters1122.adjusted(3.0F, 5, 3)); // Looting III and two levels of a mod's own
        assertEquals(1.0F, EnchantmentGetters1122.adjusted(3.0F, 0, 2)); // a hook takes Knockback II away, the sprint's push stays
        assertEquals(0.0F, EnchantmentGetters1122.adjusted(1.0F, 0, 2));
        assertEquals(3.0F, EnchantmentGetters1122.adjusted(3.0F, 3, 3)); // control: the hook changes nothing
    }

    @Test
    void efficiencyCountsItsSquare() {
        assertEquals(0, EnchantmentGetters1122.efficiencyBonus(0));
        assertEquals(26, EnchantmentGetters1122.efficiencyBonus(5));
    }

    @Test
    void protectionOnlyGetsStronger() {
        assertEquals(40, EnchantmentGetters1122.shorter(100, 40));
        assertEquals(40, EnchantmentGetters1122.shorter(40, 100)); // control: the modern attribute already leaves less
        assertEquals(0.75, EnchantmentGetters1122.stronger(0.15, 0.8, 0.2), 1.0e-9);
        assertEquals(0.6, EnchantmentGetters1122.stronger(0.6, 0.8, 0.8), 1.0e-9);
    }

    /** Without a mod's mixin nothing is asked, not even for a missing entity. */
    @Test
    void unhookedGettersLeaveTheGameAlone() {
        assertEquals(1.5F, EnchantmentGetters1122.knockback(null, 1.5F));
        assertEquals(26.0, EnchantmentGetters1122.efficiency(null, 26.0));
        assertEquals(10.0F, EnchantmentGetters1122.lure(null, 10.0F));
        assertEquals(3, EnchantmentGetters1122.fishingLuck(null, 3));
        assertEquals(80, EnchantmentGetters1122.burning(null, 100, 80));
        assertEquals(0.3, EnchantmentGetters1122.blastResistance(null, 0.5, 0.3));
    }
}
