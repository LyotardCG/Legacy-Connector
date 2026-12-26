package net.minecraftforge.fml.common.asm.transformers;

import java.io.IOException;
import java.util.jar.JarFile;

/** Applies the access transformer rules mods ship in their jars ({@code FMLAT} manifest entry); see {@link AccessTransformer}. */
public class ModAccessTransformer extends AccessTransformer {
    /** The manifest attribute that names a jar's rules files. */
    public static final java.util.jar.Attributes.Name FMLAT = new java.util.jar.Attributes.Name("FMLAT");
    private static final java.util.Map<String, String> embedded = new java.util.LinkedHashMap<>();

    public ModAccessTransformer() throws Exception {
        super(ModAccessTransformer.class.getName());
    }

    /** Registers the rules files named by a jar's {@code FMLAT} manifest attribute. */
    public static void addJar(JarFile jar) throws IOException {
        var manifest = jar.getManifest();
        String ats = manifest == null ? null : manifest.getMainAttributes().getValue("FMLAT");
        if (ats != null) addJar(jar, ats);
    }

    /** Forge 1.12.2's form: the caller read the manifest attribute. */
    public static void addJar(JarFile jar, String ats) throws IOException {
        for (String at : ats.split(" ")) {
            if (!at.isBlank()) embedded.put(jar.getName() + "!META-INF/" + at.trim(), at.trim());
        }
    }
}
