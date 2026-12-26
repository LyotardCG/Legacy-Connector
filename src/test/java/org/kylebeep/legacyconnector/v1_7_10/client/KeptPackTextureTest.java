package org.kylebeep.legacyconnector.v1_7_10.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

/** A texture read from a mod's pack stays bound to its location after the pack dropped the file (#151: suits of an add-on pack were purple in a world). */
class KeptPackTextureTest {
    private static final ResourceLocation SERVED = ResourceLocation.fromNamespaceAndPath("legacyconnector", "domain/keptpack/textures/suit.png");

    @Test
    void aLoadedTextureIsFoundAgainByANewLocation() {
        ClasspathTextures.mcc$loadedForTest("keptpack:textures/suit.png", SERVED, false);
        assertEquals(SERVED, ClasspathTextures.kept("keptpack:textures/suit.png"));
    }

    @Test
    void aTextureNeverLoadedIsNotAnswered() {
        assertNull(ClasspathTextures.kept("keptpack:textures/other.png"));
    }

    @Test
    void aFileTheGameHasIsTheGames() {
        ClasspathTextures.mcc$loadedForTest("keptpack:textures/own.png", SERVED.withSuffix("x"), true);
        assertNull(ClasspathTextures.kept("keptpack:textures/own.png"));
    }

    @Test
    void aResourceReloadAsksTheGameAgainAndKeepsTheTextureRead() {
        ClasspathTextures.mcc$loadedForTest("reloadpack:textures/own.png", SERVED.withSuffix("y"), true);
        int before = ClasspathTextures.generation();
        ClasspathTextures.reloaded();
        assertNull(ClasspathTextures.mcc$gameHas("reloadpack:textures/own.png"), "the resource packs may be others now");
        assertNotEquals(before, ClasspathTextures.generation(), "remembered modern locations are asked again");
        assertEquals(SERVED.withSuffix("y"), ClasspathTextures.kept("reloadpack:textures/own.png"), "what was read from a mod's pack is still there");
    }
}
