package org.kylebeep.legacyconnector.v1_16_5.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * The place of a 1.16 block entity made by {@code type.create()} inside a block's {@code createTileEntity} (CC: Tweaked's computers): the stage's
 * {@code newBlockEntity(pos, state)} records the place, and the block entity must be made there, or 1.21.1's {@code LevelChunk.setBlockEntity} (which
 * binds at {@code getBlockPos()}) leaves it without a level when a block's {@code onPlace} asks {@code getBlockEntity} for it.
 */
class BlockEntityPlace1165Test {
    @BeforeAll
    static void bootstrap() {
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    /** What the synthesized {@code newBlockEntity(pos, state)} does around a {@code createTileEntity} that answers {@code type.create()}. */
    private static BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        BlockEntity1165.next(pos, state);
        return BlockEntity1165.done(BlockEntity1165.create(BlockEntityType.CHEST));
    }

    @Test
    void typeCreateInsideNewBlockEntityTakesTheRecordedPlace() {
        BlockPos pos = new BlockPos(-2, 149, 0);
        BlockState state = Blocks.CHEST.defaultBlockState().setValue(net.minecraft.world.level.block.ChestBlock.FACING, net.minecraft.core.Direction.EAST);
        BlockEntity be = newBlockEntity(pos, state);
        assertEquals(pos, be.getBlockPos());
        assertSame(state, be.getBlockState());
    }

    @Test
    void typeCreateWithoutARecordedPlaceIsAtTheOrigin() {
        newBlockEntity(new BlockPos(5, 70, 5), Blocks.CHEST.defaultBlockState());
        BlockEntity be = BlockEntity1165.create(BlockEntityType.CHEST);
        assertEquals(BlockPos.ZERO, be.getBlockPos());
        assertSame(Blocks.CHEST, be.getBlockState().getBlock());
    }

    /** A block of the mod that its type forgot to list keeps its own state; the constructor then adds the block to the type. */
    @Test
    void aModsBlockTheTypeForgotKeepsItsState() {
        BlockState stone = Blocks.STONE.defaultBlockState();
        assertTrue(BlockEntity1165.holds(BlockEntityType.CHEST, stone, Set.of("minecraft")), "a block of an in-place mod");
        assertFalse(BlockEntity1165.holds(BlockEntityType.CHEST, stone, Set.of("other")), "any other block");
        assertTrue(BlockEntity1165.holds(BlockEntityType.CHEST, Blocks.CHEST.defaultBlockState(), Set.of()), "a listed block");
    }

    /** 1.14's to 1.16's tick asked the type's list (1.13.2's types had none), 1.21.1's asks it too but the layer has added the block: only these versions' mods are held back. */
    @Test
    void theVersionsWhoseUnlistedBlocksNeverTicked() {
        for (String v : List.of("1.14.4", "1.15.2", "1.16.5")) assertTrue(BlockEntity1165.askedOnTick(v), v);
        for (String v : List.of("1.13.2", "1.17.1", "1.18.2", "1.20.1")) assertFalse(BlockEntity1165.askedOnTick(v), v);
        assertFalse(BlockEntity1165.askedOnTick(null), "no in-place mod");
        assertFalse(BlockEntity1165.neverTicked(BlockEntityType.CHEST, Blocks.CHEST.defaultBlockState()), "a listed block");
    }

    @Test
    void aStateTheTypeRefusesFallsBackToOneOfItsBlocksButKeepsThePlace() {
        BlockPos pos = new BlockPos(1, 2, 3);
        BlockEntity be = newBlockEntity(pos, Blocks.STONE.defaultBlockState());
        assertEquals(pos, be.getBlockPos());
        assertSame(Blocks.CHEST, be.getBlockState().getBlock());
    }
}
