package org.kylepitcock.legacyconnector.mixin;

import net.minecraft.client.renderer.entity.ItemRenderer;
import org.kylepitcock.legacyconnector.v1_19_2.migrate.Render1192;
import org.kylepitcock.legacyconnector.v1_20_1.migrate.CompatBufferBuilder;
import org.spongepowered.asm.mixin.Mixin;

/**
 * 1.19.2's {@code ItemRenderer.fillRect(builder, x, y, width, height, r, g, b, a)} (the durability bar's quads), put back for mods' invokers of it
 * ({@code E} row of {@code forward/1.20.1/mixin-targets.tsv}): an item renderer of their own that draws its decorations itself. 1.20 draws the bar
 * through {@code GuiGraphics.fill}, which this does on the graphics the GUI drawing is on.
 */
@Mixin(value = ItemRenderer.class, priority = 100)
public abstract class ItemRendererFillRectLegacy1192Mixin {
    private void fillRect(CompatBufferBuilder builder, int x, int y, int width, int height, int red, int green, int blue, int alpha) {
        Render1192.fillRect(x, y, width, height, red, green, blue, alpha);
    }
}
