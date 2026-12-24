package org.kylepitcock.legacyconnector.core.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.stream.Stream;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

/** A 1.19.2 atlas holder's own sprite list reaches its atlas (an item list's GUI atlas came out empty, pack client run 42). */
class LegacyAtlasSpritesTest {
    /** Stands in for TextureAtlasHolder: the search stops there. */
    static class Holder {}

    /** A 1.19.2 subclass listing its sprites. */
    static class LegacyHolder extends Holder {
        protected Stream<ResourceLocation> getResourcesToLoad() {
            ResourceLocation a = ResourceLocation.fromNamespaceAndPath("mod", "gui/icons/a");
            return Stream.of(a, ResourceLocation.fromNamespaceAndPath("mod", "gui/icons/b"), a);
        }
    }

    /** A subclass of the legacy one: the lister is inherited. */
    static class Derived extends LegacyHolder {}

    /** A 1.21.1 holder: no lister. */
    static class ModernHolder extends Holder {}

    @Test
    void aLegacyHolderListsItsSpritesOnceEachInOrder() {
        List<ResourceLocation> ids = LegacyAtlasSprites.legacyIds(new Derived(), Holder.class);
        assertEquals(List.of(ResourceLocation.fromNamespaceAndPath("mod", "gui/icons/a"), ResourceLocation.fromNamespaceAndPath("mod", "gui/icons/b")), ids);
    }

    @Test
    void aModernHolderListsNothingAndLoadsAsBefore() {
        assertTrue(LegacyAtlasSprites.legacyIds(new ModernHolder(), Holder.class).isEmpty());
    }

    @Test
    void aListedSpriteIsReadWhere1192ReadIt() {
        // the holder's prefix ("gui") came through as the path of its atlas info location
        assertEquals(ResourceLocation.fromNamespaceAndPath("mod", "textures/gui/slot.png"),
                LegacyAtlasSprites.textureFile(ResourceLocation.fromNamespaceAndPath("mod", "slot"), ResourceLocation.fromNamespaceAndPath("mod", "gui")));
        assertEquals(ResourceLocation.fromNamespaceAndPath("mod", "textures/icons/a.png"),
                LegacyAtlasSprites.textureFile(ResourceLocation.fromNamespaceAndPath("mod", "icons/a"), null));
    }
}
