package org.kylebeep.legacyconnector.v1_12_2.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.v1_12_2.net.minecraft.world.World;
import legacyconnector.v1_12_2.net.minecraft.world.WorldProvider;
import legacyconnector.v1_12_2.net.minecraft.world.biome.Biome;
import net.minecraft.server.level.ServerLevel;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.core.worldgen.RegionRef;
import testmod1122.HostHooks1122;

/** A 1.12.2 world asks its provider for the time of day and the biome of a place, and the provider its world type for the clouds, as Forge did. */
class WorldProviderAnswers1122Test {
    private static sun.misc.Unsafe unsafe;

    @BeforeAll
    static void boot() throws ReflectiveOperationException {
        GameForTests.boot();
        var field = sun.misc.Unsafe.class.getDeclaredField("theUnsafe");
        field.setAccessible(true);
        unsafe = (sun.misc.Unsafe) field.get(null);
    }

    private static void put(Object target, Class<?> owner, String name, Object value) throws ReflectiveOperationException {
        unsafe.putObject(target, unsafe.objectFieldOffset(owner.getDeclaredField(name)), value);
    }

    @Test
    void theProviderAnswersForItsWorld() throws ReflectiveOperationException {
        var level = (ServerLevel) unsafe.allocateInstance(ServerLevel.class);
        var world = (World) unsafe.allocateInstance(legacyconnector.v1_12_2.net.minecraft.world.WorldServer.class);
        put(world, World.class, "mcc$accessRef", new RegionRef(level));
        put(world, World.class, "level", level);
        var provider = new HostHooks1122.SunnyProvider();
        provider.biome = (Biome) unsafe.allocateInstance(Biome.class);
        put(world, World.class, "mcc$provider", provider);
        provider.world = world;
        assertTrue(world.isDaytime());
        assertSame(provider.biome, world.getBiome(new legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos(3, 64, 4)));
    }

    /** Without end while the chunk asked the world, which asks the provider. */
    @Test
    void aProviderMayAskTheChunk() throws ReflectiveOperationException {
        var level = (ServerLevel) unsafe.allocateInstance(ServerLevel.class);
        var world = (HostHooks1122.OneBiomeWorld) unsafe.allocateInstance(HostHooks1122.OneBiomeWorld.class);
        put(world, World.class, "mcc$accessRef", new RegionRef(level));
        put(world, World.class, "level", level);
        world.own = (Biome) unsafe.allocateInstance(Biome.class);
        var provider = new HostHooks1122.ChunkReadingProvider();
        put(world, World.class, "mcc$provider", provider);
        provider.world = world;
        var chunk = (legacyconnector.v1_12_2.net.minecraft.world.chunk.Chunk) unsafe.allocateInstance(
                legacyconnector.v1_12_2.net.minecraft.world.chunk.Chunk.class);
        put(chunk, legacyconnector.v1_12_2.net.minecraft.world.chunk.Chunk.class, "world", world);
        provider.chunk = chunk;
        assertSame(world.own, world.getBiome(new legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos(3, 64, 4)));
    }

    @Test
    void theWorldTypeSaysHowHighTheCloudsAre() throws ReflectiveOperationException {
        var provider = new HostHooks1122.SunnyProvider();
        assertEquals(128, provider.getCloudHeight());
        put(provider, WorldProvider.class, "terrainType", unsafe.allocateInstance(HostHooks1122.HighClouds.class));
        assertEquals(200, provider.getCloudHeight());
    }
}
