package org.kylepitcock.legacyconnector.mixin;

import com.mojang.datafixers.util.Pair;
import com.mojang.logging.LogUtils;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.Optional;
import java.util.Collection;
import java.util.Map;
import java.util.Set;
import java.util.Queue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import javax.annotation.Nullable;
import net.minecraft.client.renderer.texture.Stitcher;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.metadata.animation.AnimationMetadataSection;
import net.minecraft.client.resources.metadata.animation.FrameSize;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import org.kylepitcock.legacyconnector.v1_16_5.client.SpriteInfo1165;
import org.kylepitcock.legacyconnector.v1_16_5.migrate.PngInfo1165;
import org.kylepitcock.legacyconnector.v1_19_2.migrate.LegacyAtlasPoints1192;
import org.kylepitcock.legacyconnector.v1_19_2.migrate.LegacySpriteInfo1192;
import org.kylepitcock.legacyconnector.v1_19_2.migrate.TextureResources1192;
import org.slf4j.Logger;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/**
 * Puts back two points of Minecraft 1.19.2's atlas loading (mixin-targets.tsv E rows) for legacy mixins into them; 1.19.3 moved the loading into
 * {@code SpriteLoader}, which calls them through {@link LegacyAtlasPoints1192} when a legacy mixin applied to the atlas
 * ({@code LegacyMixinPlugin.LEGACY_TEXTURE_ATLAS}; {@code SpriteLoaderLegacy1201Mixin}).
 * <ul>
 * <li>{@code lambda$getBasicSpriteInfos$2(name, resourceManager, queue)}: 1.19.2 read one texture's PNG header and animation section and queued its
 * {@code TextureAtlasSprite.Info} (the frame size). The copy has 1.19.2's locals in their order (file, resource, PNG info, animation, frame size, info)
 * and reads the resource the 1.21.1 atlas source found; the loader uses the queued info's frame size.</li>
 * <li>{@code getLoadedSprites(resourceManager, stitcher, mipLevel)}: its result was the atlas's stitched sprites; it answers the 1.21.1 ones, and the
 * loader keeps any sprite a mixin put in their place.</li>
 * <li>{@code getBasicSpriteInfos(resourceManager, names)}, 1.19.2's loop over the per-texture step, and {@code getResourceLocation(name)}, a texture's
 * file: a library's variant for a performance mod's atlas code injects at the loop's return and reads each texture's metadata through the file lookup
 * (Fusion's for ModernFix). The loader reaches the per-texture step through the loop, one texture at a time, with the atlas load's resource manager
 * answering the texture's 1.19.2 file with the resource the 1.21.1 source found ({@code TextureResources1192}: a sprite name need not be a file now);
 * the calls are serialized per atlas (mixins keep what they gather in plain maps of the atlas).</li>
 * </ul>
 * The same two points in 1.16.5's shape (1.16 mods' mixins; the queue is a {@code ConcurrentLinkedQueue}, the info 1.16's {@link SpriteInfo1165}):
 * <ul>
 * <li>{@code lambda$getBasicSpriteInfos$2(name, resourceManager, queue)}: 1.16's locals (file, resource) where 1.16 read the PNG header. The info a
 * mixin queued in place of the atlas's (a mod's own texture type, its frame size) is kept for the stitched-sprite step.</li>
 * <li>{@code lambda$getLoadedSprites$4(mipLevel, queue, futures, resourceManager, info, atlasWidth, atlasHeight, x, y)}: 1.16 loaded each stitched
 * sprite here. The 1.21.1 loader already made it; the copy is called with the info kept for that texture and the sprite's place, and a sprite a
 * mixin queued there (after the futures it added are done) takes the place of the one the loader made.</li>
 * </ul>
 */
@Mixin(value = TextureAtlas.class, priority = 100)
public abstract class TextureAtlasLegacy1192Mixin implements LegacyAtlasPoints1192 {
    @Unique
    private static final Logger LC$LOGGER = LogUtils.getLogger();
    /** The resource the 1.21.1 atlas source found for the texture being read on this thread. */
    @Unique
    private static final ThreadLocal<Resource> LC$RESOURCE = new ThreadLocal<>();

