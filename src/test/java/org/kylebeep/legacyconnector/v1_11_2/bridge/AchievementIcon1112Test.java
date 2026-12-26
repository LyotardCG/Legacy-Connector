package org.kylebeep.legacyconnector.v1_11_2.bridge;

import static org.junit.jupiter.api.Assertions.*;

import legacyconnector.v1_12_2.net.minecraft.init.Items;
import legacyconnector.v1_12_2.net.minecraft.item.Item;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraft.stats.Achievement;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The icon of a mod's achievement is the item it names, though its stack was only just made ({@code new ItemStack(item)}). */
class AchievementIcon1112Test {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        if (dist.get(null) == null) dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    @Test
    void aFreshStackIsTheIcon() {
        var icon = Achievements1112.iconOf(new Achievement("achievement.lc.test", "lcTest", 0, 0, new ItemStack(Items.DIAMOND), null));
        assertSame(net.minecraft.world.item.Items.DIAMOND, icon.getItem());
    }

    @Test
    void aMissingItemHasNoIcon() {
        assertTrue(Achievements1112.iconOf(new Achievement("achievement.lc.none", "lcNone", 0, 0, new ItemStack((Item) null), null)).isEmpty());
    }
}
