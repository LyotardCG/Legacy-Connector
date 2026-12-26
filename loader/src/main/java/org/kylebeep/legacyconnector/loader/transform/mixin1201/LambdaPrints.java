package org.kylebeep.legacyconnector.loader.transform.mixin1201;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.GZIPInputStream;
import org.kylebeep.legacyconnector.loader.transform.ForwardStage;
import org.objectweb.asm.Handle;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.IntInsnNode;
import org.objectweb.asm.tree.InvokeDynamicInsnNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;

/**
 * What each lambda of 1.21.1 does, as a short print of its body ({@code mc-lambdas.index.gz}, written by {@code tools.McMembers1201Tool}).
 *
 * <p>The number in {@code lambda$static$18} is the compiler's count, and it is not the same in every game a player has: another NeoForge build may add a
 * lambda before it, and in the classes NeoForge does not patch, the player's game holds Mojang's own compilation, which numbers some lambdas otherwise than
 * the development jar the translation knows. A hook that names a number can then sit in another lambda of the same shape. So the last step of a mixin's
 * translation writes, instead of the number, a selector that holds the lambda's print; the runtime's {@code LambdaSelector} compares it with the class that
 * is really loaded, takes the lambda that does the same work, and refuses with a report line when none can be told.
 */
public final class LambdaPrints {
    /** The id of the runtime's selector ({@code mixinplugin.LambdaSelector}). */
    public static final String SELECTOR = "@legacyconnector:lambda";

    /** One lambda: {@code print} of its body, and its place among the {@code twins} lambdas of the class with the same method, descriptor and print. */
    record Entry(String name, String desc, String print, int rank, int twins) {}

    private static Map<String, String> lines;

    private LambdaPrints() {}

    /** The method a lambda was written in, with the prefix: {@code lambda$static$} of {@code lambda$static$18}; null for another name. */
    static String stem(String name) {
        if (!name.startsWith("lambda$")) return null;
        int end = name.length();
        while (end > 0 && Character.isDigit(name.charAt(end - 1))) end--;
        return end == name.length() || end < 2 || name.charAt(end - 1) != '$' ? null : name.substring(0, end);
    }

    /**
     * The members, types and constants a body names, in any order, without the numbers of the lambdas among them: the same for two compilations of the same
     * source. {@code mixinplugin.LambdaSelector.print} computes the same on the loaded class (a test compares the two).
     */
    public static String print(MethodNode m) {
        List<String> parts = new ArrayList<>();
        for (AbstractInsnNode i : m.instructions) {
            if (i instanceof MethodInsnNode c) parts.add(c.owner + "." + unnumbered(c.name) + c.desc);
            else if (i instanceof FieldInsnNode f) parts.add(f.owner + "." + f.name + ":" + f.desc);
            else if (i instanceof TypeInsnNode t) parts.add("t" + t.desc);
            else if (i instanceof LdcInsnNode l) parts.add("k" + l.cst);
            else if (i instanceof IntInsnNode n) parts.add("i" + n.operand);
            else if (i.getOpcode() >= Opcodes.ICONST_M1 && i.getOpcode() <= Opcodes.DCONST_1) parts.add("o" + i.getOpcode());
            else if (i instanceof InvokeDynamicInsnNode d) {
                parts.add(d.name + d.desc);
                for (Object arg : d.bsmArgs) {
                    if (arg instanceof Handle h) parts.add(h.getOwner() + "." + unnumbered(h.getName()) + h.getDesc());
                    else if (!(arg instanceof Type)) parts.add("k" + arg);
                }
            }
        }
        String[] sorted = parts.toArray(new String[0]);
        Arrays.sort(sorted);
        return Integer.toHexString(String.join("|", sorted).hashCode());
    }

    private static String unnumbered(String name) {
        String stem = stem(name);
        return stem == null ? name : stem;
    }

