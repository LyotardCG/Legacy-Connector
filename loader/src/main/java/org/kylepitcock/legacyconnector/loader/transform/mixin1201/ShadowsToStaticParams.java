package org.kylepitcock.legacyconnector.loader.transform.mixin1201;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * A mixin of a method that 1.21.1 moved to a STATIC method of another class (C rows of mixin-targets.tsv: 1.19.2 {@code CombatTracker.prepareForDamage}
 * read {@code this.mob}, 1.21.1 {@code FallLocation.getCurrentFallLocation(LivingEntity)} takes that entity). A handler that read a {@code @Shadow} field
 * of the old owner ({@code this.mob}) has no instance in the static target; when the new method has exactly one parameter of the field's type, that
 * parameter is the value the field held, so the read becomes a {@code @Local(argsOnly = true)} parameter of the handler. The handler then no longer
 * reads the mixin instance and the repair makes it static. A shadow field no handler reads any more is removed.
 * Left alone: a write of the field, a read on anything but {@code this}, a type the new method takes twice or not at all, an @Inject capturing locals.
 */
public final class ShadowsToStaticParams implements Opcodes {
    static final String LOCAL = "Lcom/llamalad7/mixinextras/sugar/Local;";
    private static final String SHADOW = "Lorg/spongepowered/asm/mixin/Shadow;";

    private ShadowsToStaticParams() {}

    /**
     * {@code newMethods}: each injector-annotated handler of {@code copy} with the descriptors of the static 1.21.1 methods its selectors now name
     * (empty or absent: not moved to a static method). Answers the handlers rewritten.
     */
    public static int rewrite(ClassNode copy, Map<MethodNode, List<String>> newMethods) {
        Map<String, FieldNode> shadows = new java.util.HashMap<>();
        for (FieldNode f : copy.fields) if (annotated(f.visibleAnnotations) || annotated(f.invisibleAnnotations)) shadows.put(f.name, f);
        if (shadows.isEmpty()) return 0;
        // a field written anywhere keeps its meaning only on an instance
        for (MethodNode m : copy.methods) for (AbstractInsnNode in : m.instructions) {
            if (in instanceof FieldInsnNode fi && fi.getOpcode() == PUTFIELD && fi.owner.equals(copy.name)) shadows.remove(fi.name);
        }
        int n = 0;
        for (Map.Entry<MethodNode, List<String>> e : newMethods.entrySet()) {
            MethodNode m = e.getKey();
            if ((m.access & ACC_STATIC) != 0 || e.getValue() == null || e.getValue().isEmpty() || capturesLocals(m)) continue;
            // the reads of shadow fields on this, by field type; every one must find the type once in every new method
            List<VarInsnNode[]> loads = new ArrayList<>();
            List<FieldInsnNode> reads = new ArrayList<>();
            boolean other = false;
            for (AbstractInsnNode in : m.instructions) {
                if (!(in instanceof FieldInsnNode fi) || fi.getOpcode() != GETFIELD || !fi.owner.equals(copy.name) || !shadows.containsKey(fi.name)) continue;
                AbstractInsnNode p = prev(fi);
                if (!(p instanceof VarInsnNode v) || v.getOpcode() != ALOAD || v.var != 0) { other = true; break; }
                loads.add(new VarInsnNode[] {v});
                reads.add(fi);
            }
            if (other || reads.isEmpty()) continue;
            Set<String> types = new java.util.LinkedHashSet<>();
            for (FieldInsnNode fi : reads) types.add(fi.desc);
            boolean everyOnce = true;
            for (String desc : e.getValue()) for (String t : types) if (count(Type.getArgumentTypes(desc), t) != 1) everyOnce = false;
            if (!everyOnce) continue;
            // one new handler parameter per field type, appended (MixinExtras sugar parameters follow the injector's own)
            Type[] args = Type.getArgumentTypes(m.desc);
            List<ParamAlignment.Insert> inserts = new ArrayList<>();
            int i = args.length;
            for (String t : types) inserts.add(new ParamAlignment.Insert(i++, t));
            int firstNew = 1;
            for (Type a : args) firstNew += a.getSize();
            if (!HandlerResigner.resign(m, inserts)) continue;
            // the slots the new parameters got
            Map<String, Integer> slotOf = new java.util.HashMap<>();
            int slot = firstNew;
            for (String t : types) {
                slotOf.put(t, slot);
                slot += Type.getType(t).getSize();
            }
            for (int k = 0; k < reads.size(); k++) {
                FieldInsnNode fi = reads.get(k);
                m.instructions.remove(loads.get(k)[0]);
                m.instructions.set(fi, new VarInsnNode(ALOAD, slotOf.get(fi.desc)));
            }
            markLocals(m, args.length, types.size());
            n++;
        }
        if (n > 0) {
            Set<String> stillRead = new HashSet<>();
            for (MethodNode m : copy.methods) for (AbstractInsnNode in : m.instructions) {
                if (in instanceof FieldInsnNode fi && fi.owner.equals(copy.name)) stillRead.add(fi.name);
            }
            copy.fields.removeIf(f -> shadows.containsKey(f.name) && !stillRead.contains(f.name));
        }
        return n;
    }

    @SuppressWarnings("unchecked")
    private static void markLocals(MethodNode m, int first, int count) {
        int total = Type.getArgumentTypes(m.desc).length;
        List<AnnotationNode>[] params = m.visibleParameterAnnotations;
        if (params == null || params.length != total) {
            List<AnnotationNode>[] grown = (List<AnnotationNode>[]) new List<?>[total];
            if (params != null) System.arraycopy(params, 0, grown, 0, Math.min(params.length, first));
            params = grown;
        }
        for (int i = first; i < first + count; i++) {
            AnnotationNode local = new AnnotationNode(LOCAL);
            local.values = new ArrayList<>(List.of("argsOnly", Boolean.TRUE));
            if (params[i] == null) params[i] = new ArrayList<>();
            params[i].add(local);
        }
        m.visibleParameterAnnotations = params;
        m.visibleAnnotableParameterCount = total;
    }

    private static boolean capturesLocals(MethodNode m) {
        for (List<AnnotationNode> list : java.util.Arrays.asList(m.visibleAnnotations, m.invisibleAnnotations)) {
            if (list == null) continue;
            for (AnnotationNode a : list) for (int i = 0; a.values != null && i + 1 < a.values.size(); i += 2) if ("locals".equals(a.values.get(i))) return true;
        }
        return false;
    }

    private static int count(Type[] args, String desc) {
        int c = 0;
        for (Type a : args) if (a.getDescriptor().equals(desc)) c++;
        return c;
    }

    private static boolean annotated(List<AnnotationNode> list) {
        if (list != null) for (AnnotationNode a : list) if (SHADOW.equals(a.desc)) return true;
        return false;
    }

    private static AbstractInsnNode prev(AbstractInsnNode in) {
        AbstractInsnNode p = in.getPrevious();
        while (p != null && p.getOpcode() < 0) p = p.getPrevious();
        return p;
    }
}
