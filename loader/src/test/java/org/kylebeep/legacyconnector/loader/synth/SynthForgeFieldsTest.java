package org.kylebeep.legacyconnector.loader.synth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Field;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.kylebeep.legacyconnector.loader.LegacyVersion;
import org.kylebeep.legacyconnector.loader.shim.ClassInfo;
import org.kylebeep.legacyconnector.loader.shim.ShimIndex;
import org.kylebeep.legacyconnector.loader.synth.SynthDemand.Kind;
import org.objectweb.asm.Opcodes;

/**
 * A synthesized Forge class declares the fields Forge's own class had, not only those mods name in bytecode: mods read private ones by name
 * ({@code ReflectionHelper.getPrivateValue(RelaunchLibraryManager.class, null, "deobfuscatedEnvironment")} in a static initialiser).
 */
class SynthForgeFieldsTest {
    /** Builds the synthesized classes over a shim that has nothing but {@code java.lang.Object} and loads one of them. */
    private static Class<?> synthesize(LegacyVersion version, String legacyName, SynthDemand demand) throws Exception {
        Map<String, ClassInfo> shim = new HashMap<>();
        shim.put("java/lang/Object", new ClassInfo("java/lang/Object", null, List.of(), Opcodes.ACC_PUBLIC));
        demand.addClass(version.synthPrefix() + legacyName);
        Map<String, byte[]> classes = new SynthJarBuilder(version, new ShimIndex(shim), SynthForgeFieldsTest.class.getClassLoader(), demand).build();
        ClassLoader loader = new ClassLoader(SynthForgeFieldsTest.class.getClassLoader()) {
            @Override
            protected Class<?> findClass(String name) throws ClassNotFoundException {
                byte[] b = classes.get(name.replace('.', '/'));
                if (b == null) throw new ClassNotFoundException(name);
                return defineClass(name, b, 0, b.length);
            }
        };
        return Class.forName((version.synthPrefix() + legacyName).replace('/', '.'), true, loader);
    }

    @ParameterizedTest
    @CsvSource({
        "V1_5_2, cpw/mods/fml/relauncher/RelaunchLibraryManager",
        "V1_6_4, cpw/mods/fml/relauncher/CoreModManager",
        "V1_7_10, cpw/mods/fml/relauncher/CoreModManager",
        "V1_12_2, net/minecraftforge/fml/relauncher/CoreModManager",
    })
    void privateFlagIsThereWithItsProductionValue(LegacyVersion version, String owner) throws Exception {
        Class<?> c = synthesize(version, owner, new SynthDemand());
        assertEquals(false, c.getDeclaredField("deobfuscatedEnvironment").get(null));
        // lists every field, which resolves all their types
        assertTrue(c.getDeclaredFields().length > 3);
        assertTrue(((List<?>) c.getDeclaredField("loadPlugins").get(null)).isEmpty());
    }

    /** FML 4 (1.4.7) had the class and its lists but no deobfuscation, so no such flag: a mod's lookup fails there as it did in the game. */
    @Test
    void aFieldForgeDidNotHaveStaysAbsent() throws Exception {
        Class<?> c = synthesize(LegacyVersion.V1_4_7, "cpw/mods/fml/relauncher/RelaunchLibraryManager", new SynthDemand());
        assertTrue(((List<?>) c.getDeclaredField("loadPlugins").get(null)).isEmpty());
        assertThrows(NoSuchFieldException.class, () -> c.getDeclaredField("deobfuscatedEnvironment"));
    }

    @Test
    void aFieldWhoseTypeDoesNotExistIsLeftOut() throws Exception {
        Class<?> c = synthesize(LegacyVersion.V1_5_2, "cpw/mods/fml/relauncher/RelaunchLibraryManager", new SynthDemand());
        // IDownloadDisplay: nobody demands it here
        assertThrows(NoSuchFieldException.class, () -> c.getDeclaredField("downloadMonitor"));
    }

    @Test
    void aDemandedFieldIsDeclaredOnce() throws Exception {
        LegacyVersion v = LegacyVersion.V1_5_2;
        String owner = "cpw/mods/fml/relauncher/RelaunchLibraryManager";
        SynthDemand demand = new SynthDemand();
        demand.add(v.synthPrefix() + owner, Kind.STATIC_FIELD, "deobfuscatedEnvironment", "Z");
        Field[] fields = synthesize(v, owner, demand).getDeclaredFields();
        assertEquals(1, Arrays.stream(fields).filter(f -> f.getName().equals("deobfuscatedEnvironment")).count());
    }

    @Test
    void enumConstantsAreCompleteAndInForgesOrder() throws Exception {
        LegacyVersion v = LegacyVersion.V1_7_10;
        String owner = "net/minecraftforge/common/EnumPlantType";
        SynthDemand demand = new SynthDemand();
        demand.add(v.synthPrefix() + owner, Kind.STATIC_FIELD, "Crop", "L" + v.synthPrefix() + owner + ";");
        Object[] constants = synthesize(v, owner, demand).getEnumConstants();
        assertEquals("[Plains, Desert, Beach, Cave, Water, Nether, Crop]", Arrays.toString(constants));
    }

    @Test
    void constantsKeepTheirValue() throws Exception {
        Class<?> c = synthesize(LegacyVersion.V1_7_10, "net/minecraftforge/oredict/ShapedOreRecipe", new SynthDemand());
        assertEquals(3, c.getDeclaredField("MAX_CRAFT_GRID_HEIGHT").get(null));
        assertFalse(c.isInterface());
    }
}
