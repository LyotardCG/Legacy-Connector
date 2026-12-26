package org.kylebeep.legacyconnector.core.pack;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import net.minecraft.SharedConstants;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.AbstractPackResources;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.server.packs.resources.IoSupplier;
import net.minecraftforge.event.AddPackFindersEvent;

/** Serves runtime resource packs registered by 1.12 mods through the normal modern resource stack. */
public final class LegacyRuntimePacks1122 extends AbstractPackResources {
    /** Serves the packs coremod hooks put behind the player's, not those below them. */
    private final boolean forced;
    /** The list of packs is made once per resource load, at the first question: the game may still be starting when it opens this pack. */
    private boolean listed;

    private LegacyRuntimePacks1122(String location, boolean forced) {
        super(location, true);
        this.forced = forced;
    }

    static void onAddPackFinders(AddPackFindersEvent event) {
        add(event, GeneratedPackOrder.ADDED_1122, "Legacy 1.12 runtime packs", false);
        try {
            if (org.kylebeep.legacyconnector.v1_12_2.client.CoremodSitesRender1122b.RESOURCE_PACKS_FORCED.listed())
                add(event, GeneratedPackOrder.FORCED_1122, "Legacy 1.12 forced packs", true);
        } catch (RuntimeException | LinkageError e) {
            // no hook places without the client
        }
    }

    private static void add(AddPackFindersEvent event, String id, String title, boolean forced) {
        Pack pack = Pack.readMetaAndCreate(id, Component.literal(title), true, name -> new LegacyRuntimePacks1122(name, forced),
                PackType.CLIENT_RESOURCES, Pack.Position.TOP, PackSource.BUILT_IN);
        if (pack != null) event.addRepositorySource(consumer -> consumer.accept(pack));
    }

    @Override public IoSupplier<InputStream> getRootResource(String... elements) {
        if (elements.length != 1 || !elements[0].equals("pack.mcmeta")) return null;
        int format = SharedConstants.getCurrentVersion().getPackVersion(PackType.CLIENT_RESOURCES);
        byte[] bytes = ("{\"pack\":{\"pack_format\":" + format + ",\"description\":\"Legacy runtime packs\"}}").getBytes(StandardCharsets.UTF_8);
        return () -> new ByteArrayInputStream(bytes);
    }

    @Override public IoSupplier<InputStream> getResource(PackType type, ResourceLocation location) {
        if (type != PackType.CLIENT_RESOURCES) return null;
        // Same early-scan guard as getNamespaces: touching the 1.12.2 Minecraft shim inside Minecraft.<init> poisons its class initializer for good.
        if (!clientReady()) return null;
        var legacy = new legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation(location.getNamespace(), location.getPath());
        try {
            if (!legacyconnector.v1_12_2.net.minecraft.client.Minecraft.getMinecraft().mcc$runtimeExtraPackExists(legacy, forced)) return null;
        } catch (RuntimeException | LinkageError e) { return null; }
        IoSupplier<InputStream> raw = () -> {
            InputStream in = legacyconnector.v1_12_2.net.minecraft.client.Minecraft.getMinecraft().mcc$runtimeExtraPackStream(legacy, forced);
            if (in == null) throw new java.io.FileNotFoundException(location.toString());
            return in;
        };
        return location.getPath().startsWith("blockstates/") ? blockstate(location, raw) : raw;
    }

    /**
     * These packs lie above the generated one, whose filter only hides the files below it. The game lists blockstate files, and these packs list
     * nothing; whoever asks for one by its name (models loaded on demand) got the 1.12 file on top of its translation, and a file that cannot be
     * read drops the whole stack: the block drew as the missing model. The translation was made from this file, so it stands alone. A pack may also
     * claim a name it has no file for (its own block names are asked with a prefix only): that is no file.
     */
    static IoSupplier<InputStream> blockstate(ResourceLocation location, IoSupplier<InputStream> raw) {
        if (GeneratedPack.hasBlockstate(location)) return null;
        byte[] bytes;
        try (InputStream in = raw.get()) {
            bytes = in.readAllBytes();
        } catch (IOException | RuntimeException e) {
            return null;
        }
        return () -> new ByteArrayInputStream(bytes);
    }

    private static boolean clientReady() {
        net.minecraft.client.Minecraft modernMc = net.minecraft.client.Minecraft.getInstance();
        return modernMc != null && modernMc.getMainRenderTarget() != null && modernMc.renderBuffers() != null;
    }

    @Override public Set<String> getNamespaces(PackType type) {
        Set<String> result = new HashSet<>();
        if (type == PackType.CLIENT_RESOURCES) {
            // Another mod (e.g. respackopts) can scan and open packs inside Minecraft.<init> before the client render target exists.
            // No 1.12.2 mod has registered runtime extra packs yet at that point; avoid initializing the 1.12.2 Minecraft shim early.
            if (!clientReady()) return result;
            try {
                if (!forced && !listed) {
                    listed = true;
                    legacyconnector.v1_12_2.net.minecraft.client.Minecraft.getMinecraft().mcc$listPacks();
                }
                for (String domain : legacyconnector.v1_12_2.net.minecraft.client.Minecraft.getMinecraft().mcc$runtimeExtraPackDomains(forced))
                    if (ResourceLocation.isValidNamespace(domain)) result.add(domain);
            } catch (RuntimeException | LinkageError ignored) { }
        }
        return result;
    }

    // The 1.12 IResourcePack interface has no listing operation; named lookups still work.
    @Override public void listResources(PackType type, String namespace, String path, ResourceOutput output) { }
    @Override public void close() { }
}
