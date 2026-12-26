package org.kylebeep.legacyconnector.v1_14_4.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Type;

/** The rows of the 1.14.4 renderer parts (name tags, model, layers, skulls) name helpers and interfaces of the shape the loader calls them with. */
class RendererParts1144Test {
    private static final List<Class<?>> HELPERS = List.of(NameTags1144.class, LivingParts1144.class, Skulls1144.class);

    private static List<String> rows(String table) throws Exception {
        return Files.readAllLines(Path.of("loader/src/main/resources/legacyconnector/forward/1.14.4", table), StandardCharsets.UTF_8);
    }

    private static Method method(Class<?> c, String name, String desc) {
        for (Method m : c.getDeclaredMethods()) if (m.getName().equals(name) && Type.getMethodDescriptor(m).equals(desc)) return m;
        return null;
    }

    @Test
    void callRowsNameAStaticHelperWithTheReceiverFirst() throws Exception {
        int seen = 0;
        for (String row : rows("mc-calls.tsv")) {
            String[] f = row.split("\t");
            for (Class<?> helper : HELPERS) {
                if (row.startsWith("#") || f.length < 6 || !f[3].equals(Type.getInternalName(helper))) continue;
                Method m = method(helper, f[4], f[5]);
                assertNotNull(m, row);
                assertTrue(Modifier.isStatic(m.getModifiers()) && Modifier.isPublic(m.getModifiers()), row);
                String old = f[2].replaceAll("@.*", "");
                assertEquals(Type.getArgumentCount(old) + 1, m.getParameterCount(), row);
                assertEquals(Type.getReturnType(old), Type.getReturnType(m), row);
                seen++;
            }
        }
        assertEquals(14, seen);
    }

    @Test
    void bridgeRowsNameTheInterfaceOfTheOldMethodAndAHelperOfTheNewOne() throws Exception {
        int seen = 0;
        for (String row : rows("mc-bridges.tsv")) {
            String[] f = row.split("\t");
            if (row.startsWith("#") || f.length < 7) continue;
            for (Class<?> helper : List.of(NameTags1144.class, LivingParts1144.class, Skulls1144.class, Renderers1144.class)) {
                if (!f[6].contains(Type.getInternalName(helper) + "$")) continue;
                String[] parts = f[6].split(":");
                Class<?> itf = Class.forName(parts[parts.length - 1].replace('/', '.'), false, getClass().getClassLoader());
                assertTrue(itf.isInterface() && Modifier.isPublic(itf.getModifiers()), row);
                assertNotNull(method(itf, f[1], f[2]), row);
                if (parts[0].equals("self")) {
                    assertNotNull(method(helper, parts[1].substring(parts[1].lastIndexOf('.') + 1), "(Ljava/lang/Object;" + f[4].substring(1)), row);
                }
                seen++;
            }
        }
        assertEquals(7, seen);
    }

    @Test
    void theSecondPassIsMarkedWithAnInterfaceThatHasBothOldMethods() throws Exception {
        String row = rows("mc-bridges.tsv").stream().filter(l -> l.contains("\trenderSecondPass\t")).findFirst().orElseThrow();
        String[] f = row.split("\t");
        Class<?> itf = Class.forName(f[6].substring("mark:".length()).replace('/', '.'), false, getClass().getClassLoader());
        assertTrue(itf.isInterface() && Modifier.isPublic(itf.getModifiers()), row);
        assertNotNull(method(itf, f[1], f[2]), row);
        assertTrue(method(itf, "hasSecondPass", "()Z").isDefault(), "a renderer may override one of the two only");
    }
}
