package org.kylepitcock.legacyconnector.loader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * A 1.12.2 mod whose mod id a native NeoForge 1.21.1 mod of the pack already holds (the same mod, ported) is not run: the native mod owns the
 * id, its content and its lifecycle. Its jar is moved into {@code mods/1.12.2/api/} and serves the 1.12.2 add-ons as the native mod's API
 * library ({@link LegacyApiLibraries1122}): they link against the original classes, and the runtime fills the library's object holders with
 * the native mod's blocks and items ({@code v1_12_2/bridge/ApiLibraryHolders1122}). Before, both copies claimed the one mod id.
 *
 * <p>Jars a library bridge replaces (JEI, Baubles, ...) are left to the bridge. {@code mods.nativeApi.exclude = id, id} in
 * {@code config/legacyconnector.properties} keeps a jar where it is.
 */
public final class NativeSuccessorApis1122 {
    private static final Logger LOG = LoggerFactory.getLogger("Legacy Connector");

    private NativeSuccessorApis1122() {}

    public static void apply(Path modsDir, List<LegacyJar> legacy, Set<String> modernIds, List<LibraryBridges.Bridge> bridges) {
        if (modernIds == null || modernIds.isEmpty()) return;
        Set<String> natives = new java.util.HashSet<>();
        for (String m : modernIds) natives.add(m.toLowerCase(Locale.ROOT));
        Set<String> exclude = new java.util.TreeSet<>();
        for (String v : LibraryBridges.readConfig(modsDir).getProperty("mods.nativeApi.exclude", "").split(",")) {
            if (!v.isBlank()) exclude.add(v.strip().toLowerCase(Locale.ROOT));
        }
        Path apiDir = modsDir.resolve("1.12.2").resolve("api");
        for (LegacyJar jar : List.copyOf(legacy)) {
            if (jar.version != LegacyVersion.V1_12_2 || !jar.hasMods() || jar.path == null) continue;
            if (jar.path.getParent() != null && jar.path.getParent().equals(apiDir)) continue;
            if (LibraryBridges.replacing(jar, bridges) != null) continue;
            String id = jar.mods.get(0).modernId().toLowerCase(Locale.ROOT);
            if (exclude.contains(id)) continue;
            // every mod of the jar is held natively: a jar that also holds a mod the pack has no native build of must still run
            if (!jar.mods.stream().allMatch(m -> natives.contains(LibraryBridges.alias(m.modernId()).toLowerCase(Locale.ROOT)))) continue;
            legacy.remove(jar);
            Path path = jar.path;
            Path target = apiDir.resolve(path.getFileName());
            try {
                Files.createDirectories(apiDir);
                if (Files.exists(target)) {
                    LOG.info("Legacy Connector: {} (1.12.2) is not loaded, the native mod '{}' replaces it; {} already holds its API copy", path.getFileName(), id, apiDir);
                } else {
                    Files.move(path, target);
                    jar.path = target;
                    LOG.info("Legacy Connector: {} (1.12.2) is not loaded because the native mod '{}' is installed; moved to {} as its API library for 1.12.2 add-ons",
                            path.getFileName(), id, apiDir);
                }
            } catch (IOException | RuntimeException e) {
                LOG.warn("Legacy Connector: {} (1.12.2) is not loaded because the native mod '{}' is installed, but it could not be moved to {}: {}",
                        path, id, apiDir, e.toString());
            }
        }
    }
}
