package org.kylebeep.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.ChestType;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Beta 1.7.3 writes that waited for their chunk: the direction the game took from the walls is judged where the block is placed, a written one is kept. */
class WaitingFrontsB173Test {
    private static final BlockPos POS = new BlockPos(0, 64, 0);

    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    private static LevelReader stoneAt(BlockPos... stones) {
        Map<BlockPos, BlockState> blocks = new HashMap<>();
        for (BlockPos p : stones) blocks.put(p, Blocks.STONE.defaultBlockState());
        return (LevelReader) Proxy.newProxyInstance(WaitingFrontsB173Test.class.getClassLoader(), new Class<?>[] {LevelReader.class}, (proxy, method, args) -> switch (method.getName()) {
            case "getBlockState" -> blocks.getOrDefault(args[0], Blocks.AIR.defaultBlockState());
            case "hasChunkAt" -> true;
            default -> method.isDefault() ? InvocationHandler.invokeDefault(proxy, method, args) : null;
        });
    }

    private static BlockState settled(BlockState state, boolean fromWalls) {
        return DeferredGenWrites.settleIntercepted(stoneAt(POS.west()), POS, state, fromWalls);
    }

    @Test
    void frontsWithoutADirectionTurnFromTheTerrain() {
        assertEquals(Direction.EAST, settled(Blocks.FURNACE.defaultBlockState(), true).getValue(BlockStateProperties.HORIZONTAL_FACING));
        assertEquals(Direction.EAST, settled(Blocks.DISPENSER.defaultBlockState(), true).getValue(BlockStateProperties.FACING));
        assertEquals(Direction.EAST, settled(Blocks.CHEST.defaultBlockState(), true).getValue(BlockStateProperties.HORIZONTAL_FACING));
    }

    @Test
    void aWrittenFacingAndAPairStay() {
        BlockState furnace = Blocks.FURNACE.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.WEST);
        assertSame(furnace, settled(furnace, false));
        BlockState half = Blocks.CHEST.defaultBlockState().setValue(BlockStateProperties.CHEST_TYPE, ChestType.LEFT);
        assertSame(half, settled(half, true));
        assertSame(half, settled(half, false));
    }

    @Test
    void aTorchOnNothingTakesTheWall() {
        assertEquals(Blocks.WALL_TORCH, settled(Blocks.TORCH.defaultBlockState(), false).getBlock());
        BlockState torch = Blocks.TORCH.defaultBlockState();
        assertSame(torch, DeferredGenWrites.settleIntercepted(stoneAt(POS.below(), POS.west()), POS, torch, false), "it stands: written so");
    }
}
