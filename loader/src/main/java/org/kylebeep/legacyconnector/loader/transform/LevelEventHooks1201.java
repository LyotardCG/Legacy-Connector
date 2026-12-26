package org.kylebeep.legacyconnector.loader.transform;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.objectweb.asm.Handle;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.InvokeDynamicInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * A mod's hooks of the game's {@code levelEvent} see the event's number and data as the mod's version had them (runtime {@code LevelEvents1201}): a stopped
 * record is 1010 without a disc up to 1.19.2, a door of an older mod has its own number. The handler keeps its shape and starts with the translation, so
 * captured locals, several targets and sugar stay as they are; what a {@code @WrapMethod} hands on becomes the game's again. That goes for the target's
 * parameters an {@code @Inject} or {@code @WrapMethod} of {@code levelEvent} takes, for those a {@code @Redirect}, {@code @WrapOperation},
 * {@code @WrapWithCondition} or {@code @ModifyExpressionValue} in it captures behind its own values, and for an int {@code @Local} of any of them, which counts by
 * its ordinal or index. A local this cannot place (a {@code LocalIntRef}, which writes through to the game's variable, a local by name, or one of a
 * handler that also hooks other methods) keeps the game's value, as do the other injectors ({@code @ModifyVariable}, {@code @ModifyArg}, ...); the report says so.
 *
 * <p>A {@code @Redirect}, {@code @WrapOperation} or {@code @WrapWithCondition} of a {@code levelEvent} call or event packet, wherever it is made, gets the
 * mod's numbers when the handler makes an event itself, directly, in a lambda or in another method of the mixin: that one is translated for the game, and
 * the game's number would be translated a second time. One that makes none sees the numbers as they are sent. A {@code @ModifyArg} or {@code @ModifyArgs} of
 * such a call is not translated either; the report says so.
 */
final class LevelEventHooks1201 {
    private static final Set<String> TARGETS = Set.of(LevelEvents1201Pass.RENDERER, "net/minecraft/server/level/ServerLevel", "net/minecraft/client/multiplayer/ClientLevel");
    private static final String INJECT = "Lorg/spongepowered/asm/mixin/injection/Inject;", WRAP = "Lcom/llamalad7/mixinextras/injector/wrapmethod/WrapMethod;";
    private static final String REDIRECT = "Lorg/spongepowered/asm/mixin/injection/Redirect;", WRAP_OPERATION = "Lcom/llamalad7/mixinextras/injector/wrapoperation/WrapOperation;";
    private static final String MODIFY_VALUE = "Lcom/llamalad7/mixinextras/injector/ModifyExpressionValue;";
    private static final Set<String> CONDITIONS = Set.of("Lcom/llamalad7/mixinextras/injector/WrapWithCondition;", "Lcom/llamalad7/mixinextras/injector/v2/WrapWithCondition;");
    private static final Set<String> MODIFY_ARG = Set.of("Lorg/spongepowered/asm/mixin/injection/ModifyArg;", "Lorg/spongepowered/asm/mixin/injection/ModifyArgs;");
    private static final String LOCAL = "Lcom/llamalad7/mixinextras/sugar/Local;", OPERATION = "Lcom/llamalad7/mixinextras/injector/wrapoperation/Operation;";
    private static final String INT_REF = "Lcom/llamalad7/mixinextras/sugar/ref/LocalIntRef;";
    private static final String WRAPS = "org/kylebeep/legacyconnector/v1_20_1/migrate/MethodWraps1201";

    private LevelEventHooks1201() {}

