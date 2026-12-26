package legacyconnector.v1_7_10.net.minecraft.world;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.lang.reflect.Proxy;
import java.util.List;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** 1.7.10's {@code World.getTopBlock}, which went up from y 63 to the first air, and the ground level a provider takes from its world type. */
class WorldTopBlock1710Test {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), java.util.Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    /** A world of one column: stone up to {@code ground}, then the given blocks. */
    private static World column(int ground, Block... above) {
        return new World((LevelAccessor) Proxy.newProxyInstance(LevelAccessor.class.getClassLoader(), new Class<?>[] {LevelAccessor.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "getBlockState" -> {
                        int y = ((net.minecraft.core.BlockPos) args[0]).getY();
                        yield (y <= ground ? Blocks.STONE : y - ground <= above.length ? above[y - ground - 1] : Blocks.AIR).defaultBlockState();
                    }
                    case "getHeight" -> args == null || args.length == 0 ? 256 : ground + above.length + 1;
                    case "getMaxBuildHeight" -> 256;
                    default -> method.getReturnType() == boolean.class ? (Object) false : method.getReturnType() == int.class ? (Object) 0 : null;
                })) {};
    }

    @Test
    void theTopBlockIsTheOneUnderTheFirstAirFrom63() {
        var stone = legacyconnector.v1_7_10.net.minecraft.init.Blocks.stone;
        var air = legacyconnector.v1_7_10.net.minecraft.init.Blocks.air;
        assertEquals(stone, column(70).getTopBlock(3, 5));
        assertEquals(stone, column(70, Blocks.AIR, Blocks.AIR, Blocks.OAK_LEAVES).getTopBlock(3, 5)); // under a tree
        assertEquals(stone, column(63).getTopBlock(3, 5));
        assertEquals(air, column(50).getTopBlock(3, 5)); // lower ground was not looked for
    }

    @Test
    void theGroundLevelIsTheWorldTypes() {
        var provider = new WorldProviderSurface();
        assertEquals(64, provider.getAverageGroundLevel());
        provider.terrainType = WorldType.FLAT;
        assertEquals(4, provider.getAverageGroundLevel());
    }
}
