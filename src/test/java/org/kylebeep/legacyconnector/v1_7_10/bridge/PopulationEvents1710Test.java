package org.kylebeep.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import legacyconnector.v1_7_10.net.minecraft.world.World;
import legacyconnector.v1_7_10.net.minecraftforge.common.MinecraftForge;
import legacyconnector.v1_7_10.net.minecraftforge.event.terraingen.DecorateBiomeEvent;
import legacyconnector.v1_7_10.net.minecraftforge.event.terraingen.OreGenEvent;
import legacyconnector.v1_7_10.net.minecraftforge.event.terraingen.PopulateChunkEvent;
import legacyconnector.v1_7_10.cpw.mods.fml.common.eventhandler.SubscribeEvent;
import net.minecraft.world.level.LevelAccessor;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The population events of the vanilla dimensions are the ones Forge's generators posted, in their order. */
class PopulationEvents1710Test {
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
            seen.add(e instanceof PopulateChunkEvent.Populate p ? "populate " + p.type : "populate " + e.getClass().getSimpleName());
        }

        @SubscribeEvent
        public void decorate(DecorateBiomeEvent e) {
            seen.add(e instanceof DecorateBiomeEvent.Decorate d ? "decorate " + d.type : "decorate " + e.getClass().getSimpleName());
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
        assertEquals(List.of("populate Pre", "populate NETHER_LAVA", "populate FIRE", "populate GLOWSTONE", "decorate Pre", "decorate SHROOM", "decorate Post", "populate Post"),
                seen(world -> TerrainEvents1710.nether(null, world, new Random(1), 2, 3, true)));
    }

    /** Lakes are asked for by chance, so they are left out of the comparison. */
    private static List<String> withoutLakes(List<String> seen) {
        return seen.stream().filter(s -> !s.equals("populate LAKE") && !s.equals("populate LAVA")).toList();
    }

    @Test
    void theOverworldPostsEveryKindInForgesOrder() {
        var plains = withoutLakes(seen(world -> TerrainEvents1710.overworld(null, world, new Random(1), 2, 3, true, false, kind -> false)));
        assertEquals(List.of("populate Pre", "populate DUNGEON", "decorate Pre", "ore Pre", "ore Post", "decorate SAND", "decorate CLAY", "decorate SAND_PASS2", "decorate TREE", "decorate BIG_SHROOM", "decorate FLOWERS", "decorate GRASS", "decorate DEAD_BUSH", "decorate LILYPAD", "decorate SHROOM", "decorate REED", "decorate PUMPKIN", "decorate CACTUS", "decorate LAKE", "decorate Post",
                "populate ANIMALS", "populate ICE", "populate Post"), plains);
    }

    @Test
    void aDesertIsNeverAskedForAWaterLake() {
        for (int i = 0; i < 20; i++) {
            int seed = i;
            var desert = seen(world -> TerrainEvents1710.overworld(null, world, new Random(seed), 2, 3, true, true, kind -> false));
            assertEquals(false, desert.contains("populate LAKE"));
            assertEquals(false, desert.contains("decorate DESERT_WELL"));
        }
    }

    /** A legacy biome's own decorator posts these. */
    @Test
    void aLegacyBiomesChunkGetsNoDecorationEventsHere() {
        assertEquals(List.of("populate Pre", "populate DUNGEON", "populate ANIMALS", "populate ICE", "populate Post"),
                withoutLakes(seen(world -> TerrainEvents1710.overworld(null, world, new Random(1), 2, 3, false, false, kind -> false))));
    }

    @Test
    void theEndGetsNoDecorateEvent() {
        assertEquals(List.of("populate Pre", "ore Pre", "ore Post", "populate Post"), seen(world -> TerrainEvents1710.end(null, world, new Random(1), 2, 3, true)));
    }

    /** A kind that went out with its modern feature is not posted a second time, and only that one is left out. */
    @Test
    void aKindAskedByItsFeatureIsNotPostedAgain() {
        var seen = seen(world -> TerrainEvents1710.overworld(null, world, new Random(1), 2, 3, true, false, kind -> kind == org.kylebeep.legacyconnector.core.worldgen.DeniedKinds.Kind.DUNGEON));
        assertEquals(false, seen.contains("populate DUNGEON"));
        assertEquals(1, seen.stream().filter("populate ICE"::equals).count());
    }
}