    /** After the selectors and targets are 1.21.1's. Answers how many handlers changed. */
    static int apply(ClassNode node, int era, List<String> notes) {
        AnnotationNode mixin = Mixin1201.find(node.invisibleAnnotations, Mixin1201.MIXIN);
        if (mixin == null) mixin = Mixin1201.find(node.visibleAnnotations, Mixin1201.MIXIN);
        if (mixin == null) return 0;
        List<String> into = Mixin1201.targets(mixin);
        boolean levels = into.stream().anyMatch(TARGETS::contains);
        // the variable of the event's number: the levels' method has the player before it, the renderer's has not; unknown for a mixin into both
        int number = into.stream().noneMatch(LevelEvents1201Pass.RENDERER::equals) ? 2 : into.size() == 1 ? 1 : -1;
        Set<String> senders = null;
        int n = 0;
        for (MethodNode m : node.methods) {
            if (m.instructions == null || m.instructions.size() == 0) continue;
            for (AnnotationNode a : LevelEvents1201Pass.annotations(m)) {
                boolean replaces = replacesCall(a);
                if (!replaces && !a.desc.contains("/mixin/injection/") && !a.desc.contains("/mixinextras/injector/")) continue;
                Type[] args = Type.getArgumentTypes(m.desc);
                int[] slots = new int[args.length];
                int slot = (m.access & Opcodes.ACC_STATIC) != 0 ? 0 : 1;
                for (int i = 0; i < args.length; i++) {
                    slots[i] = slot;
                    slot += args[i].getSize();
                }
                boolean changed = levels && HandlerArgs.selectorNames(a).contains("levelEvent") && parameters(node, m, a, args, slots, number, era, notes);
                int event = replaces ? eventAt(args, 0, 2) : -1;
                if (event >= 0) {
                    if (senders == null) senders = senders(node);
                    int kind = eventTarget(m, a);
                    if (senders.contains(m.name + m.desc) && kind > 0) {
                        LevelEvents1201Pass.toMod(m, slots[event], slots[event + 2], false, era);
                        for (int i = event + 3; a.desc.equals(WRAP_OPERATION) && i < args.length; i++)
                            if (args[i].getDescriptor().equals(OPERATION)) operation(m, slots[i], "levelEventCall", event, era);
                        changed = true;
                    } else if (kind == -2) {
                        if (senders.contains(m.name + m.desc))
                            notes.add("Mixin " + node.name + "." + m.name + ": the call it stands in for is not named; if that is a level event, its number is translated twice");
                    } else if (kind != 0) {
                        notes.add("Mixin " + node.name + "." + m.name + ": sees the number and data of the level event it wraps as 1.21.1 sends them"
                                + (kind < 0 ? " (it wraps other calls too)" : ""));
                    }
                }
                if (!replaces && MODIFY_ARG.contains(a.desc) && callTargets(m, a).stream().anyMatch(LevelEventHooks1201::isEvent))
                    notes.add("Mixin " + node.name + "." + m.name + ": the number or data it gives a level event call is 1.21.1's (the argument it changes is not translated)");
                if (changed) {
                    notes.add("Mixin " + node.name + "." + m.name + ": level events have the numbers of the mod's version there");
                    n++;
                }
                break;   // a method has one injector
            }
        }
        return n;
    }

    /** The parameters of {@code levelEvent} a handler takes, by capture and by {@code @Local}; answers whether one is the mod's now. */
    private static boolean parameters(ClassNode node, MethodNode m, AnnotationNode a, Type[] args, int[] slots, int number, int era, List<String> notes) {
        String name = "Mixin " + node.name + "." + m.name + ": ";
        boolean wrap = a.desc.equals(WRAP);
        int from = wrap || a.desc.equals(INJECT) ? 0 : replacesCall(a) ? callValues(m, a, args) : a.desc.equals(MODIFY_VALUE) ? 1 : -1;
        if (from < 0) {
            if (Arrays.stream(args).anyMatch(t -> t.getSort() == Type.INT || t.getDescriptor().equals(INT_REF)))
                notes.add(name + "a number it takes from levelEvent keeps 1.21.1's value where it is the event's number or data");
            return false;
        }
        List<Integer> types = new ArrayList<>(), datas = new ArrayList<>();
        // the player before the number, and the receiver of a replaced call, may stand in between
        int captured = eventAt(args, from, replacesCall(a) ? from + 2 : from + 1);
        if (captured >= 0 && local(m, captured) == null) {
            types.add(slots[captured]);
            datas.add(slots[captured + 2]);
        }
        // an argument taken by itself: @Local(ordinal = 0), or the index of its variable, is the number, ordinal 1 the data
        boolean alone = HandlerArgs.selectorNames(a).stream().allMatch("levelEvent"::equals), raw = false;
        for (int i = 0; i < args.length; i++) {
            AnnotationNode local = local(m, i);
            if (local == null || args[i].getSort() != Type.INT && !args[i].getDescriptor().equals(INT_REF)) continue;
            int argument = alone ? argument(local, number) : -1;
            if (args[i].getSort() != Type.INT && argument != 2) argument = -1;
            if (argument == 0) types.add(slots[i]);
            else if (argument == 1) datas.add(slots[i]);
            else if (argument < 0) raw = true;
        }
        if (raw) notes.add(name + "a local number it takes from levelEvent keeps 1.21.1's value where it is the event's number or data");
        if (types.isEmpty()) {
            if (!datas.isEmpty()) notes.add(name + "sees the data of a level event as 1.21.1 sends it (it does not take the event's number)");
            return false;
        }
        // each data asks the game's number, so the numbers change last
        InsnList l = new InsnList();
        for (int data : datas) {
            l.add(new InsnNode(Opcodes.ACONST_NULL));
            l.add(new VarInsnNode(Opcodes.ILOAD, types.get(0)));
            l.add(new VarInsnNode(Opcodes.ILOAD, data));
            l.add(LevelEvents1201Pass.flag(era));
            l.add(new MethodInsnNode(Opcodes.INVOKESTATIC, LevelEvents1201Pass.HELPER, "modData", "(Lnet/minecraft/world/level/LevelAccessor;III)I", false));
            l.add(new VarInsnNode(Opcodes.ISTORE, data));
        }
        for (int type : types) {
            l.add(new VarInsnNode(Opcodes.ILOAD, type));
            l.add(LevelEvents1201Pass.flag(era));
            l.add(new MethodInsnNode(Opcodes.INVOKESTATIC, LevelEvents1201Pass.HELPER, "modType", "(II)I", false));
            l.add(new VarInsnNode(Opcodes.ISTORE, type));
        }
        m.instructions.insert(l);
        m.maxStack = Math.max(m.maxStack, 4);
        for (int i = 0; wrap && i < args.length; i++) if (args[i].getDescriptor().equals(OPERATION)) operation(m, slots[i], "levelEvent", -1, era);
        return true;
    }