    @Unique
    private List<TextureAtlasSprite> lc$stitched;

    /** The 1.16 infos the 1.16 per-texture step queued during this load, by their names, for the 1.16 stitched-sprite step. */
    @Unique
    private final Map<ResourceLocation, SpriteInfo1165> lc$infos1165 = new ConcurrentHashMap<>();
    /** The infos queued for a texture when they are not just the texture's own (the atlas stitches them in its place, {@link #legacyconnector$entries}). */
    @Unique
    private final Map<ResourceLocation, List<SpriteInfo1165>> lc$queued1165 = new ConcurrentHashMap<>();

    @Override
    @Nullable
    public LegacySpriteInfo1192 legacyconnector$spriteInfo(ResourceLocation name, Resource resource, @Nullable ResourceManager resourceManager) {
        Collection<LegacySpriteInfo1192> infos;
        ConcurrentLinkedQueue<SpriteInfo1165> queue1165 = new ConcurrentLinkedQueue<>();
        LC$RESOURCE.set(resource);
        try {
            // the texture's 1.19.2 file is the resource the 1.21.1 atlas source found (its sprite name need not be a file now)
            ResourceManager resources = new TextureResources1192(resourceManager, getResourceLocation(name), resource);
            synchronized (this) {
                infos = getBasicSpriteInfos(resources, Set.of(name));
                lambda$getBasicSpriteInfos$2(name, resources, queue1165);
            }
        } finally {
            LC$RESOURCE.remove();
        }
        // what the 1.19.2 step queued: the texture's own info, or what a mod's handler put there instead (a mod's 1.16 infos, a modern SpriteContents)
        LegacySpriteInfo1192 info = null;
        List<SpriteInfo1165> foreign = new java.util.ArrayList<>();
        for (Object each : infos == null ? List.of() : (Collection<?>) infos) {
            if (each instanceof LegacySpriteInfo1192 own) {
                if (info == null) info = own;
            } else if (each instanceof SpriteInfo1165 piece) {
                foreign.add(piece);
            } else if (each instanceof net.minecraft.client.renderer.texture.SpriteContents contents) {
                if (info == null) info = new LegacySpriteInfo1192(name, contents.width(), contents.height(), null);
            }
        }
        List<SpriteInfo1165> queued1165 = new java.util.ArrayList<>(queue1165);
        if (!foreign.isEmpty()) {
            // 1.16 infos in the 1.19.2 queue: pieces a mod queued in the texture's place, as in the 1.16 step
            queued1165 = foreign;
            if (info == null) info = new LegacySpriteInfo1192(name, -1, -1, null);
        }
        for (SpriteInfo1165 each : queued1165) lc$infos1165.put(each.name(), each);
        if (queued1165.size() != 1 || !queued1165.get(0).name().equals(name)) {
            // a mixin queued its own pieces instead of the texture (or nothing): stitched in its place; the texture itself loads as it is
            lc$queued1165.put(name, queued1165);
            return info;
        }
        if (info == null) return null;
        SpriteInfo1165 info1165 = queued1165.get(0);
        // each copy computed the texture's own frame size; one a mixin changed differs from it
        if (info1165.width() != info.width || info1165.height() != info.height) {
            info.width = info1165.width();
            info.height = info1165.height();
        }
        return info;
    }

    @Override
    public List<net.minecraft.client.renderer.texture.SpriteContents> legacyconnector$entries(List<net.minecraft.client.renderer.texture.SpriteContents> contents) {
        if (lc$queued1165.isEmpty()) return contents;
        List<net.minecraft.client.renderer.texture.SpriteContents> out = new java.util.ArrayList<>(contents.size());
        for (net.minecraft.client.renderer.texture.SpriteContents each : contents) {
            List<SpriteInfo1165> pieces = lc$queued1165.remove(each.name());
            if (pieces == null) {
                out.add(each);
                continue;
            }
            each.close();
            for (SpriteInfo1165 piece : pieces) out.add(lc$placeholder(piece));
        }
        return out;
    }

