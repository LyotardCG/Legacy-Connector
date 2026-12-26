package org.kylebeep.legacyconnector.core.crossversion;

import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * A 1.12.2 add-on putting its dispenser behaviour, a subclass of a 1.7.10 mod's behaviour (Incorporeal's red string root extending 1.7.10
 * Botania's {@code BehaviourSeeds}), into 1.12.2's registry: the erased {@code putObject(Object, Object)} keeps it as a 1.12.2 behaviour
 * instead of failing the cast to 1.12.2's interface.
 */
class CrossDispenserTest {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.DEDICATED_SERVER);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), java.util.Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    @Test
    @SuppressWarnings({"rawtypes", "unchecked"})
    void anotherVersionsBehaviourIsKeptAsThisVersionsOne() {
        legacyconnector.v1_7_10.net.minecraft.dispenser.IBehaviorDispenseItem found = (source, stack) -> stack;
        var registry = new org.kylebeep.legacyconnector.v1_12_2.bridge.Dispensers1122.Registry();
        var key = new Object(); // no item: nothing to install on the modern dispenser
        ((legacyconnector.v1_12_2.net.minecraft.util.registry.RegistrySimple) registry).putObject(key, found);
        assertInstanceOf(legacyconnector.v1_12_2.net.minecraft.dispenser.IBehaviorDispenseItem.class, registry.iterator().next());
    }

    /** Bootstrap registered the water bucket's as a subclass of the default behaviour, and a mod casts it to that (Nuclear Tech Mod, in its preInit). */
    @Test
    void theGamesOwnBehaviourIsADefaultBehaviour() {
        var modern = net.minecraft.world.level.block.DispenserBlock.DISPENSER_REGISTRY.get(net.minecraft.world.item.Items.WATER_BUCKET);
        var old = org.kylebeep.legacyconnector.v1_7_10.bridge.DispenserBridge.fromModern(modern);
        var behavior = assertInstanceOf(legacyconnector.v1_7_10.net.minecraft.dispenser.BehaviorDefaultDispenseItem.class, old);
        assertSame(modern, org.kylebeep.legacyconnector.v1_7_10.bridge.DispenserBridge.toModern(behavior));
        var stack = new legacyconnector.v1_7_10.net.minecraft.item.ItemStack(legacyconnector.v1_7_10.net.minecraft.init.Items.water_bucket);
        // a dispenser without a world: the default's sound and particles would ask it for one
        var source = (legacyconnector.v1_7_10.net.minecraft.dispenser.IBlockSource) java.lang.reflect.Proxy.newProxyInstance(getClass().getClassLoader(),
                new Class<?>[] {legacyconnector.v1_7_10.net.minecraft.dispenser.IBlockSource.class},
                (p, m, args) -> m.getReturnType() == int.class ? (Object) 3 : m.getReturnType() == double.class ? (Object) 0.5D : null);
        assertSame(stack, behavior.dispense(source, stack));
        assertTrue(legacyconnector.v1_12_2.net.minecraft.dispenser.BehaviorDefaultDispenseItem.class
                .isAssignableFrom(org.kylebeep.legacyconnector.v1_12_2.bridge.Dispensers1122.ModernBehavior.class));
    }
}
