package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import net.neoforged.neoforgespi.language.IModInfo;
import org.junit.jupiter.api.Test;

/** Forge's {@code IModInfo.ModVersion.isMandatory()}, called on any mod's dependency (a native mod's too), answers from NeoForge's dependency type. */
class ModInfo1201Test {
    private static IModInfo.ModVersion dependency(IModInfo.DependencyType type) {
        return (IModInfo.ModVersion) java.lang.reflect.Proxy.newProxyInstance(ModInfo1201Test.class.getClassLoader(), new Class<?>[] {IModInfo.ModVersion.class},
                (proxy, method, args) -> {
                    if (method.getName().equals("getType")) return type;
                    throw new UnsupportedOperationException(method.getName());
                });
    }

    @Test
    void onlyARequiredDependencyIsMandatory() {
        assertTrue(ModInfo1201.isMandatory(dependency(IModInfo.DependencyType.REQUIRED)));
        assertFalse(ModInfo1201.isMandatory(dependency(IModInfo.DependencyType.OPTIONAL)));
        assertFalse(ModInfo1201.isMandatory(dependency(IModInfo.DependencyType.INCOMPATIBLE)));
        assertFalse(ModInfo1201.isMandatory(dependency(IModInfo.DependencyType.DISCOURAGED)));
    }

    @Test
    void theCallRowNamesThisHelper() throws Exception {
        String row = Files.readAllLines(Path.of("loader/src/main/resources/legacyconnector/forward/1.20.1/mc-calls.tsv")).stream()
                .filter(l -> l.startsWith("net/neoforged/neoforgespi/language/IModInfo$ModVersion\tisMandatory\t")).findFirst().orElseThrow();
        String[] f = row.split("\t", -1);
        assertEquals("()Z", f[2]);
        assertEquals("ModInfo1201", f[3]);
        var helper = ModInfo1201.class.getMethod(f[4], IModInfo.ModVersion.class);
        assertTrue(java.lang.reflect.Modifier.isStatic(helper.getModifiers()));
        assertEquals(boolean.class, helper.getReturnType());
    }
}
