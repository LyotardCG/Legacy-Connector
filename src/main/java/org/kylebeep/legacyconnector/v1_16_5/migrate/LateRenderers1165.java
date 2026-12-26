package org.kylebeep.legacyconnector.v1_16_5.migrate;

import com.google.common.collect.ImmutableMap;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.fml.ModLoader;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * A renderer a 1.16 mod binds after the game built its renderers. 1.21.1 builds the entity and block entity renderers from vanilla's provider maps
 * when resources reload ({@code EntityRenderDispatcher}/{@code BlockEntityRenderDispatcher.onResourceManagerReload}); Forge 36 mods bind theirs in
 * {@code FMLClientSetupEvent} or later, which can come after that build. The provider then also goes into the live dispatcher, built with the context
 * the dispatcher's own reload gives (the game's renderers, models and font), on the render thread, so the renderer draws without waiting for the next
 * reload; the next reload builds it again from the provider map like every other. A dispatcher that has not built its renderers yet, or that already
 * has one for the type (a reload since the binding), is left alone. A late entity renderer then gets its own {@code EntityRenderersEvent.AddLayers},
 * which holds only that renderer (and no player skins), so other mods' listeners add their layers to it as the reload's event would have, and the
 * renderers that already have their layers are not offered twice. The event goes to each mod the way {@code ModLoader.postEvent} sends it (every
 * priority, mods in order), but a listener that fails (one that expects a vanilla renderer in the event) stops only itself.
 */
public final class LateRenderers1165 {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/1.16.5");

    private LateRenderers1165() {}

    /** The dispatcher's map with the new renderer added, or null when there is nothing to add (not built yet, or the type has one). */
    static <K, V> Map<K, V> with(Map<K, V> built, K key, Supplier<? extends V> renderer) {
        if (built.isEmpty() || built.containsKey(key)) return null;
        return ImmutableMap.<K, V>builder().putAll(built).put(key, renderer.get()).build();
    }

    /** The map without the entry of {@code key} when that is only a stand-in, which a real renderer replaces. */
    static <K, V> Map<K, V> withoutStandIn(Map<K, V> built, K key, java.util.function.Predicate<? super V> standIn) {
        V now = built.get(key);
        if (now == null || !standIn.test(now)) return built;
        Map<K, V> rest = new java.util.HashMap<>(built);
        rest.remove(key);
        return rest;
    }

    /** Binds a provider after the renderers were built, for the next reloads and in the live dispatcher. */
    public static void bind(EntityType<?> type, EntityRendererProvider<?> provider) {
        legacyconnector.v1_20_1.ForgeApiTailClient1201.registerEntityProvider(type, provider);
        entity(type, provider);
    }

    static void entity(EntityType<?> type, EntityRendererProvider<?> provider) {
        Minecraft mc = Minecraft.getInstance();
        if (mc == null) return;
        mc.execute(() -> {
            EntityRenderDispatcher d = mc.getEntityRenderDispatcher();
            EntityRendererProvider.Context context = new EntityRendererProvider.Context(d, mc.getItemRenderer(), mc.getBlockRenderer(),
                    d.getItemInHandRenderer(), mc.getResourceManager(), mc.getEntityModels(), mc.font);
            // a type without a renderer got one that draws nothing when the dispatcher built them (LegacyEntityRendererFallbackMixin)
            var next = with(withoutStandIn(d.renderers, type, r -> r.getClass() == net.minecraft.client.renderer.entity.NoopRenderer.class), type,
                    () -> provider.create(context));
            if (next == null) return;
            d.renderers = next;
            if (!ModLoader.hasErrors()) addLayers(new EntityRenderersEvent.AddLayers(Map.of(type, next.get(type)), Map.of(), context), ModList.get()::forEachModInOrder);
        });
    }

    /** Sends the late renderer's {@code AddLayers} to every mod, each priority in turn, mods in load order; a mod whose listener fails is logged and skipped. */
    static void addLayers(EntityRenderersEvent.AddLayers event, java.util.function.Consumer<java.util.function.Consumer<ModContainer>> mods) {
        for (EventPriority priority : EventPriority.values()) {
            mods.accept(mod -> {
                try {
                    mod.acceptEvent(priority, event);
                } catch (RuntimeException e) {
                    LOG.warn("{}'s layers for the late renderer of {} failed: {}", mod.getModId(), event.getEntityTypes(), e.toString());
                }
            });
        }
    }

    static void blockEntity(BlockEntityType<?> type, BlockEntityRendererProvider<?> provider) {
        Minecraft mc = Minecraft.getInstance();
        if (mc == null) return;
        mc.execute(() -> {
            BlockEntityRenderDispatcher d = mc.getBlockEntityRenderDispatcher();
            var next = with(d.renderers, type, () -> provider.create(new BlockEntityRendererProvider.Context(d, mc.getBlockRenderer(), mc.getItemRenderer(),
                    mc.getEntityRenderDispatcher(), mc.getEntityModels(), mc.font)));
            if (next != null) d.renderers = next;
        });
    }
}
