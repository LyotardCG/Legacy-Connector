package org.kylebeep.legacyconnector.v1_20_1.migrate;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.renderer.texture.SpriteLoader;
import net.minecraft.client.renderer.texture.atlas.SpriteResourceLoader;
import net.minecraft.client.renderer.texture.atlas.SpriteSourceList;
import net.minecraft.server.packs.resources.ResourceManager;

/**
 * A mod that builds its own atlas on 1.20.1: the sprites its source list named were {@code Supplier<SpriteContents>}s; 1.20.2 made them functions of the
 * loader that reads the textures.
 */
public final class SpriteSuppliersClient1201 {
    private SpriteSuppliersClient1201() {}

    /** {@code SpriteResourceLoader.list(manager)} (the class is {@code SpriteSourceList} now): the sprites as suppliers, read with vanilla's own metadata. */
    public static List<Supplier<SpriteContents>> list(SpriteSourceList sources, ResourceManager manager) {
        SpriteResourceLoader loader = SpriteResourceLoader.create(SpriteLoader.DEFAULT_METADATA_SECTIONS);
        List<Supplier<SpriteContents>> out = new ArrayList<>();
        for (Function<SpriteResourceLoader, SpriteContents> sprite : sources.list(manager)) out.add(() -> sprite.apply(loader));
        return out;
    }

    /** {@code SpriteLoader.runSpriteSuppliers(suppliers, executor)}. */
    public static CompletableFuture<List<SpriteContents>> run(List<Supplier<SpriteContents>> suppliers, Executor executor) {
        List<Function<SpriteResourceLoader, SpriteContents>> sprites = new ArrayList<>();
        for (Supplier<SpriteContents> sprite : suppliers) sprites.add(loader -> sprite.get());
        return SpriteLoader.runSpriteSuppliers(SpriteResourceLoader.create(SpriteLoader.DEFAULT_METADATA_SECTIONS), sprites, executor);
    }
}
