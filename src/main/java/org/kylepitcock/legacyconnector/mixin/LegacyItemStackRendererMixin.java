package org.kylepitcock.legacyconnector.mixin;

import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.world.item.Item;
import org.kylepitcock.legacyconnector.v1_16_5.migrate.Client1165;
import org.spongepowered.asm.mixin.Mixin;

/**
 * Forge 1.16's {@code Item.getItemStackTileEntityRenderer()}, put back on the item with the renderer the layer gives it ({@link Client1165}), so that a
 * Forge 1.16 mod's mixin of it ({@code mixin-targets.tsv} E row) has its target. Forge 36's item renderer drew every built-in model item with the renderer
 * this method answers; {@link ItemRendererLegacyGetterMixin} asks it at the same place. Applied before mods' mixins.
 */
@Mixin(value = Item.class, priority = 100)
public abstract class LegacyItemStackRendererMixin implements Client1165.LegacyRendererGetter {
    @Override
    public BlockEntityWithoutLevelRenderer getItemStackTileEntityRenderer() {
        return Client1165.layerRenderer((Item) (Object) this);
    }
}
