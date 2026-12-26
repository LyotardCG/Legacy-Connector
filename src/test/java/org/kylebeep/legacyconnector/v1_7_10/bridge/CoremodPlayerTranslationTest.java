package org.kylebeep.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;
import org.junit.jupiter.api.Test;

/**
 * A coremod that replaced the one call of {@code RenderPlayer.renderLivingAt} (the translation and scale of the player model, #151): the loader swaps the
 * method in place and keys the hook {@code swapped:}. The modern player renderer never calls the shim's method, so the place asks for that key too.
 */
class CoremodPlayerTranslationTest {
    private static final String KEY = "net/minecraft/client/renderer/entity/RenderPlayer.func_77039_a(Lnet/minecraft/entity/EntityLivingBase;DDD)V"
            + "#replace:func_77039_a(Lnet/minecraft/client/entity/AbstractClientPlayer;DDD)V";
    private static final String HOOK = "\tmod/Hooks\trenderLivingAt\t(Lnet/minecraft/client/renderer/entity/RenderPlayer;Lnet/minecraft/client/entity/AbstractClientPlayer;DDD)V";

    @Test
    void theSwappedHookIsTaken() {
        CoremodHookIndex index = new CoremodHookIndex();
        index.add(CoremodSites.SWAPPED + KEY + HOOK);
        Set<CoremodSites.Listed> earlier = Collections.newSetFromMap(new IdentityHashMap<>());
        assertTrue(index.take(new String[] {KEY}, earlier).isEmpty());
        assertEquals(1, index.take(new String[] {KEY, CoremodSites.SWAPPED + KEY}, earlier).size());
    }

    @Test
    void thePlaceAsksForBothKeys() throws Exception {
        String source = java.nio.file.Files.readString(java.nio.file.Path.of("src/main/java/org/kylebeep/legacyconnector/v1_7_10/bridge/CoremodSites.java"));
        assertTrue(source.replaceAll("\"\\s*\\+\\s*\"", "").contains("PLAYER_TRANSLATION_KEY = \"" + KEY + "\""));
        assertTrue(source.contains("PLAYER_TRANSLATION_KEY, SWAPPED + PLAYER_TRANSLATION_KEY"));
    }
}
