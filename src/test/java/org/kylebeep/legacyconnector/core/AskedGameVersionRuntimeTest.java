package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** What the loader's {@code AskedGameVersion} calls: Minecraft's container and the launch data of the version a mod was built for. */
class AskedGameVersionRuntimeTest {
    @Test
    void theContainerNamesTheModsVersion() {
        var old = legacyconnector.v1_7_10.cpw.mods.fml.common.MinecraftDummyContainer.mcc$of("1.6.4");
        assertEquals("1.6.4", old.getVersion());
        assertEquals("Minecraft", old.getModId());
        assertSame(old, legacyconnector.v1_7_10.cpw.mods.fml.common.MinecraftDummyContainer.mcc$of("1.6.4"));
        var newer = legacyconnector.v1_12_2.net.minecraftforge.fml.common.MinecraftDummyContainer.mcc$of("1.11.2");
        assertEquals("1.11.2", newer.getVersion());
        assertTrue(newer.getStaticVersionRange().containsVersion(new legacyconnector.v1_12_2.net.minecraftforge.fml.common.versioning.DefaultArtifactVersion("1.11.2")));
        assertFalse(newer.getStaticVersionRange().containsVersion(new legacyconnector.v1_12_2.net.minecraftforge.fml.common.versioning.DefaultArtifactVersion("1.12.2")));
    }
}
