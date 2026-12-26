package org.kylebeep.legacyconnector.v1_12_2.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import legacyconnector.v1_12_2.net.minecraft.world.World;
import legacyconnector.v1_12_2.net.minecraftforge.common.MinecraftForge;
import legacyconnector.v1_12_2.net.minecraftforge.event.terraingen.DecorateBiomeEvent;
import legacyconnector.v1_12_2.net.minecraftforge.event.terraingen.OreGenEvent;
import legacyconnector.v1_12_2.net.minecraftforge.event.terraingen.PopulateChunkEvent;
import legacyconnector.v1_12_2.net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraft.world.level.LevelAccessor;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The population events of the vanilla dimensions are the ones Forge's generators posted, in their order. */
class PopulationEvents1122Test {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), java.util.Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    public static final class Recorder {
        final List<String> seen = new ArrayList<>();

        @SubscribeEvent
        public void populate(PopulateChunkEvent e) {
            seen.add(e instanceof PopulateChunkEvent.Populate p ? "populate " + p.getType() : "populate " + e.getClass().getSimpleName());
        }

        @SubscribeEvent
        public void decorate(DecorateBiomeEvent e) {
            seen.add(e instanceof DecorateBiomeEvent.Decorate d ? "decorate " + d.getType() : "decorate " + e.getClass().getSimpleName());
        }

        @SubscribeEvent
        public void ore(OreGenEvent e) {
            seen.add("ore " + e.getClass().getSimpleName());
        }
    }

    private static List<String> seen(java.util.function.Consumer<World> population) {
        World world = new World((LevelAccessor) Proxy.newProxyInstance(LevelAccessor.class.getClassLoader(), new Class<?>[] {LevelAccessor.class},
                (proxy, method, args) -> method.getReturnType() == boolean.class ? (Object) false : method.getReturnType() == int.class ? (Object) 0
                        : method.getReturnType() == long.class ? (Object) 0L : null)) {};
        var recorder = new Recorder();
        MinecraftForge.EVENT_BUS.register(recorder);
        MinecraftForge.TERRAIN_GEN_BUS.register(recorder);
        MinecraftForge.ORE_GEN_BUS.register(recorder);
        try {
            population.accept(world);
        } finally {
            MinecraftForge.EVENT_BUS.unregister(recorder);
            MinecraftForge.TERRAIN_GEN_BUS.unregister(recorder);
            MinecraftForge.ORE_GEN_BUS.unregister(recorder);
        }
        return recorder.seen;
    }

    @Test
    void theNetherIsForges() {
        assertEquals(List.of("populate Pre", "populate NETHER_LAVA", "populate FIRE", "populate GLOWSTONE", "populate Post", "decorate Pre", "decorate SHROOM", "populate NETHER_MAGMA", "populate NETHER_LAVA2", "decorate Post"),
                seen(world -> TerrainEvents1122.nether(world, new Random(1), 2, 3, null)));
    }

    /** Lakes are asked for by chance, so they are left out of the comparison. */
    private static List<String> withoutLakes(List<String> seen) {
        return seen.stream().filter(s -> !s.equals("populate LAKE") && !s.equals("populate LAVA")).toList();
    }

    @Test
    void theOverworldPostsEveryKindInForgesOrder() {
        var plains = withoutLakes(seen(world -> TerrainEvents1122.overworld(world, new Random(1), 2, 3, null, legacyconnector.v1_12_2.net.minecraft.init.Biomes.PLAINS, true, kind -> false)));
        assertEquals(List.of("populate Pre", "populate DUNGEON", "decorate Pre", "ore Pre", "ore Post", "decorate SAND", "decorate CLAY", "decorate SAND_PASS2", "decorate TREE", "decorate BIG_SHROOM", "decorate FLOWERS", "decorate GRASS", "decorate DEAD_BUSH", "decorate LILYPAD", "decorate SHROOM", "decorate REED", "decorate PUMPKIN", "decorate CACTUS", "decorate LAKE_WATER", "decorate LAKE_LAVA", "decorate Post",
                "populate ANIMALS", "populate ICE", "populate Post"), plains);
    }

    @Test
    void aDesertIsNeverAskedForAWaterLake() {
        for (int i = 0; i < 20; i++) {
            int seed = i;
            var desert = seen(world -> TerrainEvents1122.overworld(world, new Random(seed), 2, 3, null, legacyconnector.v1_12_2.net.minecraft.init.Biomes.DESERT, true, kind -> false));
            assertEquals(false, desert.contains("populate LAKE"));
            assertEquals(true, desert.contains("decorate DESERT_WELL"));
        }
    }

    /** A legacy biome's own decorator posts these. */
    @Test
    void aLegacyBiomesChunkGetsNoDecorationEventsHere() {
        assertEquals(List.of("populate Pre", "populate DUNGEON", "populate ANIMALS", "populate ICE", "populate Post"),
                withoutLakes(seen(world -> TerrainEvents1122.overworld(world, new Random(1), 2, 3, null, legacyconnector.v1_12_2.net.minecraft.init.Biomes.PLAINS, false, kind -> false))));
    }

    @Test
    void theEndGetsNoDecorateEvent() {
        assertEquals(List.of("populate Pre", "ore Pre", "ore Post", "populate Post"), seen(world -> TerrainEvents1122.end(world, new Random(1), 2, 3, null)));
    }

    /** A kind that went out with its modern feature is not posted a second time, and only that one is left out. */
    @Test
    void aKindAskedByItsFeatureIsNotPostedAgain() {
        var seen = seen(world -> TerrainEvents1122.overworld(world, new Random(1), 2, 3, null, legacyconnector.v1_12_2.net.minecraft.init.Biomes.PLAINS, true, kind -> kind == org.kylebeep.legacyconnector.core.worldgen.DeniedKinds.Kind.DUNGEON));
        assertEquals(false, seen.contains("populate DUNGEON"));
        assertEquals(1, seen.stream().filter("populate ICE"::equals).count());
    }
}
