package org.kylepitcock.legacyconnector.v1_16_5.client;

import java.io.File;
import java.net.MalformedURLException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.ClientPackSource;
import net.minecraft.client.resources.server.DownloadedPackSource;
import net.minecraft.server.packs.VanillaPackResources;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.world.level.validation.DirectoryValidator;

/**
 * 1.16's {@code ClientPackSource} (MCP {@code DownloadingPackFinder}; forward stage A1, mc-classes.tsv): the client's built-in packs and the server's
 * resource pack. 1.21.1 split it: {@link ClientPackSource} lists the built-in packs, {@link DownloadedPackSource} downloads, checks and applies server
 * packs through its queue. The game's own finder ({@code Minecraft.clientPackSource}, {@link ClientPackSource1165}) is one of these; a mod may make its
 * own (a subclass) and put it in that field and the repository's sources: the layer then answers the field with it
 * ({@link ClientPackSource1165#setClientPackSource}) and the repository keeps its real sources (adding this one would list the built-in packs twice,
 * {@code PackSources1165}).
 * <p>
 * The server pack operations go to the game's {@link DownloadedPackSource}: {@link #downloadAndSelectResourcePack} pushes the pack (the queue
 * downloads, checks the hash and reloads), {@link #setServerPack} pushes a local file, {@link #clearServerPack} drops them. A subclass with its own
 * {@code downloadAndSelectResourcePack} downloads the server's packs itself, as in 1.16: the queue's downloader hands each request to it
 * ({@link ServerPackDownloads1165}), and the file it then selects ({@code setServerPack}) is the download's result rather than a second push.
 */
public class DownloadingPackFinder1165 extends ClientPackSource implements org.kylepitcock.legacyconnector.v1_19_2.migrate.RepositorySource1192 {
    /** 1.16's fields, by their names (mods read them by reflection). */
    private final File serverPackDir;
    private final AssetIndex1165 assetIndex;
    /** Set while the queue downloads through this finder's own download: the file its {@code setServerPack} selects. */
    private volatile CompletableFuture<Path> capture;

    public DownloadingPackFinder1165(File serverPackDir, AssetIndex1165 assetIndex) {
        super(assetsPath(), validator());
        this.serverPackDir = serverPackDir;
        this.assetIndex = assetIndex;
    }

    private static Path assetsPath() {
        Minecraft mc = Minecraft.getInstance();
        return mc != null ? mc.gameDirectory.toPath().resolve("assets") : Path.of("assets").toAbsolutePath();
    }

    private static DirectoryValidator validator() {
        Minecraft mc = Minecraft.getInstance();
        return mc != null ? mc.directoryValidator() : new DirectoryValidator(path -> false);
    }

    /** The game's own vanilla pack (1.20.5 keeps it in the game, not in the source). */
    @Override
    public VanillaPackResources getVanillaPack() {
        Minecraft mc = Minecraft.getInstance();
        return mc != null ? mc.getVanillaPackResources() : super.getVanillaPack();
    }

    /** 1.16's {@code IPackFinder.loadPacks}: the built-in client packs (the pack constructor of the old shape is not needed any more). */
    @Override
    public void loadPacks(java.util.function.Consumer<net.minecraft.server.packs.repository.Pack> consumer,
            org.kylepitcock.legacyconnector.v1_19_2.migrate.PackConstructor1192 constructor) {
        loadPacks(consumer);
    }

    /** 1.16's download headers (user, game version, pack format). */
    public static Map<String, String> getDownloadHeaders() {
        return org.kylepitcock.legacyconnector.v1_19_2.migrate.GuiGaps1192.getDownloadHeaders();
    }

    /** 1.16's server pack download: replaces the server pack with the one at {@code url} ({@code hash}: its SHA-1, may be empty). */
    public CompletableFuture<?> downloadAndSelectResourcePack(String url, String hash) {
        DownloadedPackSource packs = packs();
        if (packs == null || url == null) return CompletableFuture.completedFuture(null);
        UUID id = UUID.nameUUIDFromBytes(url.getBytes(StandardCharsets.UTF_8));
        try {
            packs.popAll();
            packs.pushPack(id, URI.create(url).toURL(), hash == null || hash.isEmpty() ? null : hash);
        } catch (MalformedURLException | IllegalArgumentException e) {
            return CompletableFuture.failedFuture(e);
        }
        return packs.waitForPackFeedback(id);
    }

    /** 1.16's {@code clearServerPack}: no server pack any more. */
    public void clearServerPack() {
        if (capture != null) return;   // the queue's own request is being downloaded: it replaces the old pack itself
        DownloadedPackSource packs = packs();
        if (packs != null) packs.popAll();
    }

    /** 1.16's {@code setServerPack}: {@code file} becomes the server pack (the source decoration is the queue's own since 1.20.3). */
    public CompletableFuture<Void> setServerPack(File file, PackSource source) {
        CompletableFuture<Path> c = capture;
        if (c != null) {
            if (file != null) c.complete(file.toPath());
            return CompletableFuture.completedFuture(null);
        }
        DownloadedPackSource packs = packs();
        if (packs == null || file == null) return CompletableFuture.completedFuture(null);
        UUID id = UUID.nameUUIDFromBytes(file.getAbsolutePath().getBytes(StandardCharsets.UTF_8));
        packs.popAll();
        packs.pushLocalPack(id, file.toPath());
        return packs.waitForPackFeedback(id);
    }

    /** Whether this finder's class downloads server packs itself (a mod's override of 1.16's download). */
    boolean ownDownload() {
        try {
            return getClass().getMethod("downloadAndSelectResourcePack", String.class, String.class).getDeclaringClass() != DownloadingPackFinder1165.class;
        } catch (NoSuchMethodException e) {
            return false;
        }
    }

    /** One server pack through this finder's own download: the file it selected, or null when it failed (1.16 handled one pack at a time). */
    synchronized Path downloadThroughOverride(String url, String hash, long timeoutSeconds) {
        CompletableFuture<Path> c = new CompletableFuture<>();
        capture = c;
        try {
            CompletableFuture<?> download = downloadAndSelectResourcePack(url, hash == null ? "" : hash);
            if (download != null) download.get(timeoutSeconds, java.util.concurrent.TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (Exception e) {
            // a failed download: no file, unless it selected one before failing
        } finally {
            capture = null;
        }
        return c.getNow(null);
    }

    private static DownloadedPackSource packs() {
        Minecraft mc = Minecraft.getInstance();
        return mc != null ? mc.getDownloadedPackSource() : null;
    }
}
