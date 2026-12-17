package legacyconnector.v1_7_10.net.minecraft.world.gen.structure;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import legacyconnector.v1_7_10.cpw.mods.fml.common.registry.VillagerRegistry;
import legacyconnector.v1_7_10.net.minecraft.world.World;
import legacyconnector.v1_7_10.net.minecraft.world.biome.BiomeGenBase;
import legacyconnector.v1_7_10.net.minecraft.world.biome.WorldChunkManager;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylepitcock.legacyconnector.v1_7_10.bridge.VillagerBridge;

/** The village a mod dimension's generator lays out. */
class VillageLayoutTest {
    private static final class OneBiome extends WorldChunkManager {
        private final BiomeGenBase biome;

        OneBiome(BiomeGenBase biome) {
            this.biome = biome;
        }

        @Override
        public BiomeGenBase getBiomeGenAt(int x, int z) {
            return biome;
        }

        @Override
        public boolean areBiomesViable(int x, int z, int radius, List<?> allowed) {
            return allowed.contains(biome);
        }
    }

    private static final int LIMIT = 9;

    /** A mod's building. The game's own are sized from the running server's structure templates, which a unit test does not have. */
    public static final class Hut extends StructureVillagePieces.Village {
        Hut(StructureVillagePieces.Start start, int type, StructureBoundingBox box, int facing) {
            super(start, type);
            this.coordBaseMode = facing;
            this.boundingBox = box;
        }

        @Override
        public boolean addComponentParts(World world, Random rand, StructureBoundingBox box) {
            return true;
        }
    }

    private static final class Huts implements VillagerRegistry.IVillageCreationHandler {
        @Override
        public StructureVillagePieces.PieceWeight getVillagePieceWeight(Random random, int size) {
            return new StructureVillagePieces.PieceWeight(Hut.class, 10, LIMIT);
        }

        @Override
        public Class<?> getComponentClass() {
            return Hut.class;
        }

        @Override
        public Object buildComponent(StructureVillagePieces.PieceWeight weight, StructureVillagePieces.Start start, List pieces, Random random, int x, int y, int z,
                int facing, int type) {
            StructureBoundingBox box = StructureBoundingBox.getComponentToAddBoundingBox(x, y, z, 0, 0, 0, 5, 6, 7, facing);
            return StructureComponent.findIntersecting(pieces, box) == null ? new Hut(start, type, box, facing) : null;
        }
    }

    @AfterAll
    static void forget() {
        VillagerBridge.creationHandlers().removeIf(Huts.class::isInstance);
    }

    @BeforeAll
    static void bootstrap() throws ReflectiveOperationException {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), java.util.Map.of());
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        VillagerBridge.creationHandlers().add(new Huts());
    }

    private static List<StructureComponent> layout(BiomeGenBase biome, long seed) {
        List<StructureComponent> pieces = new ArrayList<>();
        MapGenVillage.Start.mcc$layout(new OneBiome(biome), new Random(seed), -5, 7, 0, pieces);
        return pieces;
    }

    @Test
    void villagesHaveRoadsAndHousesThatDoNotOverlap() {
        int houses = 0;
        for (long seed = 0; seed < 200; seed++) {
            List<StructureComponent> pieces = layout(BiomeGenBase.plains, seed);
            assertTrue(pieces.size() < 1024, "the layout did not end by itself");
            assertTrue(pieces.get(0) instanceof StructureVillagePieces.Start);
            assertTrue(pieces.stream().anyMatch(StructureVillagePieces.Path.class::isInstance), "no road for seed " + seed);
            long huts = pieces.stream().filter(Hut.class::isInstance).count();
            assertTrue(huts <= LIMIT, huts + " of a building limited to " + LIMIT);
            houses += (int) huts;
            for (int i = 0; i < pieces.size(); i++) {
                StructureBoundingBox a = pieces.get(i).getBoundingBox();
                assertNotNull(a);
                assertTrue(Math.abs(a.minX + 78) < 180 && Math.abs(a.minZ - 114) < 180, "piece far from the village: " + pieces.get(i).getClass());
                for (int j = i + 1; j < pieces.size(); j++) {
                    assertFalse(a.intersectsWith(pieces.get(j).getBoundingBox()),
                            "seed " + seed + ": " + pieces.get(i).getClass().getSimpleName() + " meets " + pieces.get(j).getClass().getSimpleName());
                }
            }
        }
        assertTrue(houses / 200 >= 4, "few houses: " + houses / 200.0);
    }

    @Test
    void sameSeedSameVillage() {
        assertEquals(layout(BiomeGenBase.plains, 42).stream().map(p -> p.getClass().getName() + p.getBoundingBox()).toList(),
                layout(BiomeGenBase.plains, 42).stream().map(p -> p.getClass().getName() + p.getBoundingBox()).toList());
    }

    @Test
    void desertVillagesKnowTheirBiome() {
        assertTrue(layout(BiomeGenBase.desert, 1).stream().allMatch(p -> ((StructureVillagePieces.Village) p).field_143014_b));
    }

    @Test
    void aVillageWithoutAWorldHoldsNoPieces() {
        var start = new MapGenVillage.Start(null, new Random(1), 3, 4, 0);
        assertTrue(start.getComponents().isEmpty());
        assertTrue(start.isSizeableStructure());
    }
}
