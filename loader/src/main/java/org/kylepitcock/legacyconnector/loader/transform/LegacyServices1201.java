package org.kylepitcock.legacyconnector.loader.transform;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.jar.Manifest;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * A ModLauncher transformation service jar without mod metadata (Forge 1.17 to 1.20.1): Forge loaded such a jar from {@code mods/} into its service
 * layer and ran the service before the game started (a settings mod's companion that restores a pack's default options and keybinds on the first
 * start). NeoForge 1.21.1 runs no service from the mods folder, and a mod that needs the jar's classes failed with ClassNotFoundException. The layer
 * hosts the jar as a 1.20.1 game library (its classes reach the mods that use them, as through Forge's service layer) and the runtime runs each
 * listed service's {@code onLoad} and {@code initialize} before the game reads its options ({@code LegacyServices1201} in the runtime). Transformers a
 * service returns are not applied (reported).
 */
public final class LegacyServices1201 {
    private LegacyServices1201() {}

    /** The service file of a ModLauncher transformation service. */
    public static final String SERVICE_FILE = "META-INF/services/cpw.mods.modlauncher.api.ITransformationService";

    /**
     * The transformation service classes of a jar with no mod metadata of any loader and no {@code FMLModType}; empty for any other jar (a mod, a
     * library that names its own type, a plain jar without the service file).
     */
    public static List<String> services(ZipFile zip) throws IOException {
        ZipEntry file = zip.getEntry(SERVICE_FILE);
        if (file == null) return List.of();
        for (String meta : new String[] {"META-INF/mods.toml", "META-INF/neoforge.mods.toml", "fabric.mod.json", "quilt.mod.json", "mcmod.info"}) {
            if (zip.getEntry(meta) != null) return List.of();
        }
        ZipEntry mf = zip.getEntry("META-INF/MANIFEST.MF");
        if (mf != null) {
            try (InputStream in = zip.getInputStream(mf)) {
                if (new Manifest(in).getMainAttributes().getValue("FMLModType") != null) return List.of();
            }
        }
        List<String> out = new ArrayList<>();
        String text;
        try (InputStream in = zip.getInputStream(file)) {
            text = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
        for (String line : text.split("\\R")) {
            String t = line.strip();
            int hash = t.indexOf('#');
            if (hash >= 0) t = t.substring(0, hash).strip();
            if (!t.isEmpty() && zip.getEntry(t.replace('.', '/') + ".class") != null) out.add(t);
        }
        return out;
    }
}
