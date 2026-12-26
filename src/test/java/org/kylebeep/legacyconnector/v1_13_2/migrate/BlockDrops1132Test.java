package org.kylebeep.legacyconnector.v1_13_2.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.SlabType;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** What a block drops that has no loot table, by its class, as 1.13 decided it (the game's own blocks stand in for a mod's). */
class BlockDrops1132Test {
    @BeforeAll
    static void bootstrap() throws ReflectiveOperationException {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    private static int count(BlockState state, Item item, int fortune, int times) {
        Random random = new Random(11);
        int n = 0;
        for (int i = 0; i < times; i++) {
            NonNullList<ItemStack> drops = NonNullList.create();
            Blocks1132.plainDrops(state.getBlock(), state, drops, null, BlockPos.ZERO, fortune, random);
            for (ItemStack s : drops) {
                if (s.isEmpty()) continue;
                assertTrue(s.is(item), s.toString());
                n += s.getCount();
            }
        }
        return n;
    }

    @Test
    void aPlainBlockDropsItself() {
        assertEquals(10, count(Blocks.STONE.defaultBlockState(), Items.STONE, 3, 10));
    }

    @Test
    void theClassesOfTheGameKeepTheirRules() {
        assertEquals(10, count(Blocks.OAK_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP), Items.OAK_SLAB, 0, 10));
        assertEquals(20, count(Blocks.OAK_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.DOUBLE), Items.OAK_SLAB, 0, 10));
        assertEquals(10, count(Blocks.OAK_DOOR.defaultBlockState(), Items.OAK_DOOR, 0, 10));
        assertEquals(0, count(Blocks.OAK_DOOR.defaultBlockState().setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER), Items.OAK_DOOR, 0, 10));
        assertEquals(0, count(Blocks.GLASS.defaultBlockState(), Items.GLASS, 0, 10));
    }

    @Test
    void leavesDropASaplingNowAndThen() {
        int plain = count(Blocks.OAK_LEAVES.defaultBlockState(), Items.OAK_SAPLING, 0, 20_000);
        assertTrue(plain > 850 && plain < 1150, "one in 20: " + plain);
        int fortune = count(Blocks.OAK_LEAVES.defaultBlockState(), Items.OAK_SAPLING, 3, 20_000);
        assertTrue(fortune > 1850 && fortune < 2150, "one in 10: " + fortune);
        assertEquals(200, Blocks1132.withFortune(200, 0, 10, 40));
        assertEquals(180, Blocks1132.withFortune(200, 1, 10, 40));
        assertEquals(120, Blocks1132.withFortune(200, 3, 10, 40));
        assertEquals(40, Blocks1132.withFortune(200, 5, 10, 40));
    }
}
