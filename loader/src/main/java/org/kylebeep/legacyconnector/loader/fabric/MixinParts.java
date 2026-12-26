package org.kylebeep.legacyconnector.loader.fabric;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;

/**
 * What a failed start needs to know of a translated jar and all that is nested in it: the mod ids and the mixins.
 *
 * @param ids    of the mods in it, its own first
 * @param mixins its mixin classes
 */
record MixinParts(List<String> ids, List<Mixin> mixins) {
    /** @param text the class file as text, for the names it uses */
    record Mixin(String name, List<String> targets, String text) {}

    private static final String MIXIN = "Lorg/spongepowered/asm/mixin/Mixin;";

    /** The first mixin of the class that has {@code member} in it (null: any), or null. */
    String mixinOf(String target, String member) {
        for (Mixin m : mixins) if (m.targets.contains(target) && (member == null || m.text.contains(member))) return m.name;
        return null;
    }

    /** A jar that cannot be read has none. */
    static MixinParts read(Path jar) {
        MixinParts out = new MixinParts(new ArrayList<>(), new ArrayList<>());
        try {
            out.add(FabricTranslator.read(Files.readAllBytes(jar)), 0);
        } catch (IOException | RuntimeException e) {
            // blames nobody then
        }
        return out;
    }

    private void add(Map<String, byte[]> files, int depth) throws IOException {
        byte[] about = files.get(FabricMetadata.FILE);
        FabricMetadata meta = about == null ? null : FabricMetadata.parse(about);
        if (meta != null) ids.add(meta.id());
        for (var e : files.entrySet()) {
            if (e.getKey().endsWith(".jar")) {
                if (depth < 3) add(FabricTranslator.read(e.getValue()), depth + 1);
                continue;
            }
            if (!e.getKey().endsWith(".class")) continue;
            String text = new String(e.getValue(), StandardCharsets.ISO_8859_1);
            if (!text.contains(MIXIN)) continue;
            ClassNode node = new ClassNode();
            new ClassReader(e.getValue()).accept(node, ClassReader.SKIP_CODE | ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
            List<String> targets = new ArrayList<>();
            for (List<AnnotationNode> as : java.util.Arrays.asList(node.visibleAnnotations, node.invisibleAnnotations)) {
                if (as != null) for (AnnotationNode a : as) if (a.desc.equals(MIXIN) && a.values != null) {
                    for (Object v : a.values) if (v instanceof List<?> l) for (Object o : l) {
                        if (o instanceof Type t) targets.add(t.getInternalName());
                        else if (o instanceof String s) targets.add(s.replace('.', '/'));
                    }
                }
            }
            if (!targets.isEmpty()) mixins.add(new Mixin(node.name, targets, text));
        }
    }
}
