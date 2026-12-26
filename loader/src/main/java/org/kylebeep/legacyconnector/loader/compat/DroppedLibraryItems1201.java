package org.kylebeep.legacyconnector.loader.compat;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * Items the 1.20.1 build of a bridged library had and its 1.21.1 build no longer registers, which add-ons of the 1.20.1 build still hand out, craft with or
 * list. A translated jar that names one in its data or code gets the marker {@link #RESOURCE} (one id per line); the runtime registers the named items
 * ({@code v1_20_1.compat.ironsspells.DroppedItems1201}). The answer depends on the jar alone, so a server and its clients come to the same one.
 *
 * <p>To take it out: this class, its call in {@code Forge1201Transformer}, the runtime class and its call in {@code Forge1201Runtime}.
 */
public final class DroppedLibraryItems1201 {
    private DroppedLibraryItems1201() {}

    public static final String RESOURCE = "META-INF/legacyconnector/dropped-items.txt";

    private static final String MOD = "irons_spellbooks";
    private static final List<String> PATHS = List.of("arcane_salvage", "arcane_debris");
    private static final Pattern DATA_ID = Pattern.compile("(?<![a-z0-9_.:/-])" + MOD + ":(" + String.join("|", PATHS) + ")(?![a-z0-9_./-])");

    /** The marker, or null when the jar names none of the items. */
    public static byte[] scan(Iterable<ClassNode> nodes, Map<String, byte[]> resources) {
        TreeSet<String> ids = new TreeSet<>();
        for (var e : resources.entrySet()) {
            String name = e.getKey();
            if (!name.startsWith("data/") || !(name.endsWith(".json") || name.endsWith(".mcfunction"))) continue;
            Matcher m = DATA_ID.matcher(new String(e.getValue(), StandardCharsets.ISO_8859_1));
            while (m.find()) ids.add(MOD + ":" + m.group(1));
        }
        for (ClassNode c : nodes) scan(c, ids);
        return ids.isEmpty() ? null : (String.join("\n", ids) + "\n").getBytes(StandardCharsets.UTF_8);
    }

    /** An id in one text, or its path beside the mod's id in the same class ({@code new ResourceLocation("mod", "path")}). */
    private static void scan(ClassNode c, TreeSet<String> ids) {
        boolean mod = false;
        TreeSet<String> paths = new TreeSet<>();
        for (MethodNode m : c.methods) {
            if (m.instructions == null) continue;
            for (AbstractInsnNode in = m.instructions.getFirst(); in != null; in = in.getNext()) {
                if (!(in instanceof LdcInsnNode l) || !(l.cst instanceof String s)) continue;
                if (s.equals(MOD)) mod = true;
                else if (PATHS.contains(s)) paths.add(MOD + ":" + s);
                else if (s.startsWith(MOD + ":") && PATHS.contains(s.substring(MOD.length() + 1))) ids.add(s);
            }
        }
        if (mod) ids.addAll(paths);
    }
}
