package org.kylebeep.legacyconnector.v1_12_2.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import legacyconnector.v1_12_2.net.minecraft.world.WorldProvider;
import legacyconnector.v1_12_2.net.minecraft.world.WorldProviderSurface;
import legacyconnector.v1_12_2.net.minecraft.world.WorldServer;
import legacyconnector.v1_12_2.net.minecraft.world.storage.SaveHandler;
import legacyconnector.v1_12_2.net.minecraftforge.common.WorldSpecificSaveHandler;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Forge's save handler of one dimension: a mod's own file per dimension, in a folder that exists. */
class WorldSpecificSaveHandler1122Test {
    @BeforeAll
    static void boot() {
        org.kylebeep.legacyconnector.GameForTests.boot();
    }

    @Test
    void theFilesAreInTheDimensionsOwnFolder(@TempDir Path dir) throws Exception {
        WorldProvider nether = new WorldProviderSurface();
        nether.setDimension(-1);
        WorldServer world = new WorldServer((net.minecraft.world.level.LevelAccessor) null) {
            @Override
            public long getSeed() {
                return 0;
            }

            @Override
            public File getChunkSaveLocation() {
                return dir.resolve("world/DIM-1").toFile();
            }

            @Override
            public WorldProvider getProvider() {
                return nether;
            }
        };
        var own = new WorldSpecificSaveHandler(world, new SaveHandler(dir.toFile(), "world", true, null));
        Path data = dir.resolve("world/DIM-1/data");
        File file = own.getMapFileFromName("some_data-1");
        assertEquals(data.resolve("some_data-1.dat").toFile(), file);
        assertTrue(file.createNewFile(), "the folder was made");
        // the fortresses were kept in the world's folder before
        Files.createDirectories(dir.resolve("world/data"));
        Files.write(dir.resolve("world/data/FORTRESS.dat"), new byte[] {7});
        Files.write(dir.resolve("world/data/VILLAGES_END.dat"), new byte[] {7});
        assertEquals(1, own.getMapFileFromName("FORTRESS").length());
        assertEquals(0, own.getMapFileFromName("VILLAGES_END").length(), "that one belongs to the End");
        assertTrue(own.getMapFileFromName("../level").toPath().normalize().startsWith(data));
    }
}
