package org.kylepitcock.legacyconnector.v1_16_5.client;

import java.io.File;
import java.lang.reflect.Field;
import java.nio.file.Path;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.ClientPackSource;

/**
 * Forward stage A1, 1.16's {@code Minecraft.clientPackSource} ({@code getClientPackSource()}, MCP {@code getPackFinder()} and
 * {@code downloadingPackFinder}): the game's client pack finder, a {@link DownloadingPackFinder1165}. Mods asked it for the game's own resource pack
 * ({@code getVanillaPack()}) to read vanilla assets, its asset index ({@code assetIndex}) to make their own finder, and replaced it with that finder
 * (the field written by reflection). 1.20.5 dropped the field: the answer is one finder whose {@code getVanillaPack()} is the game's own pack and whose
 * asset index is the game's, until a mod sets its own ({@code $set$clientPackSource} rows, reflective writes through the access rows).
 */
public final class ClientPackSource1165 {
    private static volatile DownloadingPackFinder1165 source;

    private ClientPackSource1165() {
    }

    public static DownloadingPackFinder1165 getClientPackSource(Minecraft minecraft) {
        DownloadingPackFinder1165 s = source;
        if (s == null) {
            synchronized (ClientPackSource1165.class) {
                s = source;
                if (s == null) source = s = gameFinder(minecraft);
            }
        }
        return s;
    }

    /** A mod's write of {@code Minecraft.clientPackSource}: its finder answers from now on (null: the game's again). */
    public static void setClientPackSource(Minecraft minecraft, DownloadingPackFinder1165 finder) {
        source = finder;
        if (finder != null && finder.ownDownload()) ServerPackDownloads1165.install(Minecraft.getInstance());
    }

    /** The finder a mod set, or the game's once asked for; null before either. */
    static DownloadingPackFinder1165 current() {
        return source;
    }

    /** A finder added to the repository's sources ({@code PackSources1165}): it becomes the game's finder, as 1.16's swap made it. */
    public static void adopt(Object finder) {
        if (finder instanceof DownloadingPackFinder1165 f) setClientPackSource(Minecraft.getInstance(), f);
    }

    private static DownloadingPackFinder1165 gameFinder(Minecraft minecraft) {
        File dir = minecraft != null ? new File(minecraft.gameDirectory, "server-resource-packs") : new File("server-resource-packs");
        return new DownloadingPackFinder1165(dir, new AssetIndex1165(gameAssets(minecraft)));
    }

    /** The game's asset index as the game reads it (its client pack source's index file system), or null. */
    static Path gameAssets(Minecraft minecraft) {
        if (minecraft == null) return null;
        try {
            Field sources = net.minecraft.server.packs.repository.PackRepository.class.getDeclaredField("sources");
            sources.setAccessible(true);
            for (Object s : (Iterable<?>) sources.get(minecraft.getResourcePackRepository())) {
                if (!(s instanceof ClientPackSource) || s instanceof DownloadingPackFinder1165) continue;
                Field dir = ClientPackSource.class.getDeclaredField("externalAssetDir");
                dir.setAccessible(true);
                return (Path) dir.get(s);
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            // no index: lookups answer null, as an empty 1.16 index did
        }
        return null;
    }
}
