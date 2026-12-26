package org.kylebeep.legacyconnector.v1_12_2.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.lang.reflect.Proxy;
import java.util.List;
import legacyconnector.v1_12_2.net.minecraft.init.Blocks;
import legacyconnector.v1_12_2.net.minecraft.world.World;
import legacyconnector.v1_12_2.net.minecraftforge.common.MinecraftForge;
import legacyconnector.v1_12_2.net.minecraftforge.event.terraingen.ChunkGeneratorEvent;
import legacyconnector.v1_12_2.net.minecraftforge.fml.common.eventhandler.Event;
import legacyconnector.v1_12_2.net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.PalettedContainer;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.chunk.UpgradeData;
import net.minecraft.world.ticks.ProtoChunkTicks;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** ReplaceBiomeBlocks hands a vanilla dimension's bare terrain over in the legacy layout and writes back what a handler changed, nothing else. */
class SurfaceEvent1122Test {
    @BeforeAll
    static void bootstrap() throws Exception {
        PopulationEvents1122Test.bootstrap();
    }

    public static final class Handler {
        final boolean deny;

        Handler(boolean deny) {
            this.deny = deny;
        }

        @SubscribeEvent
        public void surface(ChunkGeneratorEvent.ReplaceBiomeBlocks e) {
            assertEquals(2, e.getX());
            assertEquals(3, e.getZ());
            var primer = e.getPrimer();
            assertSame(Blocks.STONE, primer.getBlockState(1, 10, 2).getBlock());
            assertSame(Blocks.AIR, primer.getBlockState(1, 40, 2).getBlock());
            primer.setBlockState(1, 10, 2, Blocks.GOLD_BLOCK.getDefaultState());
            primer.setBlockState(3, 5, 4, Blocks.AIR.getDefaultState());
            if (deny) e.setResult(Event.Result.DENY);
        }
    }

    /** Stone from -64 to 31 with one deepslate block (unknown to the legacy game) at 0,20,0. */
    private static ProtoChunk terrain() {
        var stone = net.minecraft.world.level.block.Blocks.STONE.defaultBlockState();
        var sections = new LevelChunkSection[24];
        for (int i = 0; i < sections.length; i++) {
            BlockState fill = i < 6 ? stone : net.minecraft.world.level.block.Blocks.AIR.defaultBlockState();
            sections[i] = new LevelChunkSection(new PalettedContainer<>(Block.BLOCK_STATE_REGISTRY, fill, PalettedContainer.Strategy.SECTION_STATES), null);
        }
        sections[5].setBlockState(0, 4, 0, net.minecraft.world.level.block.Blocks.DEEPSLATE.defaultBlockState());
        return new ProtoChunk(new ChunkPos(2, 3), UpgradeData.EMPTY, sections, new ProtoChunkTicks<>(), new ProtoChunkTicks<>(),
                LevelHeightAccessor.create(-64, 384), null, null);
    }

    private static boolean post(ProtoChunk chunk, boolean deny) {
        World world = new World((LevelAccessor) Proxy.newProxyInstance(LevelAccessor.class.getClassLoader(), new Class<?>[] {LevelAccessor.class},
                (proxy, method, args) -> method.getReturnType() == boolean.class ? (Object) false : method.getReturnType() == int.class ? (Object) 0
                        : method.getReturnType() == long.class ? (Object) 0L : null)) {};
        var handler = new Handler(deny);
        MinecraftForge.EVENT_BUS.register(handler);
        try {
            return TerrainEvents1122.postSurface(world, chunk, 2, 3, null);
        } finally {
            MinecraftForge.EVENT_BUS.unregister(handler);
        }
    }

    @Test
    void onlyTheHandlersChangesAreWrittenBack() {
        ProtoChunk before = terrain(), chunk = terrain();
        assertEquals(false, post(chunk, false));
        int changed = 0;
        var pos = new BlockPos.MutableBlockPos();
        for (int x = 32; x < 48; x++) for (int z = 48; z < 64; z++) for (int y = -64; y < 320; y++) {
            if (chunk.getBlockState(pos.set(x, y, z)) != before.getBlockState(pos)) changed++;
        }
        assertEquals(2, changed);
        assertSame(net.minecraft.world.level.block.Blocks.GOLD_BLOCK, chunk.getBlockState(new BlockPos(33, 10, 50)).getBlock());
        assertEquals(true, chunk.getBlockState(new BlockPos(35, 5, 52)).isAir());
        assertSame(net.minecraft.world.level.block.Blocks.DEEPSLATE, chunk.getBlockState(new BlockPos(32, 20, 48)).getBlock());
    }

    @Test
    void aDeniedSurfaceIsReported() {
        assertEquals(true, post(terrain(), true));
    }

    public static final class Floor {
        @SubscribeEvent
        public void surface(ChunkGeneratorEvent.ReplaceBiomeBlocks e) {
            for (int y = 0; y < 8; y++) e.getPrimer().setBlockState(1, y, 2, legacyconnector.v1_12_2.net.minecraft.init.Blocks.BEDROCK.getDefaultState());
        }
    }

    /** A handler that redoes a column with a copy of the old routine lays the old floor too: not in a world that goes on below it. */
    @Test
    void theOldFloorIsNotLaidInADeepWorld() {
        ProtoChunk chunk = terrain();
        var handler = new Floor();
        MinecraftForge.EVENT_BUS.register(handler);
        try {
            World world = new World((LevelAccessor) Proxy.newProxyInstance(LevelAccessor.class.getClassLoader(), new Class<?>[] {LevelAccessor.class},
                    (proxy, method, args) -> method.getReturnType() == boolean.class ? (Object) false : method.getReturnType() == int.class ? (Object) 0
                            : method.getReturnType() == long.class ? (Object) 0L : null)) {};
            TerrainEvents1122.postSurface(world, chunk, 2, 3, null);
        } finally {
            MinecraftForge.EVENT_BUS.unregister(handler);
        }
        for (int y = 0; y < 8; y++) {
            assertSame(y < 5 ? net.minecraft.world.level.block.Blocks.STONE : net.minecraft.world.level.block.Blocks.BEDROCK,
                    chunk.getBlockState(new BlockPos(33, y, 50)).getBlock(), "y " + y);
        }
    }
}
