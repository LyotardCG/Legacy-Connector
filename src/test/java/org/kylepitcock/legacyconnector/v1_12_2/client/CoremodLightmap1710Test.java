package org.kylepitcock.legacyconnector.v1_12_2.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.lang.reflect.Method;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/**
 * 1.7.10's {@code updateLightmap} as a space mod's coremod patched it (read off the transformed class): the sun brightness call replaced by a hook, and the
 * finished red, green and blue each multiplied by a hook's factor. The hook list keys the three factors by the {@code fconst_0} before them; each 1.7.10
 * tint place takes its own channel only ({@code =} keys), and the brightness hook is taken by the key 1.12.2's place has too.
 */
class CoremodLightmap1710Test {
    private static final String LM = "net/minecraft/client/renderer/EntityRenderer.func_78472_g(F)V#";
    private static final String W = "(Lnet/minecraft/world/World;)F";

    @Test
    void theLightmapHooksLandOnTheirPlaces() throws Exception {
        Class<?> indexClass = Class.forName("org.kylepitcock.legacyconnector.v1_7_10.bridge.CoremodHookIndex");
        var ctor = indexClass.getDeclaredConstructor();
        ctor.setAccessible(true);
        Object index = ctor.newInstance();
        Method add = indexClass.getDeclaredMethod("add", String.class);
        add.setAccessible(true);
        add.invoke(index, LM + "replace:func_72971_b(F)F\tmod/WorldUtil\tgetWorldBrightness\t(Lnet/minecraft/client/multiplayer/WorldClient;)F");
        add.invoke(index, LM + "after:fconst_0\tmod/WorldUtil\tgetColorRed\t" + W);
        add.invoke(index, LM + "after:fconst_0@2\tmod/WorldUtil\tgetColorGreen\t" + W);
        add.invoke(index, LM + "after:fconst_0@3\tmod/WorldUtil\tgetColorBlue\t" + W);
        Method take = indexClass.getDeclaredMethod("take", String[].class, Set.class);
        take.setAccessible(true);
        assertEquals(List.of("getWorldBrightness"), names(take.invoke(index, new String[] {LM + "replace:func_72971_b(F)F"}, earlier())));
        assertEquals(List.of("getColorRed"), names(take.invoke(index, new String[] {"=" + LM + "after:fconst_0"}, earlier())));
        assertEquals(List.of("getColorGreen"), names(take.invoke(index, new String[] {"=" + LM + "after:fconst_0@2"}, earlier())));
        assertEquals(List.of("getColorBlue"), names(take.invoke(index, new String[] {"=" + LM + "after:fconst_0@3"}, earlier())));
    }

    private static Set<Object> earlier() {
        return Collections.newSetFromMap(new IdentityHashMap<>());
    }

    private static List<String> names(Object listed) throws Exception {
        List<?> list = (List<?>) listed;
        java.util.ArrayList<String> out = new java.util.ArrayList<>();
        for (Object l : list) {
            Method name = l.getClass().getDeclaredMethod("name");
            name.setAccessible(true);
            out.add((String) name.invoke(l));
        }
        return out;
    }
}
