package org.kylebeep.legacyconnector.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.lang.ref.WeakReference;
import java.util.List;
import java.util.Map;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.LevelAccessor;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** A legacy world view kept by a mod's object must not keep the generation region (with all its chunks) in memory. */
class RegionRefTest {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    private static WorldGenRegion region() throws ReflectiveOperationException {
        var f = sun.misc.Unsafe.class.getDeclaredField("theUnsafe");
        f.setAccessible(true);
        return (WorldGenRegion) ((sun.misc.Unsafe) f.get(null)).allocateInstance(WorldGenRegion.class);
    }

    private static boolean collected(WeakReference<?> ref) throws InterruptedException {
        for (int i = 0; i < 50 && ref.get() != null; i++) {
            System.gc();
            Thread.sleep(20);
        }
        return ref.get() == null;
    }

    @Test
    void theViewOf1122LetsItsRegionGo() throws Exception {
        WorldGenRegion region = region();
        var view = org.kylebeep.legacyconnector.v1_12_2.bridge.WorldBridge1122.wrap((LevelAccessor) region);
        var ref = new WeakReference<>(region);
        assertSame(region, view.mcc$access());
        assertSame(view, org.kylebeep.legacyconnector.v1_12_2.bridge.WorldBridge1122.wrap((LevelAccessor) region));
        region = null;
        System.gc();
        assertNotNull(ref.get(), "the generating thread keeps its region");
        org.kylebeep.legacyconnector.v1_12_2.bridge.WorldBridge1122.mcc$releaseRegion();
        org.junit.jupiter.api.Assertions.assertTrue(collected(ref));
        assertNull(view.mcc$access()); // the full level, which this test's region has not
    }

    @Test
    void theViewOf1710LetsItsRegionGo() throws Exception {
        WorldGenRegion region = region();
        var view = legacyconnector.v1_7_10.net.minecraft.world.World.mcc$wrap(region);
        var ref = new WeakReference<>(region);
        assertSame(view, legacyconnector.v1_7_10.net.minecraft.world.World.mcc$wrap(region));
        region = null;
        System.gc();
        assertNotNull(ref.get(), "the generating thread keeps its region");
        legacyconnector.v1_7_10.net.minecraft.world.World.mcc$wrap(region()); // the thread's next region takes its place
        org.junit.jupiter.api.Assertions.assertTrue(collected(ref));
        assertNotNull(view);
    }

    @Test
    void otherAccessorsAreHeld() throws Exception {
        LevelAccessor other = (LevelAccessor) java.lang.reflect.Proxy.newProxyInstance(LevelAccessor.class.getClassLoader(),
                new Class<?>[] {LevelAccessor.class}, (self, m, a) -> null);
        var ref = new RegionRef(other);
        var weak = new WeakReference<>(other);
        other = null;
        System.gc();
        assertNotNull(weak.get());
        assertSame(weak.get(), ref.get());
    }
}
