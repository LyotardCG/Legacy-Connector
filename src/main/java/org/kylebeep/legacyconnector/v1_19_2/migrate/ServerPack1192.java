package org.kylebeep.legacyconnector.v1_19_2.migrate;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.ClientPackSource;
import net.minecraft.client.resources.server.PackReloadConfig;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;

/** Up to 1.19.2 {@code ClientPackSource.setServerPack} took the server's (or the world's) resource pack into use; 1.21.1's {@code DownloadedPackSource} does.
 * The game has checked the pack's metadata and made the {@code Pack} by then: hooks at those calls of the old method, or at its log line, have no place. A pack
 * the hooks refuse is not used; the reload runs all the same, and what the server is told stays the game's (the answered future is not asked). */
public final class ServerPack1192 {
    private ServerPack1192() {}

    public interface Host {
        CompletableFuture<Void> setServerPack(File file, PackSource source);
    }

    private static Pack pack, offered;
    private static boolean taken;
    private static CompletableFuture<Void> reload;

    /** The old field {@code serverPack}: the pack being taken into use. */
    public static Pack serverPack(ClientPackSource source) {
        return pack;
    }

    /** The put-back's body runs: the pack is taken, and the field holds it before the reload is asked for. */
    public static void take() {
        pack = offered;
        taken = true;
    }

    /** The place of the old {@code Minecraft.delayTextureReload()} in the put-back: the game starts its one reload itself right after. */
    public static CompletableFuture<Void> reload(Minecraft minecraft) {
        if (reload == null) reload = new CompletableFuture<>();
        return reload;
    }

    /** The game's reload has ended, well or not. */
    public static void reloaded() {
        CompletableFuture<Void> done = reload;
        reload = null;
        if (done != null) done.complete(null);
    }

    /** Runs the put-back for every pack about to be used (in the order the game lists them); answers those it took. */
    public static List<Pack> use(Minecraft minecraft, List<PackReloadConfig.IdAndPath> paths, List<Pack> packs, PackSource source) {
        return use((Host) ProbeClientGaps1192.clientPackSource(minecraft), paths, packs, source);
    }

    static List<Pack> use(Host host, List<PackReloadConfig.IdAndPath> paths, List<Pack> packs, PackSource source) {
        List<Pack> used = new ArrayList<>();
        pack = null;
        for (int i = 0; i < packs.size(); i++) {
            offered = packs.get(i);
            taken = false;
            // loadRequestedPacks walks the paths backwards
            File file = paths.size() == packs.size() ? paths.get(paths.size() - 1 - i).path().toFile() : null;
            host.setServerPack(file, source);
            if (taken) used.add(packs.get(i));
        }
        offered = null;
        return used;
    }
}
