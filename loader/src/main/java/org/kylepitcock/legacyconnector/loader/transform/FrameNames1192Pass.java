package org.kylepitcock.legacyconnector.loader.transform;

import java.util.Map;
import java.util.TreeSet;
import java.util.WeakHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InvokeDynamicInsnNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * Forward stage C (1.19.2): method names of stack frames. 1.19.2's runtime frames of Minecraft classes carried SRG names ({@code m_93009_}), and mods
 * compared them with names in their own constants ({@code "Gui:m_93009_"}, a list of callers to skip). 1.21.1 frames carry Mojang names. A call of
 * {@code StackTraceElement.getMethodName()} or {@code StackWalker.StackFrame.getMethodName()} becomes {@code Frames1192.methodName(frame, refs)}, where
 * {@code refs} lists the SRG method ids the jar's own constants name ({@code id}, or {@code Class:id} when a class name stands in front): the runtime
 * maps the frame's name back through the shipped 1.19.2 name table and picks among ids that share a name with them. No new mapping data is shipped.
 */
final class FrameNames1192Pass {
    private FrameNames1192Pass() {}

    static final String HELPER = "org/kylepitcock/legacyconnector/v1_19_2/migrate/Frames1192";
    private static final Pattern ID = Pattern.compile("(?:([A-Za-z0-9_$]+)[:#.])?(m_\\d+_)");
    private static final Map<Mc1201Hierarchy, String> REFS = new WeakHashMap<>();

    static int apply(ClassNode node, Mc1201Hierarchy h) {
        return apply(node, h, HELPER, "");
    }

    static final String HELPER_1201 = "org/kylepitcock/legacyconnector/v1_20_1/migrate/Frames1201";

    /**
     * A Forge 1.20.1 jar: the same rewrite with {@code Frames1201}, whose refs also carry the methods 1.21.1 renamed ({@code new>old}, from the stage's
     * member renames and mixin-target renames), so a frame's 1.21.1 name goes back to the 1.20.1 method before its SRG id is looked up.
     */
    static int apply1201(ClassNode node, Mc1201Hierarchy h) {
        return apply(node, h, HELPER_1201, renames1201());
    }

    private static volatile String renames1201;

    static String renames1201() {
        String r = renames1201;
        if (r != null) return r;
        TreeSet<String> out = new TreeSet<>();
        // mc-members.tsv: owner, old name, descriptor (methods: "(" ...), new name; mixin-targets.tsv: R, owner, old name, new name
        for (String[] f : rows(ForwardStage.D_1201, "mc-members.tsv")) {
            if (f.length >= 4 && f[2].startsWith("(") || f.length >= 4 && f[2].equals("*")) token(f[3], f[1], out);
        }
        for (String[] f : rows(ForwardStage.D_1201, "mixin-targets.tsv")) if (f.length >= 4 && f[0].equals("R")) token(f[3], f[2], out);
        renames1201 = r = String.join(" ", out);
        return r;
    }

    private static void token(String now, String old, TreeSet<String> out) {
        if (now.equals(old) || now.startsWith("<") || old.startsWith("<") || now.contains(" ") || old.contains(" ")) return;
        out.add(now + ">" + old);
    }

    private static java.util.List<String[]> rows(ForwardStage stage, String file) {
        java.util.List<String[]> out = new java.util.ArrayList<>();
        try (java.io.InputStream in = stage.open(file)) {
            if (in == null) return out;
            java.io.BufferedReader r = new java.io.BufferedReader(new java.io.InputStreamReader(in, java.nio.charset.StandardCharsets.UTF_8));
            for (String l = r.readLine(); l != null; l = r.readLine()) if (!l.isBlank() && !l.startsWith("#")) out.add(l.strip().split("\t", -1));
        } catch (java.io.IOException e) {
            // no renames
        }
        return out;
    }

    private static int apply(ClassNode node, Mc1201Hierarchy h, String helperClass, String extraRefs) {
        int n = 0;
        String refs = null;
        for (MethodNode m : node.methods) {
            if (m.instructions == null) continue;
            for (AbstractInsnNode in = m.instructions.getFirst(); in != null; in = in.getNext()) {
                if (!(in instanceof MethodInsnNode call) || !call.name.equals("getMethodName") || !call.desc.equals("()Ljava/lang/String;")) continue;
                String frame = switch (call.owner) {
                    case "java/lang/StackTraceElement", "java/lang/StackWalker$StackFrame" -> call.owner;
                    default -> null;
                };
                if (frame == null) continue;
                if (refs == null) refs = extraRefs.isEmpty() ? refs(h) : (refs(h) + " " + extraRefs).strip();
                InsnList with = new InsnList();
                with.add(new LdcInsnNode(refs));
                MethodInsnNode helper = new MethodInsnNode(Opcodes.INVOKESTATIC, helperClass, "methodName", "(L" + frame + ";Ljava/lang/String;)Ljava/lang/String;", false);
                with.add(helper);
                m.instructions.insertBefore(call, with);
                m.instructions.remove(call);
                in = helper;
                m.maxStack++;
                n++;
            }
        }
        return n;
    }

    /** The SRG method ids the jar's constants name, space separated ({@code m_1_ Gui:m_2_}); cached per translation. */
    static synchronized String refs(Mc1201Hierarchy h) {
        String r = REFS.get(h);
        if (r != null) return r;
        TreeSet<String> out = new TreeSet<>();
        for (ClassNode c : h.modClasses()) {
            for (FieldNode f : c.fields) if (f.value instanceof String s) collect(s, out);
            for (MethodNode m : c.methods) {
                if (m.instructions == null) continue;
                for (AbstractInsnNode in : m.instructions) {
                    if (in instanceof LdcInsnNode ldc && ldc.cst instanceof String s) collect(s, out);
                    else if (in instanceof InvokeDynamicInsnNode indy) {
                        for (Object a : indy.bsmArgs) if (a instanceof String s) collect(s, out);
                    }
                }
            }
        }
        r = String.join(" ", out);
        REFS.put(h, r);
        return r;
    }

    private static void collect(String s, TreeSet<String> out) {
        if (s.indexOf("m_") < 0) return;
        Matcher m = ID.matcher(s);
        while (m.find()) out.add(m.group(1) == null ? m.group(2) : m.group(1) + ":" + m.group(2));
    }
}
