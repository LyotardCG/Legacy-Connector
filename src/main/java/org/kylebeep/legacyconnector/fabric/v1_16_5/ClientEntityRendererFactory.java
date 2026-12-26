package org.kylebeep.legacyconnector.fabric.v1_16_5;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.server.packs.resources.ReloadableResourceManager;
import net.minecraft.world.entity.Entity;

/** Fabric API 1.16.5's {@code EntityRendererRegistry.Factory}: makes an entity renderer from the dispatcher (vanilla's provider since 1.17). */
@FunctionalInterface
public interface ClientEntityRendererFactory {
    EntityRenderer<? extends Entity> create(EntityRenderDispatcher manager, Context context);

    /** {@code EntityRendererRegistry.Context}. */
    final class Context {
        private final ItemRenderer itemRenderer;

        Context(ItemRenderer itemRenderer) {
            this.itemRenderer = itemRenderer;
        }

        public TextureManager getTextureManager() {
            return Minecraft.getInstance().getTextureManager();
        }

        public ReloadableResourceManager getResourceManager() {
            return (ReloadableResourceManager) Minecraft.getInstance().getResourceManager();
        }

        public ItemRenderer getItemRenderer() {
            return itemRenderer;
        }
    }
}
