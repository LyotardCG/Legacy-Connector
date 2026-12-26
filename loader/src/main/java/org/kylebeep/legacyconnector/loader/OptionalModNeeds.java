package org.kylebeep.legacyconnector.loader;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Enumeration;
import java.util.EnumSet;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.Opcodes;

/**
 * Finds the features of a legacy jar that only work with an optional modern mod installed, so the player can be told at startup.
 * Reads the jar's own bytecode: no mod declares any of this.
 */
public final class OptionalModNeeds {
    public enum Need {
        /** Has items worn in Baubles slots, which are Curios slots on 1.21.1. */
        CURIOS("Curios is not installed, so wearable items (rings, amulets, belts) from these mods cannot be equipped: {0}. "
                + "Install Curios API to enable them.");

        private final String message;

        Need(String message) {
            this.message = message;
        }

        /** The startup warning; {0} is the list of affected mods. */
        public String message() {
            return message;
        }
    }

    private OptionalModNeeds() {}

    /** The needs of {@code jar} among {@code wanted}; empty when it cannot be read. */
    public static Set<Need> scan(Path jar, Set<Need> wanted) {
        Set<Need> found = EnumSet.noneOf(Need.class);
        if (wanted.isEmpty()) return found;
        try (ZipFile zip = new ZipFile(jar.toFile())) {
            Enumeration<? extends ZipEntry> entries = zip.entries();
            while (entries.hasMoreElements() && !found.containsAll(wanted)) {
                ZipEntry entry = entries.nextElement();
                // the Baubles API itself, which many mods carry a copy of, is not a use of it
                if (!entry.getName().endsWith(".class") || entry.getName().startsWith("baubles/")) continue;
                byte[] bytes;
                try (InputStream in = zip.getInputStream(entry)) {
                    bytes = in.readAllBytes();
                }
                scanClass(bytes, wanted, found);
            }
        } catch (IOException | RuntimeException ignored) {
            // unreadable jar or class: no warning; translation reports real problems
        }
        return found;
    }

    static void scanClass(byte[] bytes, Set<Need> wanted, Set<Need> found) {
        String raw = new String(bytes, StandardCharsets.ISO_8859_1);
        if (!wanted.contains(Need.CURIOS) || found.contains(Need.CURIOS) || !raw.contains("baubles/api/")) return;
        new ClassReader(bytes).accept(new ClassVisitor(Opcodes.ASM9) {
            @Override
            public void visit(int version, int access, String name, String signature, String superName, String[] interfaces) {
                if (interfaces == null) return;
                for (String i : interfaces) {
                    // IBauble and Baubles Expanded's IBaubleExpanded
                    if (i.startsWith("baubles/api/") && i.substring(i.lastIndexOf('/') + 1).startsWith("IBauble")) found.add(Need.CURIOS);
                }
            }
        }, ClassReader.SKIP_CODE | ClassReader.SKIP_DEBUG);
    }
}
