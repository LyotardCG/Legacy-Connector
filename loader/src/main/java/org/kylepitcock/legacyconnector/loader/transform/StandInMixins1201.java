package org.kylepitcock.legacyconnector.loader.transform;

import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * A mixin into a 1.20.1 class whose 1.21.1 counterpart is one of the layer's stand-ins (mc-classes.tsv): the mixin reaches into private fields of the old
 * class that the stand-in does not have, so it cannot apply as written and was dropped with its target. When the table
 * {@code legacyconnector/compat/stand-in-mixins.tsv} names the stand-in's equivalent of every method the mixin declares, the mixin is kept: its
 * {@code @Shadow} members are removed and each method forwards to the stand-in's own method. The interfaces the mixin adds stay, so the library's casts
 * and calls hold. An accessor interface's {@code @Accessor}/{@code @Invoker} methods become {@code @Invoker}s of the stand-in's method when the descriptors
 * match: Mixin takes an interface mixin into a class only when every method is an accessor or invoker (with default methods it refuses the whole mixin,
 * "is not an interface", and a library's cast to the interface fails). Otherwise they become default methods that forward the same way.
 */
final class StandInMixins1201 {
    private StandInMixins1201() {}

    static final String RESOURCE = "/legacyconnector/compat/stand-in-mixins.tsv";
    private static final String SHADOW = "Lorg/spongepowered/asm/mixin/Shadow;";
    private static volatile Map<String, Map<String, String[]>> rows;

    static Map<String, Map<String, String[]>> rows() {
        Map<String, Map<String, String[]>> r = rows;
        if (r != null) return r;
        r = new HashMap<>();
        try (InputStream in = StandInMixins1201.class.getResourceAsStream(RESOURCE)) {
            if (in != null) {
                BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
                for (String line; (line = reader.readLine()) != null; ) {
                    if (line.isBlank() || line.startsWith("#")) continue;
                    String[] c = line.split("\t");
                    if (c.length < 5) continue;
                    r.computeIfAbsent(c[0], k -> new HashMap<>()).put(c[1] + c[2], new String[]{c[3], c[4]});
                }
            }
        } catch (java.io.IOException e) {
            // no rows
        }
        return rows = r;
    }

    /** Adapts the mixin when its only target is a stand-in with rows for all its methods; true when adapted. */
    static boolean adapt(ClassNode node, List<String> targets) {
        if (targets.size() != 1) return false;
        String standIn = targets.get(0);
        Map<String, String[]> table = rows().get(standIn);
        if (table == null) return false;
        for (MethodNode m : node.methods) {
            if (m.name.equals("<init>") || m.name.equals("<clinit>") || shadow(m.visibleAnnotations, m.invisibleAnnotations)) continue;
            if (!table.containsKey(m.name + m.desc)) return false;
        }
        node.fields.removeIf(f -> shadow(f.visibleAnnotations, f.invisibleAnnotations));
        node.methods.removeIf(m -> shadow(m.visibleAnnotations, m.invisibleAnnotations));
        boolean accessorInterface = (node.access & Opcodes.ACC_INTERFACE) != 0;
        for (MethodNode m : node.methods) {
            String[] to = table.get(m.name + m.desc);
            if (to == null) continue;
            if (accessorInterface && (m.access & Opcodes.ACC_STATIC) == 0 && to[1].equals(m.desc)) {
                // stays an abstract accessor method: Mixin writes it on the stand-in as a call of the stand-in's own method
                m.access |= Opcodes.ACC_ABSTRACT;
                if (m.visibleAnnotations != null) m.visibleAnnotations.removeIf(a -> GENERATED.contains(a.desc));
                if (m.invisibleAnnotations != null) m.invisibleAnnotations.removeIf(a -> GENERATED.contains(a.desc));
                AnnotationNode invoker = new AnnotationNode(INVOKER);
                invoker.values = new java.util.ArrayList<>(List.of("value", to[0]));
                // runtime-visible, as javac writes Mixin's accessor annotations; Mixin looks for them there
                if (m.visibleAnnotations == null) m.visibleAnnotations = new java.util.ArrayList<>();
                m.visibleAnnotations.add(invoker);
                m.instructions.clear();
                if (m.tryCatchBlocks != null) m.tryCatchBlocks.clear();
                m.localVariables = null;
                m.maxStack = 0;
                m.maxLocals = 0;
                continue;
            }
            // an accessor or invoker of an interface mixin (abstract, generated by Mixin from the target's field) becomes a default method that asks the
            // stand-in: Mixin keeps the interface on the target, and the method no longer needs the field the stand-in lacks
            m.access &= ~Opcodes.ACC_ABSTRACT;
            if (m.visibleAnnotations != null) m.visibleAnnotations.removeIf(a -> GENERATED.contains(a.desc));
            if (m.invisibleAnnotations != null) m.invisibleAnnotations.removeIf(a -> GENERATED.contains(a.desc));
            m.instructions.clear();
            if (m.tryCatchBlocks != null) m.tryCatchBlocks.clear();
            m.localVariables = null;
            m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
            m.instructions.add(new TypeInsnNode(Opcodes.CHECKCAST, standIn));
            int slot = 1;
            for (Type a : Type.getArgumentTypes(m.desc)) {
                m.instructions.add(new VarInsnNode(a.getOpcode(Opcodes.ILOAD), slot));
                slot += a.getSize();
            }
            m.instructions.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, standIn, to[0], to[1], false));
            m.instructions.add(new InsnNode(Type.getReturnType(m.desc).getOpcode(Opcodes.IRETURN)));
            m.maxStack = Math.max(1, slot + 1);
            m.maxLocals = Math.max(m.maxLocals, slot);
        }
        return true;
    }

    private static final String INVOKER = "Lorg/spongepowered/asm/mixin/gen/Invoker;";

    /** Mixin's generated-member annotations: the method is written by Mixin from the target's field or method. */
    private static final java.util.Set<String> GENERATED = java.util.Set.of("Lorg/spongepowered/asm/mixin/gen/Accessor;", "Lorg/spongepowered/asm/mixin/gen/Invoker;");

    private static boolean shadow(List<AnnotationNode> visible, List<AnnotationNode> invisible) {
        if (visible != null) for (AnnotationNode a : visible) if (a.desc.equals(SHADOW)) return true;
        if (invisible != null) for (AnnotationNode a : invisible) if (a.desc.equals(SHADOW)) return true;
        return false;
    }
}
