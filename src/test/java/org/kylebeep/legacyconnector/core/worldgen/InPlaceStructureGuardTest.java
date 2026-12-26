package org.kylebeep.legacyconnector.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.pieces.PiecesContainer;
import net.minecraft.world.level.levelgen.structure.structures.JigsawStructure;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.GenRegionForTests;

/** What an old generator may do where a village stands: build on the open ground around the houses, and hear of it when its build is undone. */
class InPlaceStructureGuardTest {
    private static final List<String> GONE = new ArrayList<>();
    private static Told told;
    private static Runnable onGone;

    /** A block with a tile entity that notes what it is told. */
    private static final class Told extends Block implements EntityBlock, InPlaceStructureGuard.TakenBack {
        Told() {
            super(BlockBehaviour.Properties.of());
        }

        @Override
        public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
            return null;
        }

        @Override
        public void mcc$takenBack(WorldGenRegion region, BlockPos pos, BlockState state) {
            if (onGone != null) onGone.run();
            GONE.add(pos.toShortString() + " " + (InPlaceStructureGuard.refusedTile(region, pos, s -> null) == null ? "placed" : "refused"));
        }
    }

    private static final class House extends StructurePiece {
        House(BoundingBox box) {
            super(null, 0, box);
        }

        @Override protected void addAdditionalSaveData(net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext c, net.minecraft.nbt.CompoundTag t) { }
        @Override public void postProcess(net.minecraft.world.level.WorldGenLevel l, net.minecraft.world.level.StructureManager m, net.minecraft.world.level.chunk.ChunkGenerator g,
                                          net.minecraft.util.RandomSource r, BoundingBox b, ChunkPos c, BlockPos p) { }
    }

    private GenRegionForTests region;

    @BeforeAll
    static void boot() {
        GameForTests.boot();
        if (net.minecraft.core.registries.BuiltInRegistries.BLOCK instanceof net.minecraft.core.MappedRegistry<?> r) r.unfreeze();
        told = new Told();
    }

    /** Gravel ground at y 9 under the whole chunk, a cobblestone path at x 0, and a village piece whose box takes in x 0-7 from y 5 to 40. */
    @BeforeEach
    void village() throws ReflectiveOperationException {
        GONE.clear();
        onGone = null;
        region = GenRegionForTests.readable();
        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) region.blocks.put(new BlockPos(x, 9, z), (x == 0 ? Blocks.COBBLESTONE : Blocks.GRAVEL).defaultBlockState());
        var structure = Allocated.of(JigsawStructure.class);
        var start = new StructureStart(structure, new ChunkPos(0, 0), 0, new PiecesContainer(List.of(new House(new BoundingBox(0, 5, 0, 7, 40, 15)))));
        region.getChunk(0, 0).setAllReferences(Map.of(structure, new LongOpenHashSet(new long[] {ChunkPos.asLong(0, 0)})));
        region.getChunk(0, 0).setStartForStructure(structure, start);
    }

    private boolean place(int x, int y, int z, BlockState state) {
        BlockPos pos = new BlockPos(x, y, z);
        return InPlaceStructureGuard.allowWrite(region, pos, state) && region.setBlock(pos, state, 2);
    }

    @Test
    void openGroundAroundTheHousesIsBuiltOn() {
        int[] placed = {0};
        InPlaceStructureGuard.run(region, this, () -> {
            for (int y = 10; y < 40; y++) if (place(3, y, 3, Blocks.STONE.defaultBlockState())) placed[0]++;
        });
        assertEquals(30, placed[0]);
        assertTrue(region.getBlockState(new BlockPos(3, 39, 3)).is(Blocks.STONE));
        assertTrue(GONE.isEmpty());
    }

    @Test
    void aPathIsNotAndTheBuildIsUndoneAndTold() {
        var made = new ArrayList<BlockEntity>();
        InPlaceStructureGuard.run(region, this, () -> {
            for (int y = 10; y < 13; y++) place(0, y, 3, Blocks.STONE.defaultBlockState());
            place(10, 10, 3, told.defaultBlockState());
            BlockPos core = new BlockPos(0, 20, 4);
            assertTrue(!place(0, 20, 4, told.defaultBlockState()));
            for (int i = 0; i < 2; i++) made.add(InPlaceStructureGuard.refusedTile(region, core, s -> new SignBlockEntity(core, Blocks.OAK_SIGN.defaultBlockState()) {
                @Override public BlockState getBlockState() { return s; }
            }));
            for (int y = 11; y < 40; y++) place(10, y, 3, Blocks.STONE.defaultBlockState());
        });
        assertSame(made.get(0), made.get(1), "the generator sets up one tile entity and hands on the same");
        assertEquals(List.of("10, 10, 3 placed", "0, 20, 4 refused"), GONE);
        assertTrue(region.getBlockState(new BlockPos(10, 10, 3)).isAir());
        assertNull(InPlaceStructureGuard.refusedAt(region, new BlockPos(0, 20, 4)));
    }

    @Test
    void aGeneratorIsStoppedOnceItsBuildIsLost() {
        class Notes {
            final List<String> built = new ArrayList<>();
            boolean working;
        }
        var notes = new Notes();
        InPlaceStructureGuard.run(region, notes, () -> InPlaceStructureGuard.generating(notes, () -> {
            notes.working = true;
            for (int y = 10; y < 40; y++) place(10, y, 3, Blocks.STONE.defaultBlockState());
            for (int y = 10; y < 40; y++) place(0, y, 3, Blocks.STONE.defaultBlockState());
            notes.built.add("a tower");
            notes.working = false;
        }));
        assertTrue(notes.built.isEmpty(), "what never stands is not noted down");
        assertTrue(!notes.working, "a flag for the time of the run is cleared");
        assertTrue(region.getBlockState(new BlockPos(10, 10, 3)).isAir());
    }

    @Test
    void onlyTheModsOwnCallIsStopped() {
        class Flag {
            boolean on;
        }
        var flag = new Flag();
        int[] after = {0};
        InPlaceStructureGuard.run(region, flag, () -> {
            flag.on = true; // another thread's run, before this one has the lock
            InPlaceStructureGuard.generating(flag, () -> flag.on = false);
            for (int y = 10; y < 40; y++) place(0, y, 3, Blocks.STONE.defaultBlockState());
            after[0]++;
        });
        assertEquals(1, after[0]);
        assertTrue(!flag.on, "a run that was not stopped keeps its flags as it left them");
    }

    @Test
    void whatABlockWritesWhenToldStopsNothing() {
        // three refused builds: the call is kept; the callback of the refused core writes past both thresholds
        onGone = () -> {
            for (int y = 10; y < 40; y++) place(0, y, 5, Blocks.STONE.defaultBlockState());
        };
        InPlaceStructureGuard.run(region, this, () -> InPlaceStructureGuard.generating(this, () -> {
            place(0, 20, 4, told.defaultBlockState());
            InPlaceStructureGuard.refusedTile(region, new BlockPos(0, 20, 4), s -> new SignBlockEntity(new BlockPos(0, 20, 4), Blocks.OAK_SIGN.defaultBlockState()));
            place(10, 10, 3, Blocks.STONE.defaultBlockState());
        }));
        assertEquals(1, GONE.size());
        assertTrue(region.getBlockState(new BlockPos(10, 10, 3)).is(Blocks.STONE), "kept");
    }

    @Test
    void theStopOfARunAroundAnotherLeavesNothingBehind() {
        var stop = new StoppedRun("a run around it");
        assertSame(stop, org.junit.jupiter.api.Assertions.assertThrows(StoppedRun.class, () -> InPlaceStructureGuard.run(region, this, () -> {
            assertTrue(!place(0, 20, 4, Blocks.STONE.defaultBlockState()));
            throw stop;
        })));
        assertNull(InPlaceStructureGuard.refusedAt(region, new BlockPos(0, 20, 4)), "no journal is left on the thread");
        assertTrue(place(0, 20, 4, Blocks.STONE.defaultBlockState()));
    }

    @Test
    void theOtherListenersOfAnEventStillRun() {
        int[] done = {0};
        InPlaceStructureGuard.run(region, "populate events", () -> {
            for (int y = 10; y < 40; y++) place(0, y, 3, Blocks.STONE.defaultBlockState());
            done[0]++;
        });
        assertEquals(1, done[0]);
    }

    @Test
    void anEventBeforeTheStructuresLeavesTheWholeBoxAlone() {
        InPlaceStructureGuard.run(region, "populate events", () -> assertTrue(!place(3, 10, 3, Blocks.STONE.defaultBlockState())));
    }

    @Test
    void aNeighbourWhoseHousesAreStillToComeIsNoOpenGround() {
        region.blocks.put(new BlockPos(-3, 9, 3), Blocks.GRAVEL.defaultBlockState());
        var piece = new BoundingBox(-8, 5, 0, 7, 40, 15);
        var structure = region.getChunk(0, 0).getAllReferences().keySet().iterator().next();
        region.getChunk(0, 0).setStartForStructure(structure, new StructureStart(structure, new ChunkPos(0, 0), 0, new PiecesContainer(List.of(new House(piece)))));
        InPlaceStructureGuard.run(region, this, () -> assertTrue(!place(-3, 10, 3, Blocks.STONE.defaultBlockState())));
    }
}
