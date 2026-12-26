package org.kylebeep.legacyconnector.core;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.world.level.storage.DimensionDataStorage;

/**
 * File names of legacy saved data ({@code WorldSavedData}, 1.7.10 and 1.12.2). Mods find their data by listing the world's data
 * folder (Mystcraft lists {@code agedata_<id>.dat} at server start to register its ages), so the file keeps the mod's own name,
 * {@code data/<name>.dat} as before 1.12. Names the modern game keeps for its own data and names with characters a file cannot
 * hold keep the {@code legacy_} prefix. Earlier builds prefixed every file; those are renamed once per data folder.
 */
public final class SavedDataFiles {
    private static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger("LegacyConnector/SavedData");
    private static final Set<Path> MIGRATED = ConcurrentHashMap.newKeySet();

    private SavedDataFiles() {}

    /** The name (without {@code .dat}) the modern storage uses for the legacy saved data {@code name}. */
    public static String file(String name) {
        String clean = name.replaceAll("[^a-zA-Z0-9_.-]", "_");
        return reserved(clean) || !clean.equals(name) || sharedWithModernMod(clean) ? "legacy_" + clean : clean;
    }

    private static final java.util.Map<String, Boolean> MODERN_PREFIX = new ConcurrentHashMap<>();

    /**
     * A legacy mod and a modern mod of the same name loaded together (TerraFirmaCraft 1.12.2 next to TerraFirmaCraft 4.x) both keep a
     * {@code tfc_calendar} saved data: the modern storage returns whichever object was cached first and the other mod's cast fails. Data
     * named after the id of a modern (non-legacy) mod keeps the {@code legacy_} prefix.
     */
    static boolean sharedWithModernMod(String clean) {
        int end = 0;
        while (end < clean.length() && clean.charAt(end) != '_' && clean.charAt(end) != '.' && clean.charAt(end) != '-') end++;
        if (end < 2) return false;
        String token = clean.substring(0, end);
        Boolean known = MODERN_PREFIX.get(token);
        if (known != null) return known;
        if (net.minecraftforge.fml.ModList.get() == null) return false;
        boolean shared = LegacyMods.sharedWithModernMod(token);
        MODERN_PREFIX.put(token, shared);
        return shared;
    }

    static boolean reserved(String name) {
        return name.isEmpty() || name.startsWith("legacy_") || name.equals("idcounts") || name.equals("scoreboard") || name.equals("chunks")
                || name.startsWith("raids") || name.equals("random_sequences") || name.startsWith("command_storage_") || name.matches("map_-?\\d+")
                || name.startsWith("minecraft") || name.startsWith("neoforge");
    }

    /** The folder a storage keeps its files in, or null. */
    static Path folder(DimensionDataStorage storage) throws IllegalAccessException {
        for (var f : DimensionDataStorage.class.getDeclaredFields()) {
            if (java.lang.reflect.Modifier.isStatic(f.getModifiers())) continue;
            Path folder = null;
            if (f.getType() == java.io.File.class) {
                f.setAccessible(true);
                folder = ((java.io.File) f.get(storage)).toPath();
            } else if (f.getType() == Path.class) {
                f.setAccessible(true);
                folder = (Path) f.get(storage);
            }
            if (folder != null) return folder;
        }
        return null;
    }

    /** Copies of one file: the first ones stay, the last is replaced. */
    static final int COPIES = 5;

