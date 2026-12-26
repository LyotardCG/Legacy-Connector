package org.kylebeep.legacyconnector.mixinplugin;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class ReseedLevelsMixinTest {
    @Test
    void onlyRewriteLevelConstructionForSourcesWithSeedOverrides() {
        String mixin = "MinecraftServerReseedLevels1165Mixin";
        String key = LegacyMixinPlugin.SOURCES_PROPERTY, before = System.getProperty(key);
        try {
            System.clearProperty(key); // 1.20.1 itself isn't listed by the loader
            assertTrue(LegacyMixinPlugin.sourceMissing(mixin));
            System.setProperty(key, "newer=1.19.2");
            assertTrue(LegacyMixinPlugin.sourceMissing(mixin));
            for (String version : List.of("1.18.2", "1.17.1", "1.16.5", "1.15.2", "1.14.4", "1.13.2")) {
                System.setProperty(key, "newer=1.19.2,older=" + version);
                assertFalse(LegacyMixinPlugin.sourceMissing(mixin), version);
            }
        } finally {
            if (before == null) System.clearProperty(key);
            else System.setProperty(key, before);
        }
    }
}