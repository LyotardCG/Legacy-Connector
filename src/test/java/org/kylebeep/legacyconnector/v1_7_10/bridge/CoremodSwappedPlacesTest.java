package org.kylebeep.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.IdentityHashMap;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * Places in the modern game whose legacy method does nothing but what a coremod's hook replaces: the loader swaps such a method in place on the shim and
 * keys the hook {@code swapped:}. The modern game never calls the shim's method, so these places ask for that key too.
 */
class CoremodSwappedPlacesTest {
    private static final String BRIDGE = "src/main/java/org/kylebeep/legacyconnector/";

    @ParameterizedTest
    @CsvSource({
        "v1_7_10/bridge/CoremodSites, BLOCK_EXPLODED, func_149723_a",
        "v1_7_10/bridge/CoremodSites, FAR_DESPAWN, func_70692_ba",
        "v1_7_10/bridge/CoremodSites, PLAYER_HURT_SOUND, func_70621_aR",
        "v1_7_10/bridge/CoremodSitesWorld, INVISIBLE_TO, func_98034_c",
        "v1_7_10/bridge/CoremodSitesMobs, VILLAGER_SOUND, func_70621_aR",
        "v1_12_2/bridge/CoremodSitesMore1122, GRAVITY_THROWABLE, func_70185_h",
        "v1_12_2/bridge/CoremodSitesMore1122, FIRE_TICK, func_149738_a",
        "v1_12_2/bridge/CoremodSitesGame1122b, MINECART_CHEST_SIZE, func_70302_i_",
        "v1_12_2/bridge/CoremodSitesGame1122, CHEST_SIZE, func_70302_i_",
        "v1_12_2/bridge/CoremodSitesGame1122, CHEST_STACK_LIMIT, func_70297_j_",
        "v1_12_2/bridge/CoremodSitesGame1122, CART_STACK_LIMIT, func_70297_j_",
        "v1_12_2/client/CoremodSitesRender1122, ITEM_ENTITY_COUNT, func_177078_a",
    })
    void thePlaceAsksForTheSwappedKeyToo(String file, String site, String method) throws Exception {
        String source = Files.readString(Path.of(BRIDGE + file + ".java"));
        int at = source.indexOf("public static final Site " + site + " =");
        assertTrue(at >= 0, site);
        int next = source.indexOf("public static final Site ", at + 1);
        String declaration = source.substring(at, next < 0 ? source.length() : next);
        assertTrue(declaration.matches("(?s).*(withSwapped\\(|SWAPPED \\+).*" + method + ".*"), declaration);
    }

    @Test
    void theContainerStackLimitsAskForTheSwappedKeyToo() throws Exception {
        String source = Files.readString(Path.of(BRIDGE + "v1_12_2/bridge/CoremodSitesGame1122b.java"));
        assertTrue(source.contains("CoremodSites.withSwapped(MC + owner + \".func_70297_j_()I#const:64\")"));
    }

    @Test
    void bothFormsReachTheHookOnce() {
        String key = "net/minecraft/entity/EntityLiving.func_70692_ba()Z#const:1";
        assertArrayEquals(new String[] {key, "swapped:" + key}, CoremodSites.withSwapped(key));
        CoremodHookIndex index = new CoremodHookIndex();
        index.add("swapped:" + key + "\tmod/Hooks\tdespawns\t(Lnet/minecraft/entity/EntityLiving;)Z");
        index.add(key + "\tmod/Hooks\tdespawns\t(Lnet/minecraft/entity/EntityLiving;)Z");
        assertEquals(1, index.take(CoremodSites.withSwapped(key), Collections.newSetFromMap(new IdentityHashMap<>())).size());
    }
}