    /**
     * Puts a copy of {@code <name>.dat} beside it ({@code <name>.dat.damaged-<n>}) before something else is written there: the game takes a file it cannot
     * read for a missing one. A file that fails at every start is copied once as long as it stays the same, and has {@link #COPIES} copies at most; the
     * oldest are kept, since the data was whole before the first failure. True when there is no such file or a copy of it exists; after false the file must
     * not be written.
     */
    public static boolean keepCopy(DimensionDataStorage storage, String name) {
        try {
            Path folder = folder(storage);
            Path file = folder == null ? null : folder.resolve(name + ".dat");
            if (file == null || !Files.exists(file)) return true;
            int n = 1;
            while (n <= COPIES && Files.exists(folder.resolve(name + ".dat.damaged-" + n))) {
                if (Files.mismatch(file, folder.resolve(name + ".dat.damaged-" + n)) == -1) return true;
                n++;
            }
            Path copy = folder.resolve(name + ".dat.damaged-" + Math.min(n, COPIES));
            Files.copy(file, copy, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            LOG.error("Saved data in {} could not be read. The old file is kept as {}", file, copy.getFileName());
            return true;
        } catch (Exception e) {
            LOG.error("Saved data {} could not be read and no copy of it could be made: it is left as it is, and nothing new is saved there", name, e);
            return false;
        }
    }

    /**
     * Forge 1.12.2 kept the capabilities of a dimension in {@code data/capabilities.dat} (MapStorage.saveData: compressed, the data under {@code data},
     * nothing else), the name 1.20.1's mods use here too. A file without the game's {@code DataVersion} is taken for Forge's and copied to {@code own}, once: before
     * anything is read there, and before 1.20.1's mods write over it.
     */
    public static void adoptForgeCapabilities(DimensionDataStorage storage, String own) {
        try {
            Path folder = folder(storage);
            if (folder == null) return;
            Path file = folder.resolve("capabilities.dat"), target = folder.resolve(own + ".dat");
            if (!Files.exists(file) || Files.exists(target)) return;
            var root = net.minecraft.nbt.NbtIo.readCompressed(file, net.minecraft.nbt.NbtAccounter.UNLIMITED);
            if (root.contains("DataVersion") || !root.contains("data", net.minecraft.nbt.Tag.TAG_COMPOUND)) return;
            Path part = folder.resolve(own + ".dat.part");
            Files.copy(file, part, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            Files.move(part, target, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            LOG.info("The world capabilities Forge 1.12.2 saved in {} are used", file);
        } catch (Exception e) {
            LOG.error("Could not look for the world capabilities of Forge 1.12.2", e);
        }
    }

    /**
     * Renames {@code legacy_<name>.dat} to {@code <name>.dat} in the data folder of {@code storage} (once per folder), for every
     * name {@link #file} would not prefix. When both exist the one saved last wins and the other is kept; a file that
     * cannot be renamed is skipped (logged once), and never fails the world load.
     */
    public static void migrate(DimensionDataStorage storage) {
        if (storage == null) return;
        try {
            Path folder = folder(storage);
            if (folder == null || !Files.isDirectory(folder) || !MIGRATED.add(folder.toAbsolutePath().normalize())) return;
            java.util.List<Path> candidates;
            try (var files = Files.list(folder)) {
                candidates = files.toList();
            }
            for (Path p : candidates) {
                String n = p.getFileName().toString();
                if (!n.startsWith("legacy_") || !n.endsWith(".dat")) continue;
                String name = n.substring("legacy_".length(), n.length() - 4);
                if (!file(name).equals(name)) continue; // would be prefixed anyway
                Path target = folder.resolve(name + ".dat");
                try {
                    if (Files.exists(target) && Files.getLastModifiedTime(p).compareTo(Files.getLastModifiedTime(target)) > 0) {
                        // an earlier build went on saving under the prefixed name: that file holds the later play
                        Files.move(target, folder.resolve(name + ".dat.old"), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                        Files.move(p, target);
                        LOG.info("Legacy saved data {} is newer than {}.dat and replaces it (kept as {}.dat.old)", n, name, name);
                    } else if (Files.exists(target)) {
                        LOG.warn("Both {} and {}.dat exist in {}; the newer name is used, the old file is left as it is", n, name, folder);
                    } else {
                        Files.move(p, target);
                        LOG.info("Renamed legacy saved data {} to {}.dat", n, name);
                    }
                } catch (Exception e) {
                    LOG.warn("Could not rename legacy saved data {} to {}.dat ({}); the mod will not find it", n, name, e.toString());
                }
            }
        } catch (Exception | LinkageError e) {
            LOG.warn("Could not look for legacy saved data files to rename ({})", e.toString());
        }
    }
}
