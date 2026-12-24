package org.kylepitcock.legacyconnector.v1_12_2;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * The alias models Assets1122 writes into the minecraft namespace of the generated pack (a 1.12 model name whose only content is the renamed vanilla
 * model as its parent) must never replace a model 1.21.1 still has under that name, and must name one that exists: an alias
 * {@code repeater_1tick -> repeater} replaced vanilla's one-tick repeater with a model whose parent does not exist.
 */
class VanillaModelAliases1122Test {
    @BeforeAll static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    private static boolean vanillaModel(String path) {
        return VanillaModelAliases1122Test.class.getClassLoader().getResource("assets/minecraft/models/block/" + path + ".json") != null;
    }

    @Test
    void aliasesNeverShadowALiveVanillaModelAndNameOneThatExists() throws Exception {
        assumeTrue(vanillaModel("stone"), "the Minecraft client resources are not on the test classpath");
        var f = Assets1122.class.getDeclaredField("VANILLA_MODEL_ALIASES");
        f.setAccessible(true);
        List<String> wrong = new ArrayList<>();
        for (String[] r : (String[][]) f.get(null)) {
            if (vanillaModel(r[0])) wrong.add(r[0] + " is a 1.21.1 model");
            if (!vanillaModel(r[1])) wrong.add(r[0] + " -> " + r[1] + ": no such 1.21.1 model");
        }
        assertEquals(List.of(), wrong);
    }
}
