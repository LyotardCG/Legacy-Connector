package org.kylebeep.legacyconnector.v1_12_2.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.Collection;
import java.util.List;
import java.util.TreeSet;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.texture.TextureAtlasSprite;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.texture.TextureMap;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;
import org.junit.jupiter.api.Test;

/** Forge 1.12 stitched the sprites a custom sprite depends on, so mods find them by name. */
class SpriteDependencies1122Test {
    private static final class Tinted extends TextureAtlasSprite {
        private final List<ResourceLocation> needed;

        Tinted(String name, String... needed) {
            super(name);
            this.needed = java.util.Arrays.stream(needed).map(ResourceLocation::new).toList();
        }

        @Override
        public Collection<ResourceLocation> getDependencies() {
            return needed;
        }
    }

    @Test
    void dependenciesAreRegisteredWithTheirOwn() {
        TextureMap map = new TextureMap("textures");
        Tinted base = new Tinted("testmod:models/base", "testmod:models/mask", "testmod:models/part_iron");
        map.setTextureEntry(new Tinted("testmod:models/part_iron", "testmod:models/base", "testmod:models/plain"));
        map.setTextureEntry(base);
        map.mcc$registerDependencies();
        var names = new TreeSet<String>();
        for (TextureAtlasSprite s : map.mcc$registeredSprites()) names.add(s.getIconName());
        assertEquals("[testmod:models/base, testmod:models/mask, testmod:models/part_iron, testmod:models/plain]", names.toString());
        assertSame(base, map.getTextureExtry("testmod:models/base"), "a sprite the mod registered itself stays");
    }
}