    /** The operation a handler was given translates for the game what the handler calls it with. */
    private static void operation(MethodNode m, int slot, String helper, int event, int era) {
        InsnList l = new InsnList();
        l.add(new VarInsnNode(Opcodes.ALOAD, slot));
        if (event >= 0) l.add(LevelEvents1201Pass.flag(event));
        l.add(LevelEvents1201Pass.flag(era));
        l.add(new MethodInsnNode(Opcodes.INVOKESTATIC, WRAPS, helper, "(" + OPERATION + (event >= 0 ? "II)" : "I)") + OPERATION, false));
        l.add(new VarInsnNode(Opcodes.ASTORE, slot));
        m.instructions.insert(l);
        m.maxStack = Math.max(m.maxStack, 3);
    }

    /** Where number, position and data stand among the parameters {@code from} to {@code to}, or -1. */
    private static int eventAt(Type[] args, int from, int to) {
        for (int i = from; i <= to && i + 2 < args.length; i++)
            if (args[i].getSort() == Type.INT && args[i + 1].getDescriptor().equals(LevelEvents1201Pass.POS) && args[i + 2].getSort() == Type.INT) return i;
        return -1;
    }

    private static boolean replacesCall(AnnotationNode a) {
        return a.desc.equals(REDIRECT) || a.desc.equals(WRAP_OPERATION) || CONDITIONS.contains(a.desc);
    }

    /**
     * The calls the injector's {@code @At}s name: their {@code target}, for {@code NEW} also the {@code class} among the {@code args} (read first there), for
     * an expression the {@code levelEvent} its {@code @Definition}s name (a handler of that shape stands in for no other call of them). Empty when none is said.
     */
    private static List<String> callTargets(MethodNode m, AnnotationNode a) {
        List<String> out = new ArrayList<>();
        for (int i = 0; a.values != null && i + 1 < a.values.size(); i += 2) {
            if (!"at".equals(a.values.get(i))) continue;
            Object at = a.values.get(i + 1);
            for (Object one : at instanceof List<?> list ? list : List.of(at)) {
                AnnotationNode node = one instanceof AnnotationNode n ? n : new AnnotationNode("");
                String target = value(node, "target") instanceof String s ? s : "", point = String.valueOf(value(node, "value"));
                if (value(node, "args") instanceof List<?> args && point.equals("NEW")) for (String key : new String[] {"target=", "class="})
                    for (Object arg : args) if (String.valueOf(arg).startsWith(key)) target = String.valueOf(arg).substring(key.length());
                if (point.equals("MIXINEXTRAS:EXPRESSION")) {
                    List<String> named = definitions(m);
                    target = named.stream().filter(LevelEventHooks1201::isEvent).findFirst().orElse(named.isEmpty() ? "" : named.get(0));
                }
                out.add(target);
            }
        }
        return out;
    }

    private static Object value(AnnotationNode a, String name) {
        for (int i = 0; a.values != null && i + 1 < a.values.size(); i += 2) if (name.equals(a.values.get(i))) return a.values.get(i + 1);
        return null;
    }

    /** The methods named by the {@code @Definition}s beside an expression. */
    private static List<String> definitions(MethodNode m) {
        List<String> out = new ArrayList<>();
        for (AnnotationNode a : LevelEvents1201Pass.annotations(m)) {
            if (!a.desc.startsWith("Lcom/llamalad7/mixinextras/expression/Definition")) continue;
            List<?> all = a.desc.endsWith("Definitions;") && value(a, "value") instanceof List<?> list ? list : List.of(a);
            for (Object one : all) if (one instanceof AnnotationNode d && value(d, "method") instanceof List<?> methods) for (Object method : methods) out.add(String.valueOf(method));
        }
        return out;
    }

