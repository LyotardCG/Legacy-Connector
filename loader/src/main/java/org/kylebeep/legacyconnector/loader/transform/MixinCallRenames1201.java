package org.kylebeep.legacyconnector.loader.transform;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.kylebeep.legacyconnector.loader.transform.mixin1201.HostIndex;
import org.kylebeep.legacyconnector.loader.transform.mixin1201.InjectionRepair;
import org.kylebeep.legacyconnector.loader.transform.mixin1201.TargetRemap;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * Mixins follow the in-place renames of {@code mc-calls.tsv}: a row {@code owner name desc = newName} with an unchanged descriptor says a method only got
 * another name (1.16's {@code Entity.isGlowing()} is {@code isCurrentlyGlowing()} since 1.17). The mod's calls take the new name through the row; here the
 * names a mixin spells out do too: injector selectors, {@code @At} call targets and {@code @Overwrite} methods, which else were dropped as gone.
 * <p>
 * The rows are those of the jar's own stages. A name is changed only when the old method is proven absent and the new one proven present in 1.21.1, and
 * never where {@code mixin-targets.tsv} has a row of its own (that one also adapts the handler).
 */
final class MixinCallRenames1201 {
    private static final String AT = "Lorg/spongepowered/asm/mixin/injection/At;";
    private static final String OVERWRITE = "Lorg/spongepowered/asm/mixin/Overwrite;";
    private static final Pattern SELECTOR = Pattern.compile("^(L[^;]+;)?([A-Za-z0-9_$]+)(\\(.*)?$");
    private static final Pattern CALL = Pattern.compile("^L([^;]+);([A-Za-z0-9_$]+)(\\(.*)$");

    private MixinCallRenames1201() {}

    /** The new name a row gives {@code owner.name+desc} (no row of an ancestor), or null when it has none or also changes the descriptor. */
    static String rowName(Mc1201Tables t, String owner, String name, String desc) {
        Mc1201Tables.Call c = t.calls.get(owner + "." + name + desc);
        if (c == null || !c.helper().equals("=") || c.helperName().equals("-") || c.helperName().equals(name)) return null;
        return c.helperDesc() == null || c.helperDesc().equals(desc) ? c.helperName() : null;
    }

    /** Renames the selectors, call targets and overwrites of {@code node}; one note each. Returns how many. */
    static int apply(ClassNode node, List<String> targets, HostIndex idx, Mc1201Tables t, List<String> notes) {
        if (t == null || targets.isEmpty()) return 0;
        int n = 0;
        for (MethodNode m : List.copyOf(node.methods)) {
            for (List<AnnotationNode> list : java.util.Arrays.asList(m.visibleAnnotations, m.invisibleAnnotations)) {
                if (list == null) continue;
                for (AnnotationNode a : list) {
                    if (InjectionRepair.isInjector(a.desc)) {
                        n += selectors(node, m, a, targets, idx, t, notes);
                        n += points(node, m, a, idx, t, notes);
                    } else if (a.desc.equals(OVERWRITE) && (a.values == null || !a.values.contains("aliases"))) {
                        n += overwrite(node, m, targets.get(0), idx, t, notes);
                    }
                }
            }
        }
        return n;
    }

    private static int selectors(ClassNode node, MethodNode m, AnnotationNode a, List<String> targets, HostIndex idx, Mc1201Tables t, List<String> notes) {
        if (a.values == null) return 0;
        int n = 0;
        String point = InjectionRepair.point(a);
        for (int i = 0; i + 1 < a.values.size(); i += 2) {
            if (!"method".equals(a.values.get(i))) continue;
            Object value = a.values.get(i + 1);
            List<Object> out = new ArrayList<>(value instanceof List<?> l ? l : List.of(value));
            boolean changed = false;
            for (int j = 0; j < out.size(); j++) {
                if (!(out.get(j) instanceof String s)) continue;
                Matcher sel = SELECTOR.matcher(s);
                if (!sel.matches()) continue;
                String prefix = sel.group(1) == null ? "" : sel.group(1);
                String desc = sel.group(3);
                // every target must agree: one selector serves them all
                List<String> owners = prefix.isEmpty() ? targets : List.of(prefix.substring(1, prefix.length() - 1));
                String renamed = null;
                for (String owner : owners) {
                    // an S row says where this point of the old method went: MouseHandler.turnPlayer() is handleAccumulatedMovement() to its callers, but
                    // turns the player in turnPlayer(double)
                    if (point != null && !TargetRemap.scopedAll(owner, sel.group(2), desc, point, InjectionRepair.pointOrdinal(a)).isEmpty()) {
                        renamed = null;
                        break;
                    }
                    String r = desc == null ? renamedByName(owner, sel.group(2), idx, t) : renamed(owner, sel.group(2), desc, idx, t);
                    if (r == null || renamed != null && !renamed.equals(r)) {
                        renamed = null;
                        break;
                    }
                    renamed = r;
                }
                if (renamed == null) continue;
                String now = prefix + renamed + (desc == null ? "" : desc);
                out.set(j, now);
                changed = true;
                n++;
                notes.add("Mixin " + node.name + "." + m.name + ": target " + s + " is " + now + " in 1.21.1 (renamed)");
            }
            if (changed) a.values.set(i + 1, out);
        }
        return n;
    }

    /** Every {@code @At} below the annotation ({@code at}, a slice's {@code from} and {@code to}). */
    private static int points(ClassNode node, MethodNode m, AnnotationNode a, HostIndex idx, Mc1201Tables t, List<String> notes) {
        if (a.values == null) return 0;
        int n = 0;
        for (int i = 0; i + 1 < a.values.size(); i += 2) {
            Object v = a.values.get(i + 1);
            for (Object o : v instanceof List<?> l ? l : List.of(v)) if (o instanceof AnnotationNode inner) n += points(node, m, inner, idx, t, notes);
            if (!a.desc.equals(AT) || !"target".equals(a.values.get(i)) || !(v instanceof String s)) continue;
            Matcher call = CALL.matcher(s);
            if (!call.matches() || TargetRemap.at(call.group(1), call.group(2), call.group(3)) != null) continue;
            String r = renamed(call.group(1), call.group(2), call.group(3), idx, t);
            if (r == null) continue;
            String now = "L" + call.group(1) + ";" + r + call.group(3);
            a.values.set(i + 1, now);
            n++;
            notes.add("Mixin " + node.name + "." + m.name + ": @At " + s + " is " + now + " in 1.21.1 (renamed)");
        }
        return n;
    }

    private static int overwrite(ClassNode node, MethodNode m, String target, HostIndex idx, Mc1201Tables t, List<String> notes) {
        String r = renamed(target, m.name, m.desc, idx, t);
        if (r == null) return 0;
        for (MethodNode other : node.methods) if (other.name.equals(r) && other.desc.equals(m.desc)) return 0;
        String old = m.name;
        for (MethodNode user : node.methods) {
            for (AbstractInsnNode in : user.instructions) {
                if (in instanceof MethodInsnNode mi && mi.owner.equals(node.name) && mi.name.equals(old) && mi.desc.equals(m.desc)) mi.name = r;
            }
        }
        m.name = r;
        notes.add("Mixin " + node.name + ": @Overwrite " + old + m.desc + " is " + r + " in 1.21.1 (renamed)");
        return 1;
    }

    /** The 1.21.1 name of {@code owner.name+desc} by a row of the owner or a class above it, or null when it still exists, is unknown or has no such row. */
    private static String renamed(String owner, String name, String desc, HostIndex idx, Mc1201Tables t) {
        if (!idx.hasClass(owner)) return null;
        HostIndex.Lookup old = idx.methods(owner, name);
        if (old == null || !old.chainComplete() || old.chain().contains(desc)) return null;
        List<String> supers = idx.allSupers(owner);
        if (!TargetRemap.renamed(owner, name, supers).equals(name) || TargetRemap.method(owner, name, desc, supers) != null) return null;
        String r = rowName(t, owner, name, desc);
        for (int i = 0; r == null && i < supers.size(); i++) r = rowName(t, supers.get(i), name, desc);
        if (r == null) return null;
        HostIndex.Lookup now = idx.methods(owner, r);
        return now != null && now.chain().contains(desc) ? r : null;
    }

    /** As {@link #renamed} for a selector without a descriptor: only when 1.21.1 has no method of the old name at all and the rows give one new name. */
    private static String renamedByName(String owner, String name, HostIndex idx, Mc1201Tables t) {
        if (!idx.hasClass(owner)) return null;
        HostIndex.Lookup old = idx.methods(owner, name);
        if (old == null || !old.gone()) return null;
        List<String> owners = new ArrayList<>(List.of(owner));
        owners.addAll(idx.allSupers(owner));
        String found = null;
        for (Mc1201Tables.Call c : t.calls.values()) {
            if (!c.name().equals(name) || !owners.contains(c.owner())) continue;
            String r = renamed(owner, name, c.desc(), idx, t);
            if (r == null || found != null && !found.equals(r)) return null;
            found = r;
        }
        return found;
    }
}
