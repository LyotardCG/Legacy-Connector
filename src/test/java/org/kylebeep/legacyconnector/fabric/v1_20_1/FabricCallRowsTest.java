package org.kylebeep.legacyconnector.fabric.v1_20_1;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.invoke.MethodType;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/**
 * Every helper a row of the Fabric call tables names exists with exactly the descriptor the loader writes into the mod: a helper that takes a parent
 * type needs its descriptor in the row, otherwise the call ends in a NoSuchMethodError in the game.
 */
class FabricCallRowsTest {
    @Test
    void helpersHaveTheDescriptorOfTheirRow() throws Exception {
        int now = helpersHaveTheDescriptorOfTheirRow("1.20.1"), older = helpersHaveTheDescriptorOfTheirRow("1.19.2"),
                old = helpersHaveTheDescriptorOfTheirRow("1.18.2"), oldest = helpersHaveTheDescriptorOfTheirRow("1.16.5");
        assertTrue(now > 50 && older > 15 && old > 15 && oldest > 10, "rows read: " + now + ", " + older + ", " + old + ", " + oldest);
    }

    /** A method the loader adds to a mod's class (mc-defaults.tsv) calls its helper with the receiver as Object. */
    @Test
    void helpersOfTheAddedMethodsExist() throws Exception {
        List<String> wrong = new ArrayList<>();
        int checked = 0;
        for (String line : Files.readAllLines(Path.of("loader/src/main/resources/legacyconnector/forward/fabric-1.16.5/mc-defaults.tsv"))) {
            if (line.isBlank() || line.startsWith("#")) continue;
            String[] f = line.split("\t");
            int dot = f[3].lastIndexOf('.');
            boolean found = false;
            for (Method m : Class.forName(f[3].substring(0, dot).replace('/', '.'), false, FabricCallRowsTest.class.getClassLoader()).getDeclaredMethods()) {
                found |= Modifier.isStatic(m.getModifiers()) && m.getName().equals(f[3].substring(dot + 1))
                        && MethodType.methodType(m.getReturnType(), m.getParameterTypes()).toMethodDescriptorString().equals("(Ljava/lang/Object;" + f[2].substring(1));
            }
            if (!found) wrong.add(line);
            checked++;
        }
        assertEquals(List.of(), wrong);
        assertEquals(4, checked);
    }

    private static int helpersHaveTheDescriptorOfTheirRow(String version) throws Exception {
        Path table = Path.of("loader/src/main/resources/legacyconnector/forward/fabric-" + version + "/mc-calls.tsv");
        String helpers = "org/kylebeep/legacyconnector/fabric/v" + version.replace('.', '_') + "/";
        List<String> wrong = new ArrayList<>();
        int checked = 0;
        for (String line : Files.readAllLines(table)) {
            if (line.isBlank() || line.startsWith("#")) continue;
            String[] f = line.split("\t");
            if (f[3].startsWith("=")) continue;
            f[2] = f[2].replace("@virtual", "");
            Set<String> accepted = new HashSet<>();
            if (f.length > 5 && !f[5].equals("-")) accepted.add(f[5]);
            else if (f[1].equals("<init>")) accepted.add(f[2].substring(0, f[2].length() - 1) + "L" + f[0] + ";");
            else { // a static method keeps its descriptor, an instance method gets its owner in front
                accepted.add(f[2]);
                accepted.add("(L" + f[0] + ";" + f[2].substring(1));
            }
            Class<?> helper = Class.forName((f[3].contains("/") ? f[3] : helpers + f[3]).replace('/', '.'), false, FabricCallRowsTest.class.getClassLoader());
            boolean found = false;
            for (Method m : helper.getDeclaredMethods()) {
                found |= Modifier.isStatic(m.getModifiers()) && m.getName().equals(f[4])
                    && accepted.contains(MethodType.methodType(m.getReturnType(), m.getParameterTypes()).toMethodDescriptorString());
            }
            if (!found) wrong.add(f[0] + "." + f[1] + f[2] + " -> " + f[3] + "." + f[4]);
            checked++;
        }
        assertEquals(List.of(), wrong);
        return checked;
    }
}
