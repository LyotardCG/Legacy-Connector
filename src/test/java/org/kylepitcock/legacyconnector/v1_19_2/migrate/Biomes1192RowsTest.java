package org.kylepitcock.legacyconnector.v1_19_2.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Type;

/** Every 1.19.2 vanilla biome builder row names a static {@link Biomes1192} helper with the row's own descriptor (the loader calls it without seeing it). */
class Biomes1192RowsTest {
    @Test
    void everyBiomeBuilderRowHasItsHelper() throws Exception {
        int checked = 0;
        for (String l : Files.readAllLines(Path.of("loader/src/main/resources/legacyconnector/forward/1.19.2/mc-calls.tsv"))) {
            String[] f = l.split("\t", -1);
            if (f.length < 6 || !f[3].endsWith("/Biomes1192")) continue;
            assertEquals("-", f[5], "static calls keep their descriptor: " + l);
            Method m = Arrays.stream(Biomes1192.class.getMethods())
                    .filter(x -> x.getName().equals(f[4]) && Type.getMethodDescriptor(x).equals(f[2]))
                    .findFirst().orElseThrow(() -> new AssertionError("no helper " + f[4] + f[2]));
            assertTrue(Modifier.isStatic(m.getModifiers()), f[4]);
            checked++;
        }
        assertTrue(checked >= 40, "rows checked: " + checked);
    }
}
