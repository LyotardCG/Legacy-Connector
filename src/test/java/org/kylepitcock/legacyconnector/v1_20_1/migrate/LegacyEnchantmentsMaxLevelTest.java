package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The {@code max_level} written for a legacy enchantment stays in the range 1.21.1's enchantment codec accepts. */
class LegacyEnchantmentsMaxLevelTest {
    /** The class creates its registry when it loads, which needs the built-in registries. */
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    @Test
    void levelsStayBetweenOneAnd255() {
        assertEquals(5, LegacyEnchantments.maxLevel(5));
        assertEquals(1, LegacyEnchantments.maxLevel(0));
        assertEquals(1, LegacyEnchantments.maxLevel(-3));
        assertEquals(255, LegacyEnchantments.maxLevel(255));
        assertEquals(255, LegacyEnchantments.maxLevel(Short.MAX_VALUE));
    }
}
