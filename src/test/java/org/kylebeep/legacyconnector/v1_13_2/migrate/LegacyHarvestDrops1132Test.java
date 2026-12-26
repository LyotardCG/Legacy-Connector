package org.kylebeep.legacyconnector.v1_13_2.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** What a 1.13.2 harvest drops handler left of the drops. */
class LegacyHarvestDrops1132Test {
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
    void theChanceCountsPerStackAndEmptyStacksFallOut() {
        var stacks = List.of(new ItemStack(Items.COAL), ItemStack.EMPTY, new ItemStack(Items.DIAMOND));
        assertEquals(2, LegacyHarvestDrops1132.dropped(stacks, 1.0F, () -> 1.0).size());
        assertEquals(0, LegacyHarvestDrops1132.dropped(stacks, 0.0F, () -> 0.5).size());
        var rolls = new double[] {0.4, 0.6};
        int[] at = {0};
        assertEquals(1, LegacyHarvestDrops1132.dropped(stacks, 0.5F, () -> rolls[at[0]++]).size());
    }

    @Test
    void anUntouchedListIsRecognised() {
        var before = List.of(new ItemStack(Items.COAL, 2));
        assertTrue(LegacyHarvestDrops1132.same(before, List.of(new ItemStack(Items.COAL, 2))));
        assertFalse(LegacyHarvestDrops1132.same(before, List.of(new ItemStack(Items.COAL, 3))));
        assertFalse(LegacyHarvestDrops1132.same(before, List.of()));
    }
}
