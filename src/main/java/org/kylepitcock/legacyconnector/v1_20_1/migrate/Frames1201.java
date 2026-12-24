package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import org.kylepitcock.legacyconnector.v1_19_2.migrate.Frames1192;

/**
 * Method names of stack frames as Forge 1.20.1 code saw them. Forge 1.20.1's runtime frames of Minecraft methods carried SRG ids ({@code m_280039_}),
 * and mods compare a frame's {@code class:method} with names in their own constants (a list of callers whose drawing they leave alone). 1.21.1 frames
 * carry Mojang names, some of them of methods 1.21.1 renamed ({@code renderDirtBackground} is {@code renderMenuBackground}). A call of
 * {@code StackTraceElement.getMethodName()} or {@code StackWalker.StackFrame.getMethodName()} in a 1.20.1 jar becomes {@link #methodName}: the frame's name
 * goes back through the renames ({@code refs} carries them as {@code new>old}, with the SRG ids the jar's constants name) and then to the 1.20.1 SRG id
 * the way {@link Frames1192} picks a 1.19.2 one. A frame of a mod class, or a name nothing settles, keeps its name.
 */
public final class Frames1201 {
    static final String SRG_TABLE = "legacyconnector/mappings/1.20.1/srg-mojang.tsv";
    private static volatile java.util.Map<String, java.util.List<String>> table;
    private static final java.util.Map<String, java.util.Map<String, java.util.List<String>>> RENAMES = new java.util.concurrent.ConcurrentHashMap<>();

    private Frames1201() {}

    /** {@code StackTraceElement.getMethodName()} in 1.20.1 code. */
    public static String methodName(StackTraceElement frame, String refs) {
        return name(frame.getClassName(), frame.getMethodName(), refs);
    }

    /** {@code StackWalker.StackFrame.getMethodName()} in 1.20.1 code. */
    public static String methodName(StackWalker.StackFrame frame, String refs) {
        return name(frame.getClassName(), frame.getMethodName(), refs);
    }

    static String name(String className, String name, String refs) {
        if (className == null || name == null || !(className.startsWith("net.minecraft.") || className.startsWith("com.mojang."))) return name;
        java.util.Map<String, java.util.List<String>> t = table();
        String base = name;
        java.util.List<String> olds = refs == null ? null : RENAMES.computeIfAbsent(refs, Frames1201::parseRenames).get(name);
        if (olds != null) {
            if (olds.size() == 1) base = olds.get(0);
            else {
                // several 1.20.1 methods became this one: the one whose SRG id the mod names
                for (String old : olds) {
                    String id = Frames1192.srgName(t, className, old, refs);
                    if (!id.equals(old) && refs.contains(id)) return id;
                }
            }
        }
        return Frames1192.srgName(t, className, base, refs);
    }

    private static java.util.Map<String, java.util.List<String>> parseRenames(String refs) {
        java.util.Map<String, java.util.List<String>> out = new java.util.HashMap<>();
        for (String r : refs.split(" ")) {
            int gt = r.indexOf('>');
            if (gt > 0 && gt < r.length() - 1) {
                java.util.List<String> l = out.computeIfAbsent(r.substring(0, gt), k -> new java.util.ArrayList<>(1));
                String old = r.substring(gt + 1);
                if (!l.contains(old)) l.add(old);
            }
        }
        return out;
    }

    private static java.util.Map<String, java.util.List<String>> table() {
        java.util.Map<String, java.util.List<String>> t = table;
        if (t == null) table = t = Frames1192.loadTable(SRG_TABLE);
        return t;
    }

    /** Tests: a table read from {@code reader} instead of the shipped one. */
    static void useTable(java.io.Reader reader) throws java.io.IOException {
        java.util.Map<String, java.util.List<String>> out = new java.util.HashMap<>();
        Frames1192.readTable(reader, out);
        table = out;
    }
}