    /** The index line of a class: {@code owner TAB name desc SPACE print TAB ...}, null for a class without lambdas. */
    public static String line(ClassNode node) {
        StringBuilder out = new StringBuilder();
        for (MethodNode m : node.methods) if (stem(m.name) != null) out.append('\t').append(m.name).append(m.desc).append(' ').append(print(m));
        return out.isEmpty() ? null : node.name + out;
    }

    private static synchronized String[] of(String owner) {
        if (lines == null) {
            Map<String, String> all = new HashMap<>();
            try (InputStream raw = ForwardStage.D_1201.open("mc-lambdas.index.gz")) {
                if (raw != null) {
                    BufferedReader r = new BufferedReader(new InputStreamReader(new GZIPInputStream(raw), StandardCharsets.UTF_8));
                    for (String l = r.readLine(); l != null; l = r.readLine()) all.put(l.substring(0, l.indexOf('\t')), l);
                }
            } catch (IOException e) {
                throw new IllegalStateException("Corrupt mc-lambdas.index.gz", e);
            }
            lines = all;
        }
        String line = lines.get(owner);
        return line == null ? new String[0] : line.split("\t");
    }

    /** The lambda {@code name} of 1.21.1's {@code owner} ({@code desc} null: any), or null when it has none, or several of that name. */
    static Entry entry(String owner, String name, String desc) {
        String stem = stem(name);
        if (stem == null) return null;
        String[] all = of(owner);
        String found = null, print = null;
        for (int i = 1; i < all.length; i++) {
            int paren = all[i].indexOf('('), space = all[i].lastIndexOf(' ');
            if (!all[i].substring(0, paren).equals(name) || desc != null && !all[i].substring(paren, space).equals(desc)) continue;
            if (found != null) return null;
            found = all[i].substring(paren, space);
            print = all[i].substring(space + 1);
        }
        if (found == null) return null;
        List<Integer> twins = new ArrayList<>();
        for (int i = 1; i < all.length; i++) {
            int paren = all[i].indexOf('(');
            String other = all[i].substring(0, paren);
            if (stem.equals(stem(other)) && all[i].substring(paren).equals(found + " " + print)) twins.add(Integer.parseInt(other.substring(stem.length())));
        }
        twins.sort(null);
        return new Entry(name, found, print, twins.indexOf(Integer.parseInt(name.substring(stem.length()))), twins.size());
    }

    /**
     * The last step of a mixin's translation: every selector of a lambda that 1.21.1's class has becomes the runtime's selector with that lambda's print. A
     * selector that is a pattern, names a lambda the class does not have, or belongs to a mixin of several classes stays as it is.
     */
    public static int pin(ClassNode node, List<String> targets) {
        if (targets.size() != 1) return 0;
        int pinned = 0;
        for (MethodNode handler : node.methods) {
            for (AnnotationNode a : InjectionRepair.injectorAnnotations(handler)) {
                for (int i = 0; a.values != null && i + 1 < a.values.size(); i += 2) {
                    if (!"method".equals(a.values.get(i)) || !(a.values.get(i + 1) instanceof List<?> selectors)) continue;
                    List<Object> out = new ArrayList<>(selectors);
                    boolean changed = false;
                    for (int s = 0; s < out.size(); s++) {
                        if (!(out.get(s) instanceof String sel) || !sel.contains("lambda$")) continue;
                        var m = InjectionRepair.SELECTOR.matcher(sel);
                        if (!m.matches() || m.group(1) != null && !m.group(1).equals("L" + targets.get(0) + ";")) continue;
                        Entry e = entry(targets.get(0), m.group(2), m.group(3));
                        if (e == null) continue;
                        out.set(s, SELECTOR + "(" + e.name() + "|" + e.desc() + "|" + e.print() + "|" + e.rank() + "|" + e.twins() + ")");
                        changed = true;
                        pinned++;
                    }
                    if (changed) a.values.set(i + 1, out);
                }
            }
        }
        return pinned;
    }
}