    /** An entry of a 1.16 info's size, blank: the 1.16 stitched-sprite step puts the mod's sprite in its place. */
    @Unique
    private static net.minecraft.client.renderer.texture.SpriteContents lc$placeholder(SpriteInfo1165 info) {
        return new net.minecraft.client.renderer.texture.SpriteContents(info.name(), new FrameSize(info.width(), info.height()),
                new com.mojang.blaze3d.platform.NativeImage(info.width(), info.height(), true), net.minecraft.server.packs.resources.ResourceMetadata.EMPTY);
    }

    @Override
    public List<TextureAtlasSprite> legacyconnector$loadedSprites(List<TextureAtlasSprite> stitched, Stitcher<?> stitcher, int mipLevel) {
        lc$stitched = stitched;
        try {
            List<TextureAtlasSprite> sprites = getLoadedSprites(null, stitcher, mipLevel);
            if (sprites != null) lc$loaded1165(sprites, stitcher, mipLevel);
            return sprites;
        } finally {
            lc$stitched = null;
            lc$infos1165.clear();
            lc$queued1165.clear();
        }
    }

    /**
     * 1.16's stitched-sprite step for each sprite whose 1.16 info was kept, into one queue as 1.16's atlas collected them (a mod may queue the sprites
     * of several places from one call, once all of them are placed); after the futures the calls added are done, each queued sprite takes the place
     * of the sprite of the same name.
     */
    @Unique
    private void lc$loaded1165(List<TextureAtlasSprite> sprites, Stitcher<?> stitcher, int mipLevel) {
        ConcurrentLinkedQueue<TextureAtlasSprite> queue = new ConcurrentLinkedQueue<>();
        List<CompletableFuture<?>> futures = new java.util.ArrayList<>();
        Map<ResourceLocation, Integer> places = new java.util.HashMap<>();
        for (int i = 0; i < sprites.size(); i++) {
            TextureAtlasSprite sprite = sprites.get(i);
            SpriteInfo1165 info = sprite == null ? null : lc$infos1165.get(sprite.contents().name());
            if (info == null) continue;
            places.put(sprite.contents().name(), i);
            lambda$getLoadedSprites$4(mipLevel, queue, futures, null, info, stitcher.getWidth(), stitcher.getHeight(), sprite.getX(), sprite.getY());
        }
        CompletableFuture.allOf(futures.toArray(CompletableFuture[]::new)).join();
        for (TextureAtlasSprite own : queue) {
            Integer place = places.get(own.contents().name());
            if (place != null) sprites.set(place, own);
        }
    }

    /** 1.16.5 {@code getBasicSpriteInfos}' per-texture step: see the class comment (locals: file, resource, as 1.16's at the PNG header). */
    private void lambda$getBasicSpriteInfos$2(ResourceLocation name, ResourceManager resourceManager, ConcurrentLinkedQueue<SpriteInfo1165> queue) {
        ResourceLocation file = name.withPath(path -> "textures/" + path + ".png");
        Resource resource = lc$resource(resourceManager, file).orElse(null);
        if (resource == null) {
            LC$LOGGER.error("Using missing texture, unable to load {}", file);
            return;
        }
        PngInfo1165 pnginfo;
        try (InputStream inputstream = resource.open()) {
            pnginfo = new PngInfo1165(resource.toString(), inputstream);
        } catch (IOException ioexception) {
            LC$LOGGER.error("Using missing texture, unable to load {} : {}", file, ioexception);
            return;
        }
        AnimationMetadataSection animationmetadatasection = lc$animation(file, resource);
        if (animationmetadatasection == null) return;
        Pair<Integer, Integer> pair = lc$frameSize(animationmetadatasection, pnginfo.width, pnginfo.height);
        queue.add(new SpriteInfo1165(name, pair.getFirst(), pair.getSecond(), animationmetadatasection));
    }

