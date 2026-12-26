package org.kylebeep.legacyconnector.loader.fabric.compat;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;

/**
 * Plugins that a library's Fabric build finds by an entry point of {@code fabric.mod.json} and its NeoForge build only by an annotation on the class. Without
 * the annotation the plugin is never started, and a mod that counts on it fails later (a map its {@code initialize} fills stays null).
 */
public final class FabricPluginMarks {
    /** The entry point's name, the annotation of the library's NeoForge build. */
    private static final Map<String, String> MARKS = Map.of("voicechat", "Lde/maxhenkel/voicechat/api/ForgeVoicechatPlugin;");

    private FabricPluginMarks() {}

    /** Marks the plugin classes the mod's metadata names; returns how many. */
    public static int apply(JsonObject meta, Map<String, byte[]> classes) {
        if (meta == null || !meta.has("entrypoints") || !meta.get("entrypoints").isJsonObject()) return 0;
        int marked = 0;
        for (var mark : MARKS.entrySet()) {
            JsonElement list = meta.getAsJsonObject("entrypoints").get(mark.getKey());
            if (list == null || !list.isJsonArray()) continue;
            for (JsonElement e : list.getAsJsonArray()) {
                if (e.isJsonObject()) e = e.getAsJsonObject().get("value");
                if (e == null || !e.isJsonPrimitive()) continue;
                String entry = e.getAsString().replace('.', '/') + ".class";
                byte[] data = classes.get(entry);
                if (data == null) continue;
                byte[] now = mark(data, mark.getValue());
                if (now == data) continue;
                classes.put(entry, now);
                marked++;
            }
        }
        return marked;
    }

    private static byte[] mark(byte[] data, String annotation) {
        ClassNode node = new ClassNode();
        new ClassReader(data).accept(node, 0);
        List<AnnotationNode> all = node.visibleAnnotations == null ? new ArrayList<>() : node.visibleAnnotations;
        if (all.stream().anyMatch(a -> a.desc.equals(annotation))) return data;
        all.add(new AnnotationNode(annotation));
        node.visibleAnnotations = all;
        ClassWriter w = new ClassWriter(0);
        node.accept(w);
        return w.toByteArray();
    }
}
