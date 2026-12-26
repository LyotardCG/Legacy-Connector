package org.kylebeep.legacyconnector.v1_12_2;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * The models of old names Assets1122 writes into the minecraft namespace of the generated pack (a parent of today and the old model's textures) must never replace a model 1.21.1 still has under that name, and must name one that exists: an alias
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
        return VanillaModelAliases1122Test.class.getClassLoader().getResource("assets/minecraft/models/" + path + ".json") != null;
    }

    @Test
    void aliasesNeverShadowALiveVanillaModelAndNameOneThatExists() throws Exception {
        assumeTrue(vanillaModel("block/stone"), "the Minecraft client resources are not on the test classpath");
        var f = Assets1122.class.getDeclaredField("VANILLA_MODEL_NAMES");
        f.setAccessible(true);
        List<String> wrong = new ArrayList<>();
        var names = (java.util.Map<?, ?>) f.get(null);
        assertTrue(names.containsKey("block/magma") && !names.containsKey("block/grass"), "the table was not read");
        for (var e : names.entrySet()) {
            String name = (String) e.getKey(), parent = ((String) e.getValue()).split("\t")[0];
            if (vanillaModel(name)) wrong.add(name + " is a 1.21.1 model");
            // the parent may be an old name with textures of its own, which is a file of the same pack
            if (!vanillaModel(parent) && !names.containsKey(parent) && !parent.startsWith("builtin/")) wrong.add(name + " -> " + parent + ": no such 1.21.1 model");
        }
        assertEquals(List.of(), wrong);
    }

    /** A mod's own blockstate names the magma block's model as 1.12.2 called it (#717), items and the flattened blocks are renamed the same way. */
    @Test
    void theRenamedModelsAreCovered() {
        var names = Assets1122.VANILLA_MODEL_NAMES;
        assertEquals("block/cube_all\tall=block/magma", names.get("block/magma"));
        assertTrue(names.size() > 400, "only " + names.size() + " renamed models");
        // a mod's item model may have the splash potion's as its parent
        assertEquals("item/generated\tlayer0=item/potion_overlay,layer1=item/splash_potion", names.get("item/bottle_splash"));
        assertEquals("block/repeater_1tick_on_locked", names.get("block/repeater_on_1tick_locked"));
    }
}
