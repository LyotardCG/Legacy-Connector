package org.kylepitcock.legacyconnector.vb1_7_3.client;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Beta client mods' commands on a modern server: a numeric-id {@code /give} becomes the modern syntax for the item the id is hosted as. */
class ChatClientB173Test {
    @BeforeAll static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();net.minecraft.server.Bootstrap.bootStrap();
        org.kylepitcock.legacyconnector.vb1_7_3.VanillaB173.init();
    }

    @Test void aBetaGiveNamesTheModernItem() {
        assertEquals("/give Dev minecraft:stone 64", ChatClientB173.command("/give Dev 1 64", null));
        assertEquals("/give Dev minecraft:stone 1", ChatClientB173.command("/give Dev 1", null));
    }

    @Test void metadataPicksTheFlattenedVariant() {
        // Beta wool 35:14 is red wool
        assertEquals("/give Dev minecraft:red_wool 3", ChatClientB173.command("/give Dev 35 3 14", null));
    }

    @Test void aDamagedToolKeepsItsDamage() {
        String cmd = ChatClientB173.command("/give Dev 276 1 10", null);
        assertTrue(cmd.startsWith("/give Dev minecraft:diamond_sword["), cmd);
        assertTrue(cmd.contains("minecraft:damage=10"), cmd);
        assertTrue(cmd.endsWith("] 1"), cmd);
    }

    @Test void otherCommandsAndUnknownIdsAreSentUnchanged() {
        assertEquals("/give Dev minecraft:stone 2", ChatClientB173.command("/give Dev minecraft:stone 2", null));
        assertEquals("/time set 0", ChatClientB173.command("/time set 0", null));
        assertEquals("/give Dev 31999 1", ChatClientB173.command("/give Dev 31999 1", null));
    }
}
