package org.kylebeep.legacyconnector.loader.resource;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;

/** 1.5.2: icon names without a domain are the class path files {@code /textures/blocks|items/<name>.png}, animated by a {@code .txt} beside them. */
class RootTextures152Test {
    private static byte[] png(int width, int height) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB), "png", out);
        return out.toByteArray();
    }

    private static JsonObject animation(byte[] meta) {
        return JsonParser.parseString(new String(meta, StandardCharsets.UTF_8)).getAsJsonObject().getAsJsonObject("animation");
    }

    @Test
    void rootTexturesJoinTheLegacyFoldersOfTheMinecraftNamespace() throws IOException {
        byte[] image = png(16, 16);
        LegacyResourceConverter c = new LegacyResourceConverter();
        c.acceptRootTexture("textures/blocks/goldOre2.png", image);
        c.acceptRootTexture("textures/items/some/Boots.png", image);
        c.acceptRootTexture("textures/other/x.png", image);
        c.acceptRootTexture("gui/x.png", image);
        Map<String, byte[]> out = c.finish();
        assertArrayEquals(image, out.get("assets/minecraft/textures/blocks/goldore2.png"));
        assertTrue(out.containsKey("assets/minecraft/textures/items/some/boots.png"));
        assertFalse(out.keySet().stream().anyMatch(n -> n.endsWith("x.png")), "only the two icon folders");
    }

    @Test
    void aVanillaNameDoesNotReplaceTheGamesTexture() throws IOException {
        LegacyResourceConverter c = new LegacyResourceConverter();
        c.acceptRootTexture("textures/blocks/ice.png", png(16, 16));
        assertFalse(c.finish().containsKey("assets/minecraft/textures/block/ice.png"));
        // a file the mod puts into assets/minecraft itself keeps its copy under the modern folder
        c = new LegacyResourceConverter();
        c.accept("assets/minecraft/textures/blocks/ice.png", png(16, 16));
        assertTrue(c.finish().containsKey("assets/minecraft/textures/block/ice.png"));
    }

    @Test
    void theTextFileAnimatesItsTexture() throws IOException {
        LegacyResourceConverter c = new LegacyResourceConverter().squareAnimationFrames(true).textAnimations(true);
        c.acceptRootTexture("textures/blocks/belt.txt", new byte[0]);
        c.acceptRootTexture("textures/blocks/belt.png", png(16, 64));
        c.accept("assets/mod/textures/items/Fuel.png", png(16, 48));
        c.accept("assets/mod/textures/items/Fuel.txt", "0*2,1*3\n2\n".getBytes(StandardCharsets.UTF_8));
        c.accept("assets/mod/textures/items/readme.txt", "no texture".getBytes(StandardCharsets.UTF_8));
        Map<String, byte[]> out = c.finish();
        assertFalse(animation(out.get("assets/minecraft/textures/blocks/belt.png.mcmeta")).has("frames"), "every frame, one tick each");
        var frames = animation(out.get("assets/mod/textures/items/fuel.png.mcmeta")).getAsJsonArray("frames");
        assertEquals("[{\"index\":0,\"time\":2},{\"index\":1,\"time\":3},{\"index\":2,\"time\":1}]", frames.toString());
        assertFalse(out.containsKey("assets/mod/textures/items/readme.png.mcmeta"));
    }

    @Test
    void anUnreadableEntryEndsTheList() {
        assertEquals(1, animation(LegacyResourceConverter.animationMeta("4*2,x,5")).getAsJsonArray("frames").size());
        assertFalse(animation(LegacyResourceConverter.animationMeta("0,".repeat(600))).has("frames"), "600 entries and more were ignored");
        assertEquals("[{\"index\":1,\"time\":1}]", animation(LegacyResourceConverter.animationMeta("-1*4,1*0")).getAsJsonArray("frames").toString());
    }

    @Test
    void otherVersionsKeepTheirTextFiles() throws IOException {
        LegacyResourceConverter c = new LegacyResourceConverter();
        c.accept("assets/mod/textures/items/fuel.png", png(16, 48));
        c.accept("assets/mod/textures/items/fuel.txt", "0*2".getBytes(StandardCharsets.UTF_8));
        assertFalse(c.finish().containsKey("assets/mod/textures/items/fuel.png.mcmeta"));
    }
}
