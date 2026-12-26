package org.kylebeep.legacyconnector.vb1_7_3;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.vb1_7_3.net.minecraft.client.texture.TextureManager;
import legacyconnector.vb1_7_3.net.minecraft.entity.player.ClientPlayerEntity;
import org.junit.jupiter.api.Test;

/** A class name from the server is looked at before the class runs any code. */
class PlayerClassNameB173Test {
    static boolean initialised;

    static class Other {
        static {
            initialised = true;
        }
    }

    @Test
    void onlyAPlayerClassIsUsed() throws Exception {
        ClassLoader loader = getClass().getClassLoader();
        assertNull(PlayerClassOverridesB173.playerClass(Other.class.getName(), loader));
        assertFalse(initialised, "not initialised by the check");
        assertNull(PlayerClassOverridesB173.playerClass("java.lang.String", loader));
        assertNull(PlayerClassOverridesB173.playerClass(ClientPlayerEntity.class.getName(), loader), "the layer's own");
        assertThrows(ClassNotFoundException.class, () -> PlayerClassOverridesB173.playerClass("no.such.Player", loader));
        Class<?> own = Class.forName("betaplayermod.FlyingPlayer", false, loader);
        assertEquals(own, PlayerClassOverridesB173.playerClass("betaplayermod.FlyingPlayer", loader));
    }

    @Test
    void theServersTextureNamesAreBounded() {
        try {
            for (int i = 0; i < 5000; i++) TextureManager.mcc$remoteOverride("t" + i, "p");
            assertEquals(1024, TextureManager.overrides().size());
            TextureManager.mcc$remoteOverride("t3", "q");
            assertEquals("q", TextureManager.override("t3"), "a known name still changes");
            TextureManager.mcc$remoteOverride("t3", "");
            TextureManager.mcc$remoteOverride("new", "p");
            assertEquals("p", TextureManager.override("new"));
        } finally {
            for (String key : TextureManager.overrides().keySet()) TextureManager.mcc$remoteOverride(key, "");
        }
        assertTrue(TextureManager.overrides().isEmpty());
    }
}
