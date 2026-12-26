package org.kylebeep.legacyconnector.mixin;

import net.minecraft.client.gui.Font;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.entity.EntityType;
import org.kylebeep.legacyconnector.core.problems.LegacyProblems;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * A legacy mod's entity type that has no renderer once the dispatcher built them (the mod's client setup failed before it registered that one, the
 * failure contained and logged) gets one that draws nothing, so the entity is invisible instead of crashing the client the first time one comes
 * into view (vanilla's {@code shouldRender} assumes a renderer for every type). Vanilla and modern mods' types are left alone.
 */
@Mixin(EntityRenderDispatcher.class)
public abstract class LegacyEntityRendererFallbackMixin {
    @Shadow private Map<EntityType<?>, EntityRenderer<?>> renderers;
    @Shadow @Final private ItemRenderer itemRenderer;
    @Shadow @Final private BlockRenderDispatcher blockRenderDispatcher;
    @Shadow @Final private ItemInHandRenderer itemInHandRenderer;
    @Shadow @Final private EntityModelSet entityModels;
    @Shadow @Final private Font font;

    @Inject(method = "onResourceManagerReload", at = @At("TAIL"))
    private void legacyconnector$fallbackRenderers(ResourceManager resources, CallbackInfo ci) {
        List<EntityType<?>> missing = new ArrayList<>();
        for (EntityType<?> type : BuiltInRegistries.ENTITY_TYPE) {
            if (renderers.containsKey(type)) continue;
            if (LegacyProblems.isLegacyNamespace(BuiltInRegistries.ENTITY_TYPE.getKey(type).getNamespace())) missing.add(type);
        }
        if (missing.isEmpty()) return;
        EntityRendererProvider.Context context = new EntityRendererProvider.Context((EntityRenderDispatcher) (Object) this, itemRenderer,
                blockRenderDispatcher, itemInHandRenderer, resources, entityModels, font);
        Map<EntityType<?>, EntityRenderer<?>> all = new HashMap<>(renderers);
        List<String> names = new ArrayList<>();
        for (EntityType<?> type : missing) {
            all.put(type, new NoopRenderer<>(context));
            names.add(BuiltInRegistries.ENTITY_TYPE.getKey(type).toString());
        }
        renderers = all;
        org.kylebeep.legacyconnector.v1_14_4.migrate.ClassRenderers1144.missing(missing);
        LoggerFactory.getLogger("LegacyConnector/Render").warn("Legacy entities without a renderer (their mod registered none, often because its client"
                + " setup failed earlier in the log); they render nothing: {}", names);
    }
}
