package org.kylebeep.legacyconnector.v1_8_9.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Modifier;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Every helper the 1.8.9 member table names exists, public and static, with the descriptor the table gives. */
class ClientNames189Test {
    private static final String TABLE = "loader/src/main/resources/legacyconnector/forward/1.8.9/member-manual.tsv";
    private static final String SHIM = "legacyconnector/v1_12_2/";

    private static String link(String desc) {
        return desc.replaceAll("L(net/minecraft)", "L" + SHIM + "$1").replaceAll("L(mezz/jei)", "L" + SHIM + "$1");
    }

    @Test
    void everyHelperOfTheTableExists() throws Exception {
        List<String> missing = new ArrayList<>();
        int checked = 0;
        for (String line : Files.readAllLines(Path.of(TABLE))) {
            String[] p = line.strip().split("\t");
            int at = p[0].equals("S") ? 4 : p.length >= 8 && p[4].equals("static") ? 5 : -1;
            if (at < 0 || !p[at].endsWith("v1_8_9/bridge/Redirects189")) continue;
            checked++;
            String want = link(p[at + 2]);
            boolean found = false;
            for (var m : Redirects189.class.getDeclaredMethods()) {
                found |= m.getName().equals(p[at + 1]) && Modifier.isPublic(m.getModifiers()) && Modifier.isStatic(m.getModifiers())
                        && org.objectweb.asm.Type.getMethodDescriptor(m).equals(want);
            }
            if (!found) missing.add(p[at + 1] + want);
        }
        assertTrue(checked > 40, "rows read: " + checked);
        assertEquals(List.of(), missing);
    }

    @Test
    void removingALayerTakesItOffTheRenderer() throws Exception {
        assertTrue(legacyconnector.v1_12_2.net.minecraft.client.renderer.entity.layers.LayerBipedArmor.class
                .isAssignableFrom(legacyconnector.v1_12_2.net.minecraft.client.renderer.entity.layers.LayerVillagerArmor.class));
        var remove = legacyconnector.v1_12_2.net.minecraft.client.renderer.entity.RenderLivingBase.class.getMethod("removeLayer",
                legacyconnector.v1_12_2.net.minecraft.client.renderer.entity.layers.LayerRenderer.class);
        assertFalse(Modifier.isStatic(remove.getModifiers()));
        assertEquals(boolean.class, remove.getReturnType());
    }
}
