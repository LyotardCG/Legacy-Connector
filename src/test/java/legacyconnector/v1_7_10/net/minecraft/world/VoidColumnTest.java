package legacyconnector.v1_7_10.net.minecraft.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.util.List;
import legacyconnector.v1_7_10.net.minecraftforge.common.util.ForgeDirection;
import net.minecraft.world.level.LevelAccessor;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The End's void, as 1.7.10 showed it to a generator: no ground under y=0, and no surface (#307: structures were built at y=0 there). */
class VoidColumnTest {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), java.util.Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    private static World voidRegion() {
        var air = net.minecraft.world.level.block.Blocks.AIR.defaultBlockState();
        return new World((LevelAccessor) Proxy.newProxyInstance(LevelAccessor.class.getClassLoader(), new Class<?>[] {LevelAccessor.class},
                (proxy, method, args) -> method.getName().equals("getBlockState") ? air : method.getReturnType() == boolean.class ? (Object) false
                        : method.getReturnType() == int.class ? (Object) 0 : null)) {};
    }

    @Test
    void aGeneratorSeesNoGroundUnderTheVoid() {
        World world = voidRegion();
        assertTrue(world.isAirBlock(3, -1, 5));
        assertFalse(world.isSideSolid(3, -1, 5, ForgeDirection.UP));
        assertFalse(world.isBlockNormalCubeDefault(3, -1, 5, true));
        assertFalse(world.isBlockFullCube(3, -1, 5));
    }

    @Test
    void theHeightsOfAnEmptyColumnAreTheOldOnes() {
        World world = voidRegion();
        assertEquals(0, world.getHeightValue(3, 5));
        assertEquals(-1, world.getTopSolidOrLiquidBlock(3, 5));
        assertEquals(-1, world.getPrecipitationHeight(3, 5));
    }
}
