package org.kylepitcock.legacyconnector.v1_6_4.bridge;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * Which entities name their own skin by string path (1.5.2's {@code EntityLiving.texture} / {@code getTexture()}): only those of jars written for
 * 1.5.2 or older. A 1.6.4 or 1.7.10 entity's {@code String getTexture()} is the mod's own helper for its renderer, so the renderer decides.
 */
class OwnSkinVersionTest {
    @Test
    void jarsBeforeResourceLocationsNameTheirSkin() {
        assertTrue(Textures152.namesOwnSkin("1.5.2"));
        assertTrue(Textures152.namesOwnSkin("1.4.7"));
        assertTrue(Textures152.namesOwnSkin("1.2.5"));
    }

    @Test
    void laterJarsAndNonModClassesLeaveItToTheRenderer() {
        assertFalse(Textures152.namesOwnSkin("1.6.4"));
        assertFalse(Textures152.namesOwnSkin("1.7.10"));
        assertFalse(Textures152.namesOwnSkin("1.7.2"));
        assertFalse(Textures152.namesOwnSkin("1.12.2"));
        assertFalse(Textures152.namesOwnSkin(""));
        assertFalse(Textures152.namesOwnSkin((String) null));
    }

    @Test
    void aClassOfNoTranslatedJarLeavesItToTheRenderer() {
        // a test class sits in no translated jar: LegacyCallers.writtenFor is empty
        assertFalse(Textures152.namesOwnSkin(OwnSkinVersionTest.class));
    }
}
