package org.kylebeep.legacyconnector.v1_7_10.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.v1_7_10.net.minecraft.client.renderer.Tessellator;
import legacyconnector.v1_7_10.net.minecraft.client.renderer.texture.TextureManager;
import org.junit.jupiter.api.Test;

/**
 * The render log's description of a block's first quad. A 1.4.7 renderer that bound a sprite sheet draws with UVs that are positions in that
 * sheet; looked up in the block atlas as they are, they named an unrelated sprite of another mod ("RedPower panel -> sprite xycraft..."),
 * which looked like cross-mod texture mixing. The description names the sheet and the tile bake() maps the quad to.
 */
class IsbrhDescribeSheetTest {
    /** Binding a sheet asks the old {@code Minecraft}, whose class needs a game folder; without one it stays broken for every later test. */
    @org.junit.jupiter.api.BeforeAll
    static void gameFolder(@org.junit.jupiter.api.io.TempDir java.nio.file.Path gameDir) {
        if (net.neoforged.fml.loading.FMLPaths.GAMEDIR.get() == null) net.neoforged.fml.loading.FMLPaths.loadAbsolutePaths(gameDir);
    }

    @Test
    void aSheetQuadIsDescribedByItsSheetAndTile() {
        RenderContext.Capture capture = RenderContext.beginCapture();
        Tessellator tessellator = Tessellator.mcc$get$instance();
        try {
            tessellator.startDrawingQuads();
            TextureManager.INSTANCE.bindTexture("/somemod/sheet.png");
            // tile column 8, row 4 of the 16x16 sheet: index 72
            double u0 = 8 / 16.0, u1 = 9 / 16.0, v0 = 4 / 16.0, v1 = 5 / 16.0;
            tessellator.addVertexWithUV(0, 0, 0, u0, v0);
            tessellator.addVertexWithUV(1, 0, 0, u1, v0);
            tessellator.addVertexWithUV(1, 1, 0, u1, v1);
            tessellator.addVertexWithUV(0, 1, 0, u0, v1);
            tessellator.draw();

            assertEquals(1, capture.size());
            assertEquals(72, IsbrhQuads.sheetTileIndex(capture, 0));
            String text = IsbrhQuads.describe(capture);
            assertTrue(text.contains("on 1.4.7 sheet /somemod/sheet.png, tile 72 -> "), text);
            assertFalse(text.contains("OUTSIDE every sprite"), text);
            assertFalse(text.contains("atlas lookup failed"), "the raw sheet UVs must not be looked up in the atlas: " + text);
        } finally {
            tessellator.mcc$reset();
            RenderContext.endCapture();
        }
    }

    @Test
    void anAtlasQuadIsStillLookedUpInTheAtlas() {
        RenderContext.Capture capture = RenderContext.beginCapture();
        Tessellator tessellator = Tessellator.mcc$get$instance();
        try {
            tessellator.startDrawingQuads();
            tessellator.addVertexWithUV(0, 0, 0, 0.1, 0.1);
            tessellator.addVertexWithUV(1, 0, 0, 0.2, 0.1);
            tessellator.addVertexWithUV(1, 1, 0, 0.2, 0.2);
            tessellator.addVertexWithUV(0, 1, 0, 0.1, 0.2);
            tessellator.draw();

            String text = IsbrhQuads.describe(capture);
            assertFalse(text.contains("1.4.7 sheet"), text);
            assertTrue(text.contains(" -> ") || text.contains("atlas lookup failed"), text);
        } finally {
            tessellator.mcc$reset();
            RenderContext.endCapture();
        }
    }
}
