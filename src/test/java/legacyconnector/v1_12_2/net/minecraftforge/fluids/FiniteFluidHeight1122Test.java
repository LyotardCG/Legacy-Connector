package legacyconnector.v1_12_2.net.minecraftforge.fluids;

import static org.junit.jupiter.api.Assertions.*;

import java.lang.reflect.Proxy;
import java.util.List;
import legacyconnector.v1_12_2.net.minecraft.block.material.Material;
import legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.world.IBlockAccess;
import legacyconnector.v1_12_2.net.minecraft.world.World;
import net.minecraft.world.level.LevelAccessor;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** A finite fluid leaves the world at the world's own bottom and top (Forge 1.12.2: y 0 and World.getHeight()), not at 0 and 256. */
class FiniteFluidHeight1122Test {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), java.util.Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    /** A fluid with something it cannot enter on every side. */
    private static final class Enclosed extends BlockFluidFinite {
        Enclosed(String name, int density) {
            super(new Fluid(name, null, null).setDensity(density), Material.WATER);
        }

        @Override
        public int getQuantaValue(IBlockAccess world, BlockPos pos) {
            return -1;
        }
    }

    private static final class Tall extends World {
        private final IBlockState state;
        private final int bottom, top;
        BlockPos emptied;

        Tall(IBlockState state, int bottom, int top) {
            super((LevelAccessor) Proxy.newProxyInstance(LevelAccessor.class.getClassLoader(), new Class<?>[] {LevelAccessor.class}, (proxy, method, args) -> {
                if (method.getReturnType() == boolean.class) return false;
                if (method.getReturnType() == int.class) return 0;
                if (method.getReturnType() == long.class) return 0L;
                return null;
            }));
            this.state = state;
            this.bottom = bottom;
            this.top = top;
        }

        @Override
        public IBlockState getBlockState(BlockPos pos) {
            return state;
        }

        @Override
        public int mcc$buildBottom() {
            return bottom;
        }

        @Override
        public int getHeight() {
            return top;
        }

        @Override
        public boolean setBlockToAir(BlockPos pos) {
            emptied = pos;
            return true;
        }
    }

    private static boolean stays(BlockFluidFinite fluid, int bottom, int top, int y) {
        Tall world = new Tall(fluid.getDefaultState(), bottom, top);
        int left = fluid.tryToFlowVerticallyInto(world, new BlockPos(3, y, 5), 8);
        assertEquals(left == 0, world.emptied != null);
        return left == 8;
    }

    @Test
    void aLiquidStaysBetweenTheWorldsBottomAndTop() {
        var honey = new Enclosed("finite_height_honey", 1500);
        assertTrue(stays(honey, -64, 320, 70));
        assertTrue(stays(honey, -64, 320, 260), "above the old top");
        assertTrue(stays(honey, -64, 320, -30), "under the old bottom");
        assertTrue(stays(honey, -64, 320, -63));
        assertFalse(stays(honey, -64, 320, -64), "nothing holds it on the lowest layer, as on y 0 in 1.12.2");
        assertFalse(stays(honey, 0, 256, 0));
    }

    @Test
    void aGasLeavesAtTheTop() {
        var gas = new Enclosed("finite_height_gas", -100);
        assertTrue(stays(gas, -64, 320, 260));
        assertTrue(stays(gas, -64, 320, 318));
        assertFalse(stays(gas, -64, 320, 319));
        assertFalse(stays(gas, 0, 256, 255));
    }
}
