package org.kylebeep.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Constructor;
import java.util.EnumMap;
import java.util.List;
import java.util.Set;
import java.util.concurrent.locks.ReentrantLock;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.config.IConfigSpec;
import net.neoforged.fml.config.ModConfig;
import org.junit.jupiter.api.Test;

/** Forge's {@code ModContainer.configs} read by name, as config screens do (CarbonConfig, #737). */
class ReflectiveModConfigs1201Test {
    /** As FML's tracker makes it (its constructor is package-private; the tracker itself needs a started loader). */
    private static ModConfig config(ModConfig.Type type, String file) throws ReflectiveOperationException {
        Constructor<ModConfig> c = ModConfig.class.getDeclaredConstructor(ModConfig.Type.class, IConfigSpec.class, ModContainer.class, String.class, ReentrantLock.class);
        c.setAccessible(true);
        return c.newInstance(type, null, null, file, new ReentrantLock());
    }

    @Test
    void theConfigsOfAModAreListedByType() throws ReflectiveOperationException {
        ModConfig common = config(ModConfig.Type.COMMON, "a-common.toml"), client = config(ModConfig.Type.CLIENT, "a-client.toml"), later = config(ModConfig.Type.CLIENT, "a-2.toml");
        EnumMap<ModConfig.Type, ModConfig> map = ReflectiveFields1201.byType(List.of(common, client, later));
        assertEquals(Set.of(ModConfig.Type.COMMON, ModConfig.Type.CLIENT), map.keySet());
        assertSame(common, map.get(ModConfig.Type.COMMON));
        assertSame(later, map.get(ModConfig.Type.CLIENT));
        assertTrue(ReflectiveFields1201.byType(List.of()).isEmpty());
    }
}