    /** What a handler stands in for: 1 level events alone, 0 none, -1 some and other calls, -2 a call that is not named. */
    private static int eventTarget(MethodNode m, AnnotationNode a) {
        List<String> targets = callTargets(m, a);
        long events = targets.stream().filter(LevelEventHooks1201::isEvent).count();
        return targets.contains("") ? -2 : events == 0 ? 0 : events == targets.size() ? 1 : -1;
    }

    /** {@code [Lowner;]levelEvent[(desc)]}, {@code owner.levelEvent[(desc)]}, or the packet's constructor in any of the spellings Mixin takes. */
    private static boolean isEvent(String target) {
        String t = target.replace('.', '/').replace(" ", "");
        int paren = t.indexOf('(');
        String head = paren >= 0 ? t.substring(0, paren) : t, name = head.substring(Math.max(head.indexOf(';'), head.lastIndexOf('/')) + 1);
        if (name.equals("levelEvent") || name.equals("globalLevelEvent")) return true;
        if (head.isEmpty()) return t.endsWith(")L" + LevelEvents1201Pass.PACKET + ";");
        if (name.equals("<init>")) head = head.substring(0, head.length() - name.length()); // Lowner;<init> or, dotted, owner.<init>
        if (head.endsWith("/")) head = head.substring(0, head.length() - 1);
        return head.equals(LevelEvents1201Pass.PACKET) || head.equals("L" + LevelEvents1201Pass.PACKET + ";");
    }

    /** How many parameters of the handler are the replaced call's own (a receiver not counted) and its operation; -1 when the target does not say. */
    private static int callValues(MethodNode m, AnnotationNode a, Type[] args) {
        int most = -1;
        for (String target : callTargets(m, a)) {
            int paren = target.indexOf('('), end = target.indexOf(')');
            if (paren < 0 || end < paren) return -1;
            int values = Type.getArgumentTypes(target.substring(paren, end + 1) + "V").length;
            if (most >= 0 && most != values) return -1;
            most = values;
        }
        if (most < 0 || !a.desc.equals(WRAP_OPERATION)) return most;
        for (int i = most; i < args.length; i++) if (args[i].getDescriptor().equals(OPERATION)) return i + 1;
        return -1;
    }

    /** The methods of the mixin that make a level event for the game, by themselves, in a lambda or by calling another of them. */
    private static Set<String> senders(ClassNode node) {
        Set<String> out = new HashSet<>();
        for (int before = -1; before != out.size(); ) {
            before = out.size();
            for (MethodNode m : node.methods) {
                if (m.instructions == null || out.contains(m.name + m.desc)) continue;
                for (AbstractInsnNode in : m.instructions) {
                    boolean sends = in instanceof MethodInsnNode call && (call.owner.equals(LevelEvents1201Pass.HELPER) && call.name.equals("gameType")
                            || call.owner.equals(node.name) && out.contains(call.name + call.desc));
                    if (in instanceof InvokeDynamicInsnNode lambda) for (Object o : lambda.bsmArgs) sends |= o instanceof Handle h && h.getOwner().equals(node.name) && out.contains(h.getName() + h.getDesc());
                    if (!sends) continue;
                    out.add(m.name + m.desc);
                    break;
                }
            }
        }
        return out;
    }

    private static AnnotationNode local(MethodNode m, int i) {
        for (List<AnnotationNode>[] of : Arrays.asList(m.visibleParameterAnnotations, m.invisibleParameterAnnotations))
            if (of != null && i < of.length && of[i] != null) for (AnnotationNode a : of[i]) if (a.desc.equals(LOCAL)) return a;
        return null;
    }

    /**
     * What an int {@code @Local} of {@code levelEvent} is: 0 the event's number, 1 its data (the method's first two ints, whether only arguments count or
     * all variables), 2 a variable of the body, -1 not known. {@code number}: the variable of the number, -1 when not known.
     */
    private static int argument(AnnotationNode a, int number) {
        for (int i = 0; a.values != null && i + 1 < a.values.size(); i += 2) {
            if (!(a.values.get(i + 1) instanceof Integer v) || v < 0) continue;
            if ("ordinal".equals(a.values.get(i))) return Math.min(v, 2);
            if ("index".equals(a.values.get(i))) return number < 0 ? -1 : v == number ? 0 : v == number + 2 ? 1 : 2;
        }
        return -1;
    }
}
