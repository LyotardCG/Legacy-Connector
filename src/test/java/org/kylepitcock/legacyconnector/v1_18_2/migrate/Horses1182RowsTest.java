package org.kylepitcock.legacyconnector.v1_18_2.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Type;

/**
 * 1.18.2's horse stat rolls ({@code generateRandomJumpStrength()} and the others, called by mod entities that extend a horse) each name a static
 * {@link Horses1182} helper taking the horse first and answering the row's type (the loader calls it without seeing it).
 */
class Horses1182RowsTest {
    @Test
    void everyHorseStatRowHasItsHelper() throws Exception {
        int checked = 0;
        for (String l : Files.readAllLines(Path.of("loader/src/main/resources/legacyconnector/forward/1.18.2/mc-calls.tsv"))) {
            String[] f = l.strip().split("\t", -1);
            if (f.length < 6 || !f[3].endsWith("/Horses1182")) continue;
            assertEquals("-", f[5], l);
            String wanted = "(L" + f[0] + ";" + f[2].substring(1);
            Method m = Arrays.stream(Horses1182.class.getMethods())
                    .filter(x -> x.getName().equals(f[4]) && Type.getMethodDescriptor(x).equals(wanted))
                    .findFirst().orElseThrow(() -> new AssertionError("no helper " + f[4] + wanted));
            assertTrue(Modifier.isStatic(m.getModifiers()), f[4]);
            checked++;
        }
        assertEquals(3, checked);
    }

    /** 1.19-1.20.1's forms (a RandomSource argument), rows of forward/1.20.1: each names its helper by the full descriptor. */
    @Test
    void theRandomSourceFormsHaveTheirHelpers() throws Exception {
        int checked = 0;
        for (String l : Files.readAllLines(Path.of("loader/src/main/resources/legacyconnector/forward/1.20.1/mc-calls.tsv"))) {
            String[] f = l.strip().split("\t", -1);
            if (f.length < 6 || !f[3].endsWith("/Horses1182")) continue;
            assertEquals("(L" + f[0] + ";" + f[2].substring(1), f[5], l);
            Method m = Arrays.stream(Horses1182.class.getMethods())
                    .filter(x -> x.getName().equals(f[4]) && Type.getMethodDescriptor(x).equals(f[5]))
                    .findFirst().orElseThrow(() -> new AssertionError("no helper " + f[4] + f[5]));
            assertTrue(Modifier.isStatic(m.getModifiers()), f[4]);
            checked++;
        }
        assertEquals(3, checked);
    }
}
