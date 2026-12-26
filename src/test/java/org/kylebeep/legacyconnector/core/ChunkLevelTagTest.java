package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** Mods find the chunk's position in {@code Level}, and what they put there is saved and read again. */
class ChunkLevelTagTest {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    private static CompoundTag chunk() {
        CompoundTag root = new CompoundTag();
        root.putInt("xPos", 5);
        root.putInt("zPos", -9);
        root.putLong("InhabitedTime", 40);
        root.putString("Status", "minecraft:full");
        root.put("block_entities", new ListTag());
        return root;
    }

    @Test
    void a1710ModReadsThePositionAndKeepsItsData() {
        CompoundTag root = chunk(), before = root.copy();
        ChunkLevelTag.during(root, tag -> {
            var data = new legacyconnector.v1_7_10.net.minecraft.nbt.NBTTagCompound(tag);
            var level = data.getCompoundTag("Level");
            assertEquals(5, level.getInteger("xPos"));
            assertEquals(-9, level.getInteger("zPos"));
            assertTrue(level.getBoolean("TerrainPopulated"));
        });
        assertEquals(before, root, "nothing stays when no mod put something there");
        ChunkLevelTag.during(root, tag -> new legacyconnector.v1_7_10.net.minecraft.nbt.NBTTagCompound(tag).getCompoundTag("Level").setInteger("own", 7));
        assertEquals(java.util.Set.of("own"), root.getCompound("Level").getAllKeys());
        CompoundTag read = root.copy();
        ChunkLevelTag.during(read, tag -> {
            var level = new legacyconnector.v1_7_10.net.minecraft.nbt.NBTTagCompound(tag).getCompoundTag("Level");
            assertEquals(7, level.getInteger("own"));
            assertEquals(5, level.getInteger("xPos"));
        });
        assertEquals(root, read);
    }

    @Test
    void a1122ModToo() {
        CompoundTag root = chunk();
        ChunkLevelTag.during(root, tag -> {
            var level = new legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound(tag).getCompoundTag("Level");
            assertEquals(-9, level.getInteger("zPos"));
            level.setInteger("own", 7);
            assertSame(root.get("block_entities"), tag.getCompound("Level").get("TileEntities"));
        });
        assertEquals(java.util.Set.of("own"), root.getCompound("Level").getAllKeys());
    }

    @Test
    void aListenerThatFailsLeavesNothing() {
        CompoundTag root = chunk(), before = root.copy();
        try {
            ChunkLevelTag.during(root, tag -> {
                throw new IllegalStateException();
            });
        } catch (IllegalStateException expected) {
            // the mod's
        }
        assertEquals(before, root);
    }

    /** 1.13 to 1.17.1: each mod asks the event for the data itself. */
    @Test
    void aLaterModToo() {
        CompoundTag root = chunk();
        var save = new net.neoforged.neoforge.event.level.ChunkDataEvent.Save(null, null, root);
        ChunkLevelTag.data(save).getCompound("Level").putInt("own", 7);
        assertSame(root, ChunkLevelTag.data(save));
        assertEquals(7, root.getCompound("Level").getInt("own"));
        assertEquals(5, root.getCompound("Level").getInt("xPos"));
        assertFalse(root.getCompound("Level").contains("TileEntities"), "not saved twice");
    }

    /** Up to 1.15.2 a mod wrote into Level of the saving event's data and read it from the loading event's data itself. */
    @Test
    void aModOf1152ReadsWhatItWrote() throws Exception {
        CompoundTag root = chunk();
        ChunkLevelTag.dataTo1152(new net.neoforged.neoforge.event.level.ChunkDataEvent.Save(null, null, root)).getCompound("Level").putInt("own", 7);
        CompoundTag read = ChunkLevelTag.dataTo1152(UnchangedChunkSavesTest.loading(root.copy()));
        assertEquals(7, read.getInt("own"));
        assertEquals(5, read.getInt("xPos"));
        assertFalse(read.contains("Level"));
    }

    /** The translated call takes the class the mod's call named, so each helper of the tables is there for the event and both of its kinds. */
    @Test
    void everyHelperTakesTheClassTheModNamed() throws Exception {
        for (String helper : new String[] {"data", "data1165", "dataTo1152"}) {
            for (Class<?> event : new Class<?>[] {net.neoforged.neoforge.event.level.ChunkDataEvent.class, net.neoforged.neoforge.event.level.ChunkDataEvent.Load.class,
                    net.neoforged.neoforge.event.level.ChunkDataEvent.Save.class}) {
                assertSame(CompoundTag.class, ChunkLevelTag.class.getMethod(helper, event).getReturnType());
            }
        }
    }
}
