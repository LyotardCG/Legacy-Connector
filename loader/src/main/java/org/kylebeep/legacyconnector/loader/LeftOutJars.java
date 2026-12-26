package org.kylebeep.legacyconnector.loader;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Enumeration;
import java.util.jar.JarFile;
import java.util.jar.Manifest;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/** Why an archive of the mods folders that is no legacy mod is not loaded, in plain words: no file is passed over without a line in the log. */
final class LeftOutJars {
    private LeftOutJars() {}

    /**
     * The reason, or null when the archive is not left out: the game loads it from {@code mods/} itself, or it is Legacy Connector.
     * {@code versionFolder}: it lies in {@code mods/<version>/}, which the game does not read.
     */
    static String reason(Path archive, boolean versionFolder) throws IOException {
        try (ZipFile zip = new ZipFile(archive.toFile())) {
            if (zip.getEntry("org/kylebeep/legacyconnector/loader/LegacyModLocator.class") != null) return versionFolder ? "a copy of Legacy Connector; it belongs in mods/ itself" : null;
            boolean neoForge = zip.getEntry("META-INF/neoforge.mods.toml") != null;
            if (neoForge) {
                String file = archive.getFileName() + ": ";
                for (String pinned : LegacyJarInspector.pinnedNativeNotes()) if (pinned.startsWith(file)) return pinned.substring(file.length());
                if (!versionFolder) return null; // most jars of a pack: nothing more is read
            }
            if (LegacyJarInspector.legacyPlatformJar(zip)) return "a Forge or FML distribution, not a mod; Legacy Connector stands in for it";
            if (neoForge || LegacyJarInspector.neoForgeSpiServices(zip) || modType(zip)) {
                return versionFolder ? "a NeoForge mod or library, which the game loads from mods/ itself only; move it there" : null;
            }
            if (zip.getEntry("META-INF/mods.toml") != null) {
                String text = text(zip, "META-INF/mods.toml");
                String mc = LegacyJarInspector.dependencyRange(text, "minecraft"), forge = LegacyJarInspector.dependencyRange(text, "forge");
                return "a Forge mod for " + (mc != null ? "Minecraft " + mc : forge != null ? "Forge " + forge : "an unnamed Minecraft version") + ", which is no version Legacy Connector hosts";
            }
            if (zip.getEntry("fabric.mod.json") != null || zip.getEntry("quilt.mod.json") != null) return "a Fabric or Quilt mod, not a Forge mod" + (versionFolder ? "" : " (a loader for those may still take it)" + org.kylebeep.legacyconnector.loader.fabric.FabricLane.hint(archive));
            for (Enumeration<? extends ZipEntry> en = zip.entries(); en.hasMoreElements(); ) {
                if (en.nextElement().getName().endsWith(".class")) return "it has code, but nothing in it is a Forge or ModLoader mod Legacy Connector recognises";
            }
            return "it has no code and no mod metadata, so it is not a mod";
        }
    }

    /** A library or game library the game loads by its manifest alone. */
    private static boolean modType(ZipFile zip) {
        ZipEntry manifest = zip.getEntry(JarFile.MANIFEST_NAME);
        if (manifest == null) return false;
        try (InputStream in = zip.getInputStream(manifest)) {
            return new Manifest(in).getMainAttributes().getValue("FMLModType") != null;
        } catch (IOException e) {
            return false; // a malformed manifest does not make the archive unreadable
        }
    }

    private static String text(ZipFile zip, String entry) throws IOException {
        try (InputStream in = zip.getInputStream(zip.getEntry(entry))) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
