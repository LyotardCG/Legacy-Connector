package org.kylepitcock.legacyconnector.loader.transform;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Set;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * Forward stage A1 (1.16.5): a raw call of an OpenGL function the core profile does not have ({@code gl-removed.tsv}: LWJGL's compatibility
 * classes minus its core classes) that no call row routes. LWJGL aborted the JVM at such a call ("a function that is not available in the current
 * context was called"), whatever the mod meant by it. The call becomes: its arguments dropped, {@code GlRemoved1165.missing(function, caller)}
 * (logged once per function), and the default of its return type (0, false, null), so an unrouted function costs its effect, never the game.
 * Functions the layer emulates have rows ({@code mc-calls.tsv} of 1.16.5 and 1.20.1) and are left to them.
 */
final class GlRemoved1165Pass {
    static final String HELPER = "org/kylepitcock/legacyconnector/v1_16_5/client/GlRemoved1165";
    static final String HELPER_DESC = "(Ljava/lang/String;Ljava/lang/String;)V";

    private GlRemoved1165Pass() {}

    private static volatile Set<String> removed;

    /** owner TAB name TAB descriptor of each removed function no row routes. */
    static Set<String> removed() {
        Set<String> r = removed;
        if (r == null) {
            r = new HashSet<>();
            read(ForwardStage.A1_1165, "gl-removed.tsv", r, true);
            Set<String> routed = new HashSet<>();
            read(ForwardStage.A1_1165, "mc-calls.tsv", routed, false);
            read(ForwardStage.D_1201, "mc-calls.tsv", routed, false);
            r.removeAll(routed);
            removed = r = Set.copyOf(r);
        }
        return r;
    }

    private static void read(ForwardStage stage, String file, Set<String> into, boolean required) {
        try (InputStream in = stage.open(file)) {
            if (in == null) {
                if (required) throw new IllegalStateException("Missing table " + file);
                return;
            }
            BufferedReader b = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            for (String l = b.readLine(); l != null; l = b.readLine()) {
                if (!l.startsWith("org/lwjgl/opengl/")) continue;
                String[] f = l.strip().split("\t", -1);
                if (f.length >= 3) into.add(f[0] + "\t" + f[1] + "\t" + f[2]);
            }
        } catch (IOException e) {
            throw new IllegalStateException("Corrupt table " + file, e);
        }
    }

    static boolean isRemoved(MethodInsnNode call) {
        return call.getOpcode() == Opcodes.INVOKESTATIC && call.owner.startsWith("org/lwjgl/opengl/GL")
                && removed().contains(call.owner + "\t" + call.name + "\t" + call.desc);
    }

    static int apply(ClassNode node) {
        int n = 0;
        for (MethodNode m : node.methods) {
            if (m.instructions == null || m.instructions.size() == 0) continue;
            for (AbstractInsnNode in = m.instructions.getFirst(); in != null; ) {
                AbstractInsnNode next = in.getNext();
                if (in instanceof MethodInsnNode call && isRemoved(call)) {
                    m.instructions.insertBefore(call, replacement(call, node.name + "." + m.name));
                    m.instructions.remove(call);
                    n++;
                }
                in = next;
            }
        }
        return n;
    }

    /** The arguments popped (last first), the log call, the return type's default. */
    static InsnList replacement(MethodInsnNode call, String caller) {
        InsnList out = new InsnList();
        Type[] args = Type.getArgumentTypes(call.desc);
        for (int i = args.length - 1; i >= 0; i--) out.add(new InsnNode(args[i].getSize() == 2 ? Opcodes.POP2 : Opcodes.POP));
        out.add(new LdcInsnNode(call.owner.substring(call.owner.lastIndexOf('/') + 1) + "." + call.name + call.desc));
        out.add(new LdcInsnNode(caller.replace('/', '.')));
        out.add(new MethodInsnNode(Opcodes.INVOKESTATIC, HELPER, "missing", HELPER_DESC, false));
        switch (Type.getReturnType(call.desc).getSort()) {
            case Type.VOID -> {}
            case Type.LONG -> out.add(new InsnNode(Opcodes.LCONST_0));
            case Type.FLOAT -> out.add(new InsnNode(Opcodes.FCONST_0));
            case Type.DOUBLE -> out.add(new InsnNode(Opcodes.DCONST_0));
            case Type.OBJECT, Type.ARRAY -> out.add(new InsnNode(Opcodes.ACONST_NULL));
            default -> out.add(new InsnNode(Opcodes.ICONST_0));
        }
        return out;
    }
}
