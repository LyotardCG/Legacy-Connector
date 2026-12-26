package org.kylebeep.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.v1_7_10.net.minecraft.block.Block;
import legacyconnector.v1_7_10.net.minecraft.init.Blocks;
import legacyconnector.v1_7_10.net.minecraft.world.chunk.Chunk;
import legacyconnector.v1_7_10.net.minecraft.world.chunk.storage.ExtendedBlockStorage;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.v1_7_10.adapter.AirWithMetadata;

/** #106: 1.7.10 kept metadata written to air; a mod marks there which way the plant beside it grows. */
class AirMetadata1710Test {
    @BeforeAll
    static void game() throws ReflectiveOperationException {
        GameForTests.boot();
        // the block registry is closed after start-up; the block is made as register() makes it, without its entry
        var made = AirWithMetadata.class.getDeclaredConstructor();
        made.setAccessible(true);
        var slot = AirWithMetadata.class.getDeclaredField("block");
        slot.setAccessible(true);
        if (slot.get(null) != null) return;
        var frozen = net.minecraft.core.MappedRegistry.class.getDeclaredField("frozen");
        var intrusive = net.minecraft.core.MappedRegistry.class.getDeclaredField("unregisteredIntrusiveHolders");
        frozen.setAccessible(true);
        intrusive.setAccessible(true);
        var blocks = net.minecraft.core.registries.BuiltInRegistries.BLOCK;
        boolean wasFrozen = frozen.getBoolean(blocks);
        Object before = intrusive.get(blocks);
        frozen.setBoolean(blocks, false);
        intrusive.set(blocks, new java.util.IdentityHashMap<>());
        try {
            slot.set(null, made.newInstance());
        } finally {
            intrusive.set(blocks, before);
            frozen.setBoolean(blocks, wasFrozen);
        }
        madeHere = slot;
    }

    private static java.lang.reflect.Field madeHere;

    /** Other tests see the game without the block, as before. */
    @org.junit.jupiter.api.AfterAll
    static void takeBack() throws ReflectiveOperationException {
        if (madeHere != null) madeHere.set(null, null);
    }

    @Test
    void metadataWrittenToAirReadsBack() {
        for (int meta = 1; meta < 16; meta++) {
            var state = BlockBridge.toModern(Blocks.air, meta);
            assertTrue(state.isAir());
            assertSame(Blocks.air, BlockBridge.legacyBlock(state));
            assertEquals(meta, BlockBridge.legacyMeta(state));
        }
    }

    @Test
    void metadataAloneChangesAirAndGoesAway() {
        var air = net.minecraft.world.level.block.Blocks.AIR.defaultBlockState();
        var marked = BlockBridge.withMeta(air, 5);
        assertEquals(5, BlockBridge.legacyMeta(marked));
        assertEquals(2, BlockBridge.legacyMeta(BlockBridge.withMeta(marked, 2)));
        assertSame(air, BlockBridge.withMeta(marked, 0));
        assertEquals(0, BlockBridge.legacyMeta(net.minecraft.world.level.block.Blocks.CAVE_AIR.defaultBlockState()));
    }

    /** The changes of a section reach the client in any order: a mark may come before the block beside it. The server keeps 1.7.10's rule. */
    @Test
    void theClientTakesAMarkBeforeItsBlock() {
        var air = net.minecraft.world.level.block.Blocks.AIR.defaultBlockState();
        var marked = BlockBridge.withMeta(air, 4);
        assertTrue(org.kylebeep.legacyconnector.v1_7_10.adapter.AirWithMetadata.sentToEmptySection(true, marked));
        org.junit.jupiter.api.Assertions.assertFalse(org.kylebeep.legacyconnector.v1_7_10.adapter.AirWithMetadata.sentToEmptySection(false, marked));
        org.junit.jupiter.api.Assertions.assertFalse(org.kylebeep.legacyconnector.v1_7_10.adapter.AirWithMetadata.sentToEmptySection(true, air));
    }

    /** 1.7.10's chunk constructor copied the metadata of blocks alone; a section a generator fills itself keeps all of it. */
    @Test
    void aGeneratorsSectionKeepsItButItsArraysDoNot() {
        Block[] blocks = new Block[65536];
        byte[] meta = new byte[65536];
        blocks[3] = Blocks.air;
        meta[3] = 4;
        blocks[4] = Blocks.stone;
        meta[4] = 6;
        meta[5] = 7;
        Chunk chunk = new Chunk(null, blocks, meta, 0, 0);
        assertEquals(0, chunk.mcc$meta()[3]);
        assertEquals(6, chunk.mcc$meta()[4]);
        assertEquals(0, chunk.mcc$meta()[5]);

        var section = new ExtendedBlockStorage(16, true);
        section.func_150818_a(1, 2, 3, Blocks.air);
        section.setExtBlockMetadata(1, 2, 3, 5);
        section.mcc$mergeInto(blocks, meta);
        int at = (1 * 16 + 3) * 256 + 18;
        assertSame(Blocks.air, blocks[at]);
        assertEquals(5, meta[at]);
    }
}
