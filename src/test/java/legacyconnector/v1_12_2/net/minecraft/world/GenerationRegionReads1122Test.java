package legacyconnector.v1_12_2.net.minecraft.world;

import static org.junit.jupiter.api.Assertions.*;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import net.minecraft.world.level.LevelAccessor;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * Legacy code that runs while a chunk generates reads and writes through the generation region, never the real level (RealLevelGuard
 * reported both sites in the prehistoric1122 and thaumcraft1122 suites): a falling block placed during generation schedules its tick on
 * the region, and a loot container filled during generation keeps its table for the first look on the running level, as vanilla's
 * RandomizableContainer does.
 */
class GenerationRegionReads1122Test {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), java.util.Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    /** A world generating through a region: block access goes to the accessor, and asking for the real level fails the test. */
    private static final class RegionWorld extends World {
        RegionWorld(LevelAccessor access) {
            super(access);
        }

        @Override
        public net.minecraft.world.level.Level mcc$level() {
            throw new AssertionError("the real level was read during generation");
        }
    }

    private static LevelAccessor region(List<String> calls) {
        return (LevelAccessor) Proxy.newProxyInstance(LevelAccessor.class.getClassLoader(), new Class<?>[] {LevelAccessor.class}, (proxy, method, args) -> {
            calls.add(method.getName());
            if (method.getReturnType() == boolean.class) return false;
            if (method.getReturnType() == int.class) return 0;
            if (method.getReturnType() == long.class) return 0L;
            return null;
        });
    }

    @Test
    void fallingBlockPlacedDuringGenerationSchedulesOnTheRegion() {
        List<String> calls = new ArrayList<>();
        var world = new RegionWorld(region(calls));
        var sand = new legacyconnector.v1_12_2.net.minecraft.block.BlockFalling();
        sand.mcc$modern = net.minecraft.world.level.block.Blocks.SAND;
        sand.onBlockAdded(world, new BlockPos(3, 70, 5), sand.getDefaultState());
        assertTrue(calls.contains("scheduleTick"), "the fall tick goes to the region: " + calls);
    }

    @Test
    void lootContainerFilledDuringGenerationKeepsItsTable() {
        var world = new RegionWorld(region(new ArrayList<>()));
        var chest = new legacyconnector.v1_12_2.net.minecraft.tileentity.TileEntityChest();
        chest.setWorld(world);
        var table = new ResourceLocation("genfixture", "chests/ruin");
        chest.setLootTable(table, 42L);
        chest.fillWithLoot(null);
        assertEquals(table.toString(), String.valueOf(chest.getLootTable()), "rolled later, on the running level");
        // reading a slot (1.12 rolls the table there too) does not reach the real level either
        assertTrue(chest.getStackInSlot(0).isEmpty());
    }
}
