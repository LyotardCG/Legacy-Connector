package org.kylepitcock.legacyconnector.loader.transform;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import org.objectweb.asm.Handle;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InvokeDynamicInsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * {@code LambdaMetafactory.altMetafactory} call sites whose bridge signatures or marker interfaces collide once legacy types are erased or renamed.
 * Scala (and javac for intersection casts) list the extra bridge signatures of a lambda: a Scala {@code () => entry} as a {@code Supplier} declared
 * the bridge {@code ()IForgeRegistryEntry} beside {@code get()Object}; with Forge 1.18.2's {@code IForgeRegistryEntry} erased to {@code Object}
 * both are {@code ()Object}, and the JVM refuses the generated lambda class ("Duplicate method name get"), so the mod fails to construct. A bridge
 * equal to the interface method's type or to an earlier bridge is dropped (the class already has that method), as is a marker interface that is
 * the lambda's own interface, {@code Object}, or listed twice. Nothing else of the call site changes.
 */
public final class LambdaBridges1201 {
    static final String LMF = "java/lang/invoke/LambdaMetafactory";
    static final int FLAG_MARKERS = 2;
    static final int FLAG_BRIDGES = 4;

    private LambdaBridges1201() {}

    /** Cleans every altMetafactory call site of the class; the number changed. */
    public static int apply(ClassNode node) {
        int changed = 0;
        for (MethodNode m : node.methods) {
            if (m.instructions == null) continue;
            for (AbstractInsnNode insn : m.instructions) {
                if (insn instanceof InvokeDynamicInsnNode indy && clean(indy)) changed++;
            }
        }
        return changed;
    }

    static boolean clean(InvokeDynamicInsnNode indy) {
        Handle bsm = indy.bsm;
        if (bsm == null || !LMF.equals(bsm.getOwner()) || !"altMetafactory".equals(bsm.getName())) return false;
        Object[] args = indy.bsmArgs;
        if (args == null || args.length < 4 || !(args[0] instanceof Type sam) || !(args[3] instanceof Integer flags)) return false;
        int at = 4;
        List<Object> out = new ArrayList<>(List.of(args).subList(0, 4));
        boolean changed = false;
        if ((flags & FLAG_MARKERS) != 0) {
            if (at >= args.length || !(args[at] instanceof Integer n) || at + 1 + n > args.length) return false;
            String own = Type.getReturnType(indy.desc).getInternalName();
            Set<String> markers = new LinkedHashSet<>();
            for (int i = 0; i < n; i++) {
                if (!(args[at + 1 + i] instanceof Type t)) return false;
                String name = t.getInternalName();
                if (name.equals(own) || name.equals("java/lang/Object") || !markers.add(name)) changed = true;
            }
            out.add(markers.size());
            for (String s : markers) out.add(Type.getObjectType(s));
            at += 1 + n;
        }
        if ((flags & FLAG_BRIDGES) != 0) {
            if (at >= args.length || !(args[at] instanceof Integer n) || at + 1 + n > args.length) return false;
            Set<String> bridges = new LinkedHashSet<>();
            for (int i = 0; i < n; i++) {
                if (!(args[at + 1 + i] instanceof Type t)) return false;
                String desc = t.getDescriptor();
                if (desc.equals(sam.getDescriptor()) || !bridges.add(desc)) changed = true;
            }
            out.add(bridges.size());
            for (String s : bridges) out.add(Type.getMethodType(s));
            at += 1 + n;
        }
        if (!changed) return false;
        for (int i = at; i < args.length; i++) out.add(args[i]);
        indy.bsmArgs = out.toArray();
        return true;
    }
}