    /** 1.16.5 {@code getLoadedSprites}' per-sprite step: 1.21.1's loader made the sprite already, so the copy itself adds nothing (see the class comment). */
    private void lambda$getLoadedSprites$4(int mipLevel, ConcurrentLinkedQueue<TextureAtlasSprite> queue, List<CompletableFuture<?>> futures,
            ResourceManager resourceManager, SpriteInfo1165 info, int atlasWidth, int atlasHeight, int x, int y) {
    }

    /** 1.19.2 {@code getBasicSpriteInfos}: each texture's info through the per-texture step (see the class comment). */
    private Collection<LegacySpriteInfo1192> getBasicSpriteInfos(ResourceManager resourceManager, Set<ResourceLocation> names) {
        Queue<LegacySpriteInfo1192> queue = new ConcurrentLinkedQueue<>();
        for (ResourceLocation name : names) lambda$getBasicSpriteInfos$2(name, resourceManager, queue);
        return queue;
    }

    /** 1.19.2 {@code getResourceLocation}: the texture's file. */
    private ResourceLocation getResourceLocation(ResourceLocation name) {
        return name.withPath(path -> "textures/" + path + ".png");
    }

    /** 1.19.2 {@code getBasicSpriteInfos}' per-texture step: see the class comment. */
    private void lambda$getBasicSpriteInfos$2(ResourceLocation name, ResourceManager resourceManager, Queue<LegacySpriteInfo1192> queue) {
        ResourceLocation file = getResourceLocation(name);
        Optional<Resource> optional = lc$resource(resourceManager, file);
        if (optional.isEmpty()) {
            LC$LOGGER.error("Using missing texture, file {} not found", file);
            return;
        }
        Resource resource = optional.get();
        PngInfo1165 pnginfo = lc$png(file, resource);
        if (pnginfo == null) return;
        AnimationMetadataSection animationmetadatasection = lc$animation(file, resource);
        if (animationmetadatasection == null) return;
        Pair<Integer, Integer> pair = lc$frameSize(animationmetadatasection, pnginfo.width, pnginfo.height);
        LegacySpriteInfo1192 info = new LegacySpriteInfo1192(name, pair.getFirst(), pair.getSecond(), animationmetadatasection);
        queue.add(info);
    }

    /** 1.19.2 {@code getLoadedSprites}: the atlas's stitched sprites (a list mixins may change). */
    private List<TextureAtlasSprite> getLoadedSprites(ResourceManager resourceManager, Stitcher<?> stitcher, int mipLevel) {
        return lc$stitched;
    }

    @Unique
    private static Optional<Resource> lc$resource(@Nullable ResourceManager resourceManager, ResourceLocation file) {
        Resource found = LC$RESOURCE.get();
        if (found != null) return Optional.of(found);
        return resourceManager == null ? Optional.empty() : resourceManager.getResource(file);
    }

    @Unique
    @Nullable
    private static PngInfo1165 lc$png(ResourceLocation file, Resource resource) {
        try (InputStream inputstream = resource.open()) {
            return new PngInfo1165(file.toString(), inputstream);
        } catch (IOException ioexception) {
            LC$LOGGER.error("Using missing texture, unable to load {} : {}", file, ioexception);
            return null;
        }
    }

    @Unique
    @Nullable
    private static AnimationMetadataSection lc$animation(ResourceLocation file, Resource resource) {
        try {
            return resource.metadata().getSection(AnimationMetadataSection.SERIALIZER).orElse(AnimationMetadataSection.EMPTY);
        } catch (Exception exception) {
            LC$LOGGER.error("Unable to parse metadata from {} : {}", file, exception);
            return null;
        }
    }

    /** 1.19.2 {@code AnimationMetadataSection.getFrameSize(width, height)}: 1.19.3 answers a {@code FrameSize}. */
    @Unique
    private static Pair<Integer, Integer> lc$frameSize(AnimationMetadataSection section, int width, int height) {
        FrameSize size = section.calculateFrameSize(width, height);
        return Pair.of(size.width(), size.height());
    }
}
