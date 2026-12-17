package org.kylepitcock.legacyconnector.v1_7_10.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import java.io.InputStream;
import java.util.ArrayDeque;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;
import org.kylepitcock.legacyconnector.compat.jdk.ResourceCompat;
import org.kylepitcock.legacyconnector.core.Ids;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Legacy texture references that name a classpath file rather than an asset: {@code new ResourceLocation("/Reika/RotaryCraft/
 * Textures/GUI/dropgui-nei.png")} (domain {@code minecraft}, path with a leading slash and upper case), as Reika's NEI handlers
 * return from {@code getGuiTexture()}. 1.7.10 accepted any string as a location (its resource manager simply found nothing at
 * {@code assets/minecraft//Reika/...}); the modern game rejects the empty path segment in every resource pack, once per pack and
 * per frame. Such a path is read from the mods' class path instead (the loader keeps files outside {@code assets/} at their
 * original names) and registered once as a dynamic texture under {@code legacyconnector:classpath/<normalized path>}; a file that
 * does not exist gets the missing texture under that name, so the lookup is never repeated.
 */
public final class ClasspathTextures {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/Textures");
    private static final Map<String, ResourceLocation> LOCATIONS = new ConcurrentHashMap<>();
    /** Locations loaded (or found missing) already; the value is never retried. */
    private static final Set<ResourceLocation> DONE = ConcurrentHashMap.newKeySet();
    /** Locations waiting for the render thread. */
    private static final Set<ResourceLocation> QUEUED = ConcurrentHashMap.newKeySet();

    private ClasspathTextures() {}

    /** True for a legacy path naming a classpath file (leading slash) rather than an asset of a domain. */
    public static boolean isClasspath(String path) {
        return path != null && path.startsWith("/");
    }

    /** The modern location of a classpath texture path; PNG files are loaded (once, on the render thread). */
    public static ResourceLocation location(String path) {
        ResourceLocation rl = LOCATIONS.computeIfAbsent(path, ClasspathTextures::name);
        if (path.regionMatches(true, path.length() - 4, ".png", 0, 4)) ensure(rl, path);
        return rl;
    }

    private static ResourceLocation name(String path) {
        ArrayDeque<String> parts = new ArrayDeque<>();
        for (String part : Ids.normalizePath(path).split("/")) {
            if (part.isEmpty() || part.equals(".")) continue;
            if (part.equals("..")) {
                parts.pollLast();
                continue;
            }
            parts.addLast(part);
        }
        String joined = String.join("/", parts);
        return ResourceLocation.fromNamespaceAndPath("legacyconnector", "classpath/" + (joined.isEmpty() ? "unnamed" : joined));
    }

    private static void ensure(ResourceLocation rl, String path) {
        ensure(rl, path, null);
    }

    private interface Opener {
        InputStream open() throws Exception;
    }

    private static void ensure(ResourceLocation rl, String path, Opener opener) {
        if (DONE.contains(rl)) return;
        if (!RenderSystem.isOnRenderThread()) {
            if (QUEUED.add(rl)) RenderSystem.recordRenderCall(() -> {
                QUEUED.remove(rl);
                ensure(rl, path, opener);
            });
            return;
        }
        var mc = net.minecraft.client.Minecraft.getInstance();
        if (mc == null) return;
        var manager = mc.getTextureManager();
        if (manager == null || !DONE.add(rl)) return;
        // a legacy texture object registered under this name (TextureManager#loadTexture) stays
        if (manager.getTexture(rl, null) != null) return;
        NativeImage image = opener == null ? read(path) : read(path, opener);
        if (image == null) {
            LOG.warn(opener == null ? "A legacy texture names the class path file {}, which no mod contains" : "The mod-served legacy texture {} was not found", path);
            manager.register(rl, MissingTextureAtlasSprite.getTexture());
            return;
        }
        manager.register(rl, new DynamicTexture(image));
    }

    /**
     * A texture of a domain that a mod serves itself: 1.7.10 mods put their own manager into the resource manager's
     * {@code domainResourceManagers} (DragonAPI's {@code DirectResourceManager} answers {@code custom_path:Reika/...} from the class path),
     * and the game's texture loading asked it. The modern game knows nothing of it, so the image is read through that manager and
     * registered once under {@code legacyconnector:domain/<domain>/<path>}. Null when no mod serves the domain (an ordinary asset).
     */
    public static ResourceLocation modServed(String domain, String path) {
        if (domain == null || path == null || !path.regionMatches(true, path.length() - 4, ".png", 0, 4)) return null;
        legacyconnector.v1_7_10.net.minecraft.client.resources.IResourceManager own = modManager(domain);
        if (own == null) return null;
        String key = domain + ":" + path;
        ResourceLocation rl = LOCATIONS.computeIfAbsent(key, k -> {
            ResourceLocation named = name("/" + Ids.namespace(domain) + "/" + path);
            return ResourceLocation.fromNamespaceAndPath("legacyconnector", "domain/" + named.getPath().substring("classpath/".length()));
        });
        ensure(rl, key, () -> own.getResource(new legacyconnector.v1_7_10.net.minecraft.util.ResourceLocation(domain, path)).getInputStream());
        return rl;
    }

    /** The manager a mod installed for {@code domain}, or null (none, or one of the layer's own per-domain managers). */
    private static legacyconnector.v1_7_10.net.minecraft.client.resources.IResourceManager modManager(String domain) {
        try {
            var game = legacyconnector.v1_7_10.net.minecraft.client.Minecraft.getMinecraft().getResourceManager();
            if (!(game instanceof legacyconnector.v1_7_10.net.minecraft.client.resources.SimpleReloadableResourceManager s)) return null;
            Object own = s.domainResourceManagers.get(domain);
            if (own == game || own instanceof legacyconnector.v1_7_10.net.minecraft.client.resources.FallbackResourceManager) return null;
            return own instanceof legacyconnector.v1_7_10.net.minecraft.client.resources.IResourceManager m ? m : null;
        } catch (RuntimeException | LinkageError e) {
            return null; // no legacy client (server, or before it exists)
        }
    }

    /** The class path file {@code path} names (a texture pack's {@code getResourceAsStream}), or null. */
    public static InputStream open(String path) {
        String name = path;
        while (name.startsWith("/")) name = name.substring(1);
        ClassLoader[] loaders = {Thread.currentThread().getContextClassLoader(), ClasspathTextures.class.getClassLoader()};
        for (ClassLoader loader : loaders) {
            if (loader == null) continue;
            InputStream in = ResourceCompat.getResourceAsStream(loader, name);
            if (in != null) return in;
        }
        return null;
    }

    private static NativeImage read(String path, Opener opener) {
        try (InputStream in = opener.open()) {
            return in == null ? null : NativeImage.read(in);
        } catch (Exception e) {
            LOG.warn("Reading the legacy texture {} failed: {}", path, e.toString());
            return null;
        }
    }

    private static NativeImage read(String path) {
        String name = path;
        while (name.startsWith("/")) name = name.substring(1);
        ClassLoader[] loaders = {Thread.currentThread().getContextClassLoader(), ClasspathTextures.class.getClassLoader()};
        for (ClassLoader loader : loaders) {
            if (loader == null) continue;
            try (InputStream in = ResourceCompat.getResourceAsStream(loader, name)) {
                if (in != null) return NativeImage.read(in);
            } catch (Exception e) {
                LOG.warn("Reading the legacy texture {} failed: {}", path, e.toString());
                return null;
            }
        }
        return null;
    }
}
