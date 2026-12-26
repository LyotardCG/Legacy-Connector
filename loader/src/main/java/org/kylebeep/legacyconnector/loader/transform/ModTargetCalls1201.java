package org.kylebeep.legacyconnector.loader.transform;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.kylebeep.legacyconnector.loader.shim.ClassInfo;
import org.kylebeep.legacyconnector.loader.shim.ShimIndex;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * Hooks of a mixin into a class of another translated mod, at a Minecraft or Forge call ({@code @At(INVOKE, target = ...)}). The class it targets was
 * translated too, and there the call may be a static helper of the layer by now ({@code DeferredRegister.register(name, supplier)} is
 * {@code ForgeApi1201.drRegister(register, name, supplier)}), so the hook found nothing: an add-on that renames an item its parent mod registers left
 * both with the same name. The target string is sent through the same rewrites as a call and names what they made of it. Mixins into Minecraft's own
 * classes are not touched (their calls are the game's), and neither are those into natively installed mods.
 *
 * <p>The helper takes the receiver as its first argument: a {@code @Redirect}, {@code @WrapOperation} or {@code @WrapWithCondition} handler takes the same
 * operands in both cases, a {@code @ModifyArg}'s index counts one more. {@code @ModifyArgs} and {@code @ModifyReceiver} are left as they are.
 */
final class ModTargetCalls1201 {
    private static final String INJECTION = "Lorg/spongepowered/asm/mixin/injection/";
    private static final String EXTRAS = "Lcom/llamalad7/mixinextras/injector/";
    private static final String AT = INJECTION + "At;";
    private static final String MODIFY_ARG = INJECTION + "ModifyArg;";
    /** Their handlers take the call's operands. */
    private static final Set<String> OPERANDS = Set.of(INJECTION + "Redirect;", EXTRAS + "wrapoperation/WrapOperation;", EXTRAS + "WrapWithCondition;",
            EXTRAS + "v2/WrapWithCondition;");
    /** Their handlers take the call's value, or nothing of it. */
    private static final Set<String> VALUE = Set.of(INJECTION + "Inject;", INJECTION + "ModifyVariable;", EXTRAS + "ModifyExpressionValue;");
    private static final Pattern TARGET = Pattern.compile("L([^;]+);([^(\\s]+)(\\(.*\\).+)");

    private ModTargetCalls1201() {}

    /** {@code peers}: the classes of the other translated jars of the set. Returns the number of hooks that follow their call. */
    static int apply(ClassNode node, Mc1201Hierarchy h, Predicate<String> peers, Mc1201Tables tables, Map<String, String> forgeCalls, ShimIndex shim, List<String> notes) {
        AnnotationNode mixin = Mixin1201.find(node.invisibleAnnotations, Mixin1201.MIXIN);
        if (mixin == null) mixin = Mixin1201.find(node.visibleAnnotations, Mixin1201.MIXIN);
        if (mixin == null) return 0;
        List<String> targets = Mixin1201.targets(mixin);
        if (targets.isEmpty()) return 0;
        for (String t : targets) if (h.isMinecraft(t) || !h.isMod(t) && !peers.test(t)) return 0;
        int n = 0;
        for (MethodNode m : node.methods) {
            for (List<AnnotationNode> list : Arrays.asList(m.visibleAnnotations, m.invisibleAnnotations)) {
                if (list == null) continue;
                for (AnnotationNode a : list) {
                    boolean arg = MODIFY_ARG.equals(a.desc), operands = OPERANDS.contains(a.desc);
                    if (!arg && !operands && !VALUE.contains(a.desc)) continue;
                    List<AnnotationNode> ats = new ArrayList<>();
                    ats(value(a, "at"), ats);
                    // an @Inject may name several places, each its own call
                    List<MethodInsnNode> now = new ArrayList<>();
                    for (AnnotationNode at : ats) now.add(moved(at, m, operands, h, tables, forgeCalls, shim));
                    if (arg && now.size() == 1 && now.get(0) != null) {
                        if (!shiftIndex(a, m, (String) value(ats.get(0), "target"), now.get(0).desc)) continue;
                    }
                    for (int i = 0; i < ats.size(); i++) n += retarget(node, m, ats.get(i), now.get(i), notes);
                    // the bounds of a slice are only places
                    List<AnnotationNode> bounds = new ArrayList<>();
                    ats(value(a, "slice"), bounds);
                    for (AnnotationNode at : bounds) n += retarget(node, m, at, moved(at, m, false, h, tables, forgeCalls, shim), notes);
                }
            }
        }
        return n;
    }

    private static int retarget(ClassNode node, MethodNode m, AnnotationNode at, MethodInsnNode now, List<String> notes) {
        if (now == null) return 0;
        String was = (String) value(at, "target");
        String target = "L" + now.owner + ";" + now.name + now.desc;
        at.values.set(at.values.indexOf("target") + 1, target);
        notes.add("Mixin " + node.name + "." + m.name + ": the call " + was + " of a translated mod is the layer's " + target);
        return 1;
    }

    /** What the passes make of the call an {@code @At} names, or null when it stays, or when the hook's handler would not fit it. */
    private static MethodInsnNode moved(AnnotationNode at, MethodNode handler, boolean operands, Mc1201Hierarchy h, Mc1201Tables tables,
            Map<String, String> forgeCalls, ShimIndex shim) {
        if (!(value(at, "value") instanceof String point) || !point.startsWith("INVOKE") || !(value(at, "target") instanceof String target)) return null;
        Matcher t = TARGET.matcher(target);
        if (!t.matches() || t.group(2).startsWith("<")) return null;
        String owner = t.group(1), name = t.group(2), desc = t.group(3);
        Type[] args = Type.getArgumentTypes(desc);
        String withReceiver = "(L" + owner + ";" + desc.substring(1);
        boolean instanceHandler = false, staticHandler = false;
        if (operands) {
            // the handler says whether the old call had a receiver; it fits only a helper that takes exactly these operands
            Type[] ha = Type.getArgumentTypes(handler.desc);
            instanceHandler = startsWith(ha, Type.getArgumentTypes(withReceiver));
            staticHandler = !instanceHandler && startsWith(ha, args);
            if (!instanceHandler && !staticHandler) return null;
        }
        MethodInsnNode instance = staticHandler ? null : rewritten(Opcodes.INVOKEVIRTUAL, owner, name, desc, h, tables, forgeCalls);
        MethodInsnNode statics = instanceHandler ? null : rewritten(Opcodes.INVOKESTATIC, owner, name, desc, h, tables, forgeCalls);
        // the string does not say which kind of call it is: the helper that exists decides, an instance call where the index does not know the helper's class
        MethodInsnNode now = exists(instance, shim) != Boolean.FALSE ? instance : null;
        if (now == null || exists(instance, shim) == null && exists(statics, shim) == Boolean.TRUE) now = exists(statics, shim) != Boolean.FALSE && statics != null ? statics : now;
        if (now == null || !Type.getReturnType(now.desc).equals(Type.getReturnType(desc))) return null;
        if (operands && !now.desc.equals(now == instance ? withReceiver : desc)) return null;
        return now;
    }

    private static boolean startsWith(Type[] all, Type[] first) {
        return all.length >= first.length && Arrays.equals(Arrays.copyOf(all, first.length), first);
    }

    private static Boolean exists(MethodInsnNode helper, ShimIndex shim) {
        ClassInfo c = helper == null || shim == null ? null : shim.get(helper.owner);
        return c == null ? null : (Boolean) c.hasMethod(helper.name, helper.desc);
    }

    /** The static helper a lone call becomes in the class of a translated mod, or null. */
    private static MethodInsnNode rewritten(int opcode, String owner, String name, String desc, Mc1201Hierarchy h, Mc1201Tables tables, Map<String, String> forgeCalls) {
        ClassNode c = new ClassNode();
        c.version = Opcodes.V17;
        c.name = "legacyconnector/ModTargetCall";
        c.superName = "java/lang/Object";
        MethodNode m = new MethodNode(Opcodes.ACC_STATIC, "call", "()V", null, null);
        MethodInsnNode call = new MethodInsnNode(opcode, owner, name, desc, false);
        m.instructions.add(call);
        c.methods.add(m);
        if (!Mc1201Migration.redirect(m, call, h, tables)) ForgeApiRewrites1201.apply(c, forgeCalls, null, null, h);
        MethodInsnNode now = null;
        for (AbstractInsnNode in : m.instructions) {
            if (!(in instanceof MethodInsnNode i)) continue;
            if (now != null) return null; // more than one call: no single place to hook
            now = i;
        }
        return now == null || now.getOpcode() != Opcodes.INVOKESTATIC || now.owner.equals(owner) && now.name.equals(name) && now.desc.equals(desc) ? null : now;
    }

    /** A {@code @ModifyArg} of the old call: its argument stands one place further in a helper that takes the receiver first. False when it cannot be named. */
    private static boolean shiftIndex(AnnotationNode a, MethodNode handler, String was, String now) {
        Type[] ha = Type.getArgumentTypes(handler.desc);
        Type[] before = Type.getArgumentTypes(was.substring(was.indexOf('('))), after = Type.getArgumentTypes(now);
        if (ha.length != 1 || after.length < before.length || after.length > before.length + 1) return false;
        int by = after.length - before.length;
        int index = value(a, "index") instanceof Integer i ? i : -1;
        if (index < 0) {
            for (int i = 0; i < before.length; i++) {
                if (!before[i].equals(ha[0])) continue;
                if (index >= 0) return false; // Mixin refuses an ambiguous argument
                index = i;
            }
        }
        if (index < 0 || index >= before.length || !after[index + by].equals(ha[0])) return false;
        int at = a.values.indexOf("index");
        if (at >= 0) a.values.set(at + 1, index + by);
        else a.values.addAll(List.of("index", index + by));
        return true;
    }

    /** The {@code @At} annotations in a value of an injector: one, a list, or those of its slices. */
    private static void ats(Object value, List<AnnotationNode> out) {
        if (value instanceof List<?> l) for (Object o : l) ats(o, out);
        else if (value instanceof AnnotationNode a) {
            if (AT.equals(a.desc)) out.add(a);
            else if (a.values != null) for (int i = 1; i < a.values.size(); i += 2) ats(a.values.get(i), out);
        }
    }

    private static Object value(AnnotationNode a, String key) {
        if (a.values != null) for (int i = 0; i + 1 < a.values.size(); i += 2) if (key.equals(a.values.get(i))) return a.values.get(i + 1);
        return null;
    }
}
