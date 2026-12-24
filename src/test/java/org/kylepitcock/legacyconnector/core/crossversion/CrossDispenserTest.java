package org.kylepitcock.legacyconnector.core.crossversion;

import static org.junit.jupiter.api.Assertions.assertInstanceOf;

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
        var registry = new org.kylepitcock.legacyconnector.v1_12_2.bridge.Dispensers1122.Registry();
        var key = new Object(); // no item: nothing to install on the modern dispenser
        ((legacyconnector.v1_12_2.net.minecraft.util.registry.RegistrySimple) registry).putObject(key, found);
        assertInstanceOf(legacyconnector.v1_12_2.net.minecraft.dispenser.IBehaviorDispenseItem.class, registry.iterator().next());
    }
}
