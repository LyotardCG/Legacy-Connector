package org.kylepitcock.legacyconnector.vb1_7_3;

import static org.junit.jupiter.api.Assertions.*;

import legacyconnector.vb1_7_3.net.minecraft.block.Block;
import legacyconnector.vb1_7_3.net.minecraft.block.material.Material;
import legacyconnector.vb1_7_3.net.minecraft.src.ModLoader;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * A mod that replaced a vanilla block cleared its id, built its own block there and wrote the vanilla constant through ModLoader
 * reflection. The layer serves those constants at run time (reads answer the id table's entry), so the write holds when it names
 * that entry; any other write to such a constant still fails.
 */
class VanillaConstantWriteB173Test {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    static final class Replacement extends Block {
        Replacement(int id) { super(id, Material.SOIL); }
    }

    @Test
    void writingTheIdTablesEntryIsAccepted() throws Exception {
        int[] mark = ContentB173.mark();
        int id = VanillaB173.constantId(true, "FARMLAND");
        Block before = Block.BLOCKS[id];
        try {
            assertEquals(60, id);
            Block.BLOCKS[id] = null;
            Block mine = new Replacement(id);
            assertSame(mine, Block.BLOCKS[id]);
            ModLoader.setPrivateValue(Block.class, null, "FARMLAND", mine);
            ModLoader.setPrivateValue(Block.class, null, "aB", mine);
        } finally {
            Block.BLOCKS[id] = before;
            ContentB173.release(mark);
        }
    }

    @Test
    void anyOtherWriteStillFails() {
        int[] mark = ContentB173.mark();
        int id = VanillaB173.constantId(true, "FARMLAND");
        Block before = Block.BLOCKS[id];
        try {
            Block.BLOCKS[id] = null;
            Block mine = new Replacement(id);
            Block.BLOCKS[id] = before;
            assertThrows(Exception.class, () -> ModLoader.setPrivateValue(Block.class, null, "FARMLAND", mine));
            assertFalse(ReflectionB173.vanillaConstantWrite(Block.class, "notAField", null, mine));
            assertFalse(ReflectionB173.vanillaConstantWrite(Block.class, "FARMLAND", new Object(), mine));
        } finally {
            Block.BLOCKS[id] = before;
            ContentB173.release(mark);
        }
    }
}
