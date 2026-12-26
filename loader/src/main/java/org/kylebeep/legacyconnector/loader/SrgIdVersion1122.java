package org.kylebeep.legacyconnector.loader;

import com.google.gson.JsonObject;
import java.io.IOException;
import java.util.Enumeration;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import org.kylebeep.legacyconnector.loader.mapping.McpMappings;
import org.objectweb.asm.ClassReader;

/**
 * Tells a 1.9.4 or 1.10.2 jar that declares no Minecraft version from the later versions hosted as 1.12.2, by the SRG ids ({@code func_70005_c_}) of the game
 * members it uses. An id is never given to another member, so one that a version's name table has and no later version's table has was compiled against
 * that version or an older one.
 *
 * <ul>
 *   <li>A declaration always wins: nothing is read when the jar's accepted versions or its {@code mcversion} name a version, or lies in a version
 *       folder.</li>
 *   <li>Only calls of and accesses to members of game classes count; an id in a string (reflection for several versions) or the shape of a class does not.</li>
 *   <li>One used id that only later tables have leaves the jar to the later version.</li>
 *   <li>A jar with 1.8's class names ({@link Mc189Jars}), or one that uses only ids 1.8.9 has too, is not claimed.</li>
 * </ul>
 *
 * The tables name most members, not all: a member that got its name later looks like a later id, which leaves a jar where it was.
 */
final class SrgIdVersion1122 {
    private SrgIdVersion1122() {}

    /** Oldest first. */
    private static final LegacyVersion[] VERSIONS = {LegacyVersion.V1_9_4, LegacyVersion.V1_10_2, LegacyVersion.V1_11_2, LegacyVersion.V1_12_2};
    private static final Pattern NAMES_A_VERSION = Pattern.compile("(?<![\\d.])1\\.\\d");
    private static final Pattern VERSION_FOLDER = Pattern.compile("b?1\\.\\d+(\\.\\d+)?");

    record Found(LegacyVersion version, String evidence) {}

    /** 1.9.4 or 1.10.2 with the reason, or null: the jar says something itself, or its ids do not tell. */
    static Found find(ZipFile zip, LegacyJar jar, Map<String, JsonObject> infos) {
        if (!Mc194Jars.enabled() && !Mc1102Jars.enabled() || declares(jar, infos)) return null;
        try {
            Found found = decide(usedIds(zip));
            return found == null || Mc189Jars.evidence(zip, jar, infos) != null ? null : found;
        } catch (IOException | RuntimeException e) {
            return null; // an unreadable class: the other recognisers decide
        }
    }

    static boolean declares(LegacyJar jar, Map<String, JsonObject> infos) {
        for (LegacyModDecl decl : jar.mods) {
            // the inspector copies mcmod.info's mcversion here, an unfilled "${mcversion}" too: only a text that names a version declares one
            if (decl.acceptedMinecraftVersions != null && NAMES_A_VERSION.matcher(decl.acceptedMinecraftVersions).find()) return true;
        }
        for (JsonObject info : infos.values()) {
            if (info.has("mcversion") && info.get("mcversion").isJsonPrimitive() && NAMES_A_VERSION.matcher(info.get("mcversion").getAsString()).find()) return true;
        }
        var folder = jar.path == null ? null : jar.path.toAbsolutePath().getParent();
        return folder != null && folder.getFileName() != null && VERSION_FOLDER.matcher(folder.getFileName().toString()).matches();
    }

    static Found decide(Set<String> used) {
        if (used.isEmpty()) return null;
        Set<String> older = McpMappings.ids(LegacyVersion.V1_8_9);
        if (older.isEmpty()) return null;
        for (int i = 0; i < 2; i++) {
            LegacyVersion version = VERSIONS[i];
            if (!(version == LegacyVersion.V1_9_4 ? Mc194Jars.enabled() : Mc1102Jars.enabled())) continue;
            Set<String> own = McpMappings.ids(version);
            Set<String> later = new HashSet<>();
            for (int j = i + 1; j < VERSIONS.length; j++) {
                Set<String> table = McpMappings.ids(VERSIONS[j]);
                if (table.isEmpty()) return null; // a build without the names: nothing can be said
                later.addAll(table);
            }
            Set<String> gone = new TreeSet<>();
            boolean newer = false, newerThan189 = false;
            for (String id : used) {
                boolean has = own.contains(id);
                if (has && !later.contains(id)) gone.add(id);
                if (has && !older.contains(id)) newerThan189 = true;
                if (!has && !older.contains(id) && later.contains(id)) newer = true;
            }
            if (!gone.isEmpty() && !newer && newerThan189) {
                return new Found(version, "declares no version and uses " + gone.iterator().next() + (gone.size() > 1 ? " and " + (gone.size() - 1) + " more" : "")
                        + ", which no later version has");
            }
        }
        return null;
    }

    /** The SRG ids of the calls and field accesses on game classes. */
    static Set<String> usedIds(ZipFile zip) throws IOException {
        Set<String> ids = new HashSet<>();
        Enumeration<? extends ZipEntry> entries = zip.entries();
        while (entries.hasMoreElements()) {
            ZipEntry e = entries.nextElement();
            if (e.isDirectory() || !e.getName().endsWith(".class") || e.getName().startsWith("META-INF/")) continue;
            byte[] bytes;
            try (var in = zip.getInputStream(e)) {
                bytes = in.readAllBytes();
            }
            try {
                usedIds(new ClassReader(bytes), ids);
            } catch (IllegalArgumentException | IndexOutOfBoundsException broken) {
                // not a class file: nothing in it is called
            }
        }
        return ids;
    }

    private static void usedIds(ClassReader reader, Set<String> ids) {
        char[] buffer = new char[reader.getMaxStringLength()];
        for (int i = 1; i < reader.getItemCount(); i++) {
            int item = reader.getItem(i);
            if (item == 0) continue; // the second half of a long or double
            int tag = reader.readByte(item - 1);
            if (tag < 9 || tag > 11) continue; // Fieldref, Methodref, InterfaceMethodref
            String owner = reader.readClass(item, buffer);
            if (owner == null || !owner.startsWith("net/minecraft/")) continue;
            String name = reader.readUTF8(reader.getItem(reader.readUnsignedShort(item + 2)), buffer);
            if (name != null && (name.startsWith("func_") || name.startsWith("field_"))) ids.add(name);
        }
    }
}
