package org.kylebeep.legacyconnector.loader;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.List;
import java.util.Set;
import java.util.jar.JarEntry;
import java.util.jar.JarOutputStream;
import java.util.stream.Stream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Legacy mods distributed as a folder (MCHeli: {@code mods/mcheli/} holding {@code mcmod.info}, the class packages and {@code assets/}, with the
 * user's content packs added next to them). A folder in mods/ is ignored by FML's own locator; here it is packed into a jar under
 * {@code .legacyconnector/dirmods/} (rebuilt only when a file's name, size or time changed) which is then inspected and translated like any other
 * legacy jar. The legacy mod's {@code ModContainer.getSource()} stays the real folder ({@link LegacyJar#sourceDir}), so mods that list their own
 * content with {@code java.io.File} find it, and the zips/jars placed in the folder (content packs) are left out of the packed jar.
 *
 * <p>The other shape is a mod unpacked straight into mods/: its package folders, {@code textures/} and {@code mcmod.info} lie there side by side.
 * The classes tell it (their names begin with the folder's own name). Those folders are packed together into one jar with mods/ as its root; the
 * user's files stay where they are, and the log and the report name them ({@link #unpackedText}).
 */
final class DirectoryMods {
    private static final Logger LOG = LoggerFactory.getLogger("Legacy Connector");
    private static final Set<String> VERSION_FOLDERS = Set.of("1.4.7", "1.5.2", "1.6.4", "1.7.10", "1.12.2", "1.11.2", "1.10.2", "1.9.4", "1.8.9", "1.13.2", "1.14.4", "1.15.2", "1.16.5", "1.17.1", "1.18.2", "1.19.2", "1.20.1", "1.2.5", "1.3.2", "1.1", "1.0", BetaJars.FOLDER,
            org.kylebeep.legacyconnector.loader.fabric.FabricSource.MC_1_20_1.folder, org.kylebeep.legacyconnector.loader.fabric.FabricSource.MC_1_19_2.folder,
            org.kylebeep.legacyconnector.loader.fabric.FabricSource.MC_1_18_2.folder, org.kylebeep.legacyconnector.loader.fabric.FabricSource.MC_1_16_5.folder);

    private DirectoryMods() {}

    /** A packed jar: of one mod folder, or ({@code folder} null) of the folders of mods that were unpacked into {@code dir} itself. */
    record Packed(Path jar, Path folder, List<String> unpacked) {}

    /** Folders beside the packages of an unpacked mod that are part of it. */
    private static final Set<String> RESOURCE_FOLDERS = Set.of("assets", "textures", "mods", "gui", "lang", "sound", "sounds", "resources", "models", "META-INF");

    /** What the player reads about a mod that was unpacked into the mods folder. */
    static String unpackedText(Packed packed) {
        return "a mod was unpacked into the mods folder (" + String.join(", ", packed.unpacked()) + "): these files were read as one mod. "
                + "Remove them and put the mod's own .zip or .jar file there instead";
    }

    /** Packs every mod-like subfolder of {@code dir} (not the version folders) and returns the packed jars with their folders. */
    static List<Packed> pack(Path dir, Path outDir) {
        List<Packed> out = new ArrayList<>();
        List<Path> packages = new ArrayList<>();
        List<Path> folders;
        try (Stream<Path> files = Files.list(dir)) {
            folders = files.filter(Files::isDirectory).filter(f -> !VERSION_FOLDERS.contains(f.getFileName().toString()))
                    .sorted(Comparator.comparing(f -> f.getFileName().toString().toLowerCase())).toList();
        } catch (IOException e) {
            return out;
        }
        for (Path folder : folders) {
            try {
                if (!Files.exists(folder.resolve("mcmod.info")) && !hasClasses(folder)) continue;
                if (isPackage(folder)) packages.add(folder);
                else out.add(new Packed(packFolder(folder, outDir), folder, List.of()));
            } catch (IOException | RuntimeException e) {
                LOG.debug("Legacy Connector: could not pack the mod folder {}", folder, e);
            }
        }
        if (!packages.isEmpty()) {
            try {
                out.add(packUnpacked(dir, packages, folders, outDir));
            } catch (IOException | RuntimeException e) {
                LOG.debug("Legacy Connector: could not pack the unpacked mod in {}", dir, e);
            }
        }
        return out;
    }

    /** Whether the folder is a package and not the root of one: its first readable class ({@code resin/Main}) is named from the folder's parent on. */
    private static boolean isPackage(Path folder) throws IOException {
        List<Path> classes;
        try (Stream<Path> walk = Files.walk(folder, 8)) {
            classes = walk.filter(p -> p.getFileName().toString().endsWith(".class") && Files.isRegularFile(p)).sorted().limit(5).toList();
        }
        for (Path c : classes) {
            String name;
            try {
                name = new org.objectweb.asm.ClassReader(Files.readAllBytes(c)).getClassName() + ".class";
            } catch (RuntimeException unreadable) {
                continue;
            }
            return name.equals(entryName(folder.getParent(), c));
        }
        return false;
    }

    private static Packed packUnpacked(Path dir, List<Path> packages, List<Path> folders, Path outDir) throws IOException {
        List<Path> roots = new ArrayList<>(packages);
        for (Path f : folders) if (RESOURCE_FOLDERS.contains(f.getFileName().toString()) && !packages.contains(f)) roots.add(f);
        List<Path> files = new ArrayList<>();
        for (Path root : roots) {
            try (Stream<Path> walk = Files.walk(root)) {
                walk.filter(Files::isRegularFile).forEach(files::add);
            }
        }
        List<String> names = new ArrayList<>(roots.stream().map(r -> r.getFileName() + "/").toList());
        try (Stream<Path> loose = Files.list(dir)) {
            for (Path f : loose.filter(Files::isRegularFile).sorted().toList()) {
                String name = f.getFileName().toString();
                if (!name.equals("mcmod.info") && !name.endsWith(".class")) continue;
                files.add(f);
                names.add(name);
            }
        }
        files.sort(Comparator.comparing(f -> entryName(dir, f)));
        return new Packed(packFiles(dir, files, "unpacked-" + safeName(dir), outDir), null, names);
    }

    private static String entryName(Path root, Path file) {
        return root.relativize(file).toString().replace('\\', '/');
    }

    private static String safeName(Path folder) {
        return folder.getFileName().toString().replaceAll("[^A-Za-z0-9._-]", "_");
    }

    private static boolean hasClasses(Path folder) throws IOException {
        try (Stream<Path> walk = Files.walk(folder, 8)) {
            return walk.anyMatch(p -> p.getFileName().toString().endsWith(".class"));
        }
    }

    private static boolean included(Path root, Path file) {
        // content packs and libraries put next to the mod are read by the mod itself from the folder
        return !(root.relativize(file).getNameCount() == 1 && isArchive(file.getFileName().toString().toLowerCase()));
    }

    private static boolean isArchive(String name) {
        return name.endsWith(".zip") || name.endsWith(".jar");
    }

    private static Path packFolder(Path folder, Path outDir) throws IOException {
        List<Path> files;
        try (Stream<Path> walk = Files.walk(folder)) {
            files = walk.filter(Files::isRegularFile).filter(f -> included(folder, f))
                    .sorted(Comparator.comparing(f -> folder.relativize(f).toString().replace('\\', '/'))).toList();
        }
        return packFiles(folder, files, safeName(folder), outDir);
    }

    private static Path packFiles(Path folder, List<Path> files, String name, Path outDir) throws IOException {
        MessageDigest md = SplitPackageResolver.sha256();
        for (Path f : files) {
            md.update((entryName(folder, f) + '\0' + Files.size(f) + '\0'
                    + Files.getLastModifiedTime(f).toMillis() + '\n').getBytes(StandardCharsets.UTF_8));
        }
        String stamp = HexFormat.of().formatHex(md.digest());
        Path jar = outDir.resolve(name + ".jar");
        Path stampFile = outDir.resolve(name + ".jar.stamp");
        if (Files.exists(jar) && Files.exists(stampFile) && stamp.equals(Files.readString(stampFile).trim())) return jar;

        Files.createDirectories(outDir);
        Path tmp = Files.createTempFile(outDir, name, ".tmp");
        try (OutputStream os = Files.newOutputStream(tmp); JarOutputStream jos = new JarOutputStream(os)) {
            for (Path f : files) {
                JarEntry e = new JarEntry(entryName(folder, f));
                e.setTime(Files.getLastModifiedTime(f).toMillis());
                jos.putNextEntry(e);
                Files.copy(f, jos);
                jos.closeEntry();
            }
        }
        Files.move(tmp, jar, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        Files.writeString(stampFile, stamp);
        LOG.info("Legacy Connector: packed the mod folder {} ({} files) into {}", folder.getFileName(), files.size(), jar.getFileName());
        return jar;
    }
}
