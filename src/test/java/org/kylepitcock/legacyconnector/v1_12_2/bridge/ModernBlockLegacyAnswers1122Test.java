package org.kylepitcock.legacyconnector.v1_12_2.bridge;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.v1_12_2.net.minecraft.block.material.Material;
import net.minecraft.world.level.block.Blocks;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** What legacy code reads of modern blocks 1.12.2 never had, and how its scheduled updates of modern crops run. */
class ModernBlockLegacyAnswers1122Test {
    @BeforeAll static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    @Test void newBlocksAnswerTheirOwnMaterial() {
        // leaf eaters test Material.LEAVES (a flower that eats leaves ignored cherry leaves, which answered rock)
        assertSame(Material.LEAVES, Vanilla1122.standInMaterial(Blocks.CHERRY_LEAVES));
        assertSame(Material.LEAVES, Vanilla1122.standInMaterial(Blocks.MANGROVE_LEAVES));
        assertSame(Material.WOOD, Vanilla1122.standInMaterial(Blocks.CHERRY_PLANKS));
        assertSame(Material.PLANTS, Vanilla1122.standInMaterial(Blocks.SWEET_BERRY_BUSH));
        assertSame(Material.GLASS, Vanilla1122.standInMaterial(Blocks.TINTED_GLASS));
        assertSame(Material.ROCK, Vanilla1122.standInMaterial(Blocks.DEEPSLATE));
        assertSame(Material.AIR, Vanilla1122.standInMaterial(Blocks.AIR));
    }

    @Test void aScheduledUpdateOfACropIsItsRandomTick() {
        // 1.12's crops grew in updateTick (random ticks called it); 1.21's grow in randomTick and have no scheduled tick
        assertTrue(ScheduledTicks1122.runsAsRandomTick(Blocks.WHEAT.defaultBlockState()));
        assertTrue(ScheduledTicks1122.runsAsRandomTick(Blocks.OAK_SAPLING.defaultBlockState()));
        assertTrue(ScheduledTicks1122.runsAsRandomTick(Blocks.SWEET_BERRY_BUSH.defaultBlockState()));
        // blocks with a scheduled tick of their own keep it
        assertFalse(ScheduledTicks1122.runsAsRandomTick(Blocks.FIRE.defaultBlockState()));
        assertFalse(ScheduledTicks1122.runsAsRandomTick(Blocks.SUGAR_CANE.defaultBlockState()));
        assertFalse(ScheduledTicks1122.runsAsRandomTick(Blocks.STONE.defaultBlockState()));
    }
}
