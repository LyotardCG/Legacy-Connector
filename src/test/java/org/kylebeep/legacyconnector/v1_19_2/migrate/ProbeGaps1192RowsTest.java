package org.kylebeep.legacyconnector.v1_19_2.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.v1_20_1.migrate.PredicateBuilders1201;
import org.objectweb.asm.Type;

/**
 * Every row naming a helper class of the 1.19.2 offline probe ({@link ProbeGaps1192}, {@link ProbeClientGaps1192}, {@link PredicateBuilders1192}
 * in stage C, {@code PredicateBuilders1201} in stage D) names a public static helper whose descriptor is the call's: the receiver first for an instance
 * call ({@code $get$}/{@code $set$} rows are field reads and writes), then the arguments, and the same result (a constructor's helper returns the
 * object). A row that gives the helper descriptor gives exactly that one.
 */
class ProbeGaps1192RowsTest {
    private static final List<String> STATIC_CALLS = List.of("particle", "forMetadata", "downloadTo", "setupNetherLevel", "setName", "isBlockWater", "runVersionCheck", "getJson");

    private static int check(String table, Map<String, Class<?>> helpers) throws Exception {
        int checked = 0;
        for (String l : Files.readAllLines(Path.of("loader/src/main/resources/legacyconnector/forward/" + table + "/mc-calls.tsv"))) {
            String[] f = l.split("\t", -1);
            if (f.length < 5 || l.startsWith("#")) continue;
            Class<?> helper = helpers.get(f[3]);
            if (helper == null) continue;
            Type call = Type.getMethodType(f[2]);
            boolean ctor = f[1].equals("<init>");
            List<String> want = new ArrayList<>();
            if (!ctor && !STATIC_CALLS.contains(f[1])) want.add(Type.getObjectType(f[0]).getDescriptor());
            for (Type t : call.getArgumentTypes()) want.add(t.getDescriptor());
            Method m = Arrays.stream(helper.getMethods()).filter(x -> x.getName().equals(f[4])).findFirst().orElse(null);
            assertTrue(m != null && Modifier.isStatic(m.getModifiers()), "no public static " + f[4] + ": " + l);
            Type got = Type.getType(m);
            assertEquals(want, Arrays.stream(got.getArgumentTypes()).map(Type::getDescriptor).toList(), l);
            String result = ctor ? Type.getObjectType(f[0]).getDescriptor() : call.getReturnType().getDescriptor();
            assertEquals(result, got.getReturnType().getDescriptor(), l);
            if (f.length > 5 && !f[5].equals("-")) assertEquals(f[5], got.getDescriptor(), l);
            checked++;
        }
        return checked;
    }

    @Test
    void stageCRowsHaveTheirHelpers() throws Exception {
        String mig = "org/kylebeep/legacyconnector/v1_19_2/migrate/";
        int checked = check("1.19.2", Map.of(mig + "ProbeGaps1192", ProbeGaps1192.class, mig + "ProbeClientGaps1192", ProbeClientGaps1192.class,
                mig + "PredicateBuilders1192", PredicateBuilders1192.class));
        // a floor, not the exact count: each row is checked on its own above, and lanes add rows (26 on 2026-12-21)
        assertTrue(checked >= 26, "rows checked: " + checked);
    }

    @Test
    void stageDRowsHaveTheirHelpers() throws Exception {
        // 20: the FluidPredicate constructor row goes to PredicateGaps1201.newFluidPredicate (PredicateBuilders1201.fluidPredicate calls it)
        int checked = check("1.20.1", Map.of("PredicateBuilders1201", PredicateBuilders1201.class));
        assertTrue(checked >= 20, "rows checked: " + checked);
    }
}
