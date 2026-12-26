package org.kylebeep.legacyconnector.v1_19_2.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.Map;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** A material a mod gave one state answers for that state alone. */
class StateSolidTest {
    @SuppressWarnings("unchecked")
    @Test
    void solidIsTheStatesOwn() throws Exception {
        GameForTests.boot();
        var states = Materials1192.class.getDeclaredField("SET_ON_STATE");
        states.setAccessible(true);
        var set = (Map<BlockBehaviour.BlockStateBase, LegacyMaterial1192>) states.get(null);
        var stone = Blocks.STONE.defaultBlockState();
        set.put(stone, LegacyMaterial1192.PLANT);
        try {
            assertEquals(LegacyMaterial1192.PLANT, Materials1192.given(stone));
            assertNull(Materials1192.given(Blocks.DIRT.defaultBlockState()));
        } finally {
            set.remove(stone);
        }
    }

    private static final class Small extends net.minecraft.world.level.block.Block {
        Small(BlockBehaviour.Properties p) {
            super(p);
        }

        @Override
        protected net.minecraft.world.phys.shapes.VoxelShape getShape(net.minecraft.world.level.block.state.BlockState state, net.minecraft.world.level.BlockGetter level,
                net.minecraft.core.BlockPos pos, net.minecraft.world.phys.shapes.CollisionContext context) {
            return box(5, 0, 5, 11, 6, 11);
        }
    }

    /** 1.19.2 asked the material whether a fluid may flow into the block, whatever its shape is. */
    @SuppressWarnings("deprecation")
    @Test
    void aSmallMetalBlockIsSolid() {
        GameForTests.boot();
        ((net.minecraft.core.MappedRegistry<net.minecraft.world.level.block.Block>) net.minecraft.core.registries.BuiltInRegistries.BLOCK).unfreeze();
        for (BlockBehaviour.Properties p : new BlockBehaviour.Properties[] {Materials1192.of(LegacyMaterial1192.METAL), Materials1192.of(LegacyMaterial1192.WOOD).dynamicShape()}) {
            var state = new Small(p).defaultBlockState();
            state.initCache();
            assertEquals(true, state.isSolid());
            assertEquals(true, state.blocksMotion());
        }
        var plant = new Small(Materials1192.of(LegacyMaterial1192.PLANT)).defaultBlockState();
        plant.initCache();
        assertEquals(false, plant.isSolid());
        // the material of the block the properties were copied from counts, and what it says of movement apart from solid
        assertEquals(LegacyMaterial1192.METAL, Materials1192.given(new Small(Materials1192.copy(Blocks.IRON_BLOCK)).defaultBlockState()));
        assertEquals(LegacyMaterial1192.WEB, Materials1192.given(new Small(Materials1192.copy(Blocks.COBWEB)).defaultBlockState()));
        assertEquals(true, LegacyMaterial1192.WEB.isSolid() && !LegacyMaterial1192.WEB.blocksMotion());
    }
}
