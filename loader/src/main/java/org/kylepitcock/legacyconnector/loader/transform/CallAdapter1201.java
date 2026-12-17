package org.kylepitcock.legacyconnector.loader.transform;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * Reconnects a call whose exact signature the 1.21.1 side (Minecraft, NeoForge or an installed native library) no longer has to the method of the same
 * name that took its place, when the two differ only in ways that keep the meaning:
 * <ul>
 *   <li>a parameter or return type became a supertype or subtype (a cast where it narrows; a wrong object then fails as a ClassCastException);</li>
 *   <li>a value became an {@code Optional} or the layer's Forge {@code LazyOptional}, or the reverse (wrapped / unwrapped);</li>
 *   <li>a result or field became a holder of the value ({@code DeferredHolder}, any {@code Supplier}): its {@code get()} is read;</li>
 *   <li>a primitive widened ({@code int} to {@code long}, {@code float} to {@code double}, ...);</li>
 *   <li>the registry provider was added as a parameter (1.20.5: saving, loading, codecs);</li>
 *   <li>one parameter was dropped (1.20.2: a recipe's id), or the result became {@code void} where the old one answered the receiver (fluent builders).</li>
 * </ul>
 * Unlike a stand-in, the call keeps working. It is written where it stands: the arguments go to fresh locals and are loaded back converted, so the call keeps
 * the access the mod's own code had (protected methods, {@code super} calls) and no stack map frame changes (the inserted code has no branches). The
 * candidate is taken only when exactly one plan has the lowest cost; anything else stays a stand-in. A field the 1.21.1 side declares under the same name
 * with another type is read and written the same way ({@link #fieldConv}). Every version reaches 1.21.1 through this last step,
 * so the reconnection works for mods of every source version.
 */
final class CallAdapter1201 implements Opcodes {
    private CallAdapter1201() {
    }

    static final String LAZY = "legacyconnector/v1_20_1/net/minecraftforge/common/util/LazyOptional";
    static final String OPTIONAL = "java/util/Optional";
    static final String PROVIDER = "net/minecraft/core/HolderLookup$Provider";
    static final String SUPPLIER = "java/util/function/Supplier";
    static final String CONTEXT = Mc1201Tables.HELPER_PACKAGE + "MigrateContext";

    /** What the adapter needs to know about the 1.21.1 side. */
    interface Lookup {
        /** Descriptors of the methods called {@code name} that {@code owner} declares or inherits (constructors: declares), static ones marked by a leading '!'. */
        Collection<String> candidates(String owner, String name);

        /** True when a value of class {@code from} may be used where {@code to} is expected (null-safe; unknown classes answer false). */
        boolean assignable(String from, String to);
    }

    /** One argument of the new call: taken from old argument {@code from} (converted by {@code conv}), or the provider ({@code from} = -1). */
    record Arg(int from, Conv conv) {
    }

    /** A conversion between two types and its cost (0: none needed). */
    enum Conv {
        SAME(0), CAST(2), WRAP_OPTIONAL(1), UNWRAP_OPTIONAL(2), WRAP_LAZY(1), UNWRAP_LAZY(2), LAZY_FROM_OPTIONAL(2), OPTIONAL_FROM_LAZY(2),
        I2L(1), I2F(1), I2D(1), L2F(1), L2D(1), F2D(1), DISCARD(1), FLUENT(2), PROVIDER(1), NARROW(3), UNWRAP_SUPPLIER(2);

        final int cost;

        Conv(int cost) {
            this.cost = cost;
        }
    }

    /** A way to call {@code desc} for a call written against {@code oldDesc}. */
    record Plan(String desc, List<Arg> args, Conv ret, int cost, String change) {
    }

    /** The cheapest unique plan for the call, or null (none, or two equally cheap ones with different targets). */
    static Plan plan(MethodInsnNode call, Lookup lookup) {
        boolean wantStatic = call.getOpcode() == INVOKESTATIC;
        boolean ctor = call.name.equals("<init>");
        Plan best = null;
        boolean tie = false;
        for (String cand : lookup.candidates(call.owner, call.name)) {
            boolean isStatic = cand.startsWith("!");
            String d = isStatic ? cand.substring(1) : cand;
            if (isStatic != wantStatic || d.equals(call.desc)) continue;
            Plan p = plan(call.desc, d, ctor, !wantStatic && !ctor, call.owner, lookup);
            if (p == null) continue;
            if (best == null || p.cost < best.cost) {
                best = p;
                tie = false;
            } else if (p.cost == best.cost && !p.desc.equals(best.desc)) tie = true;
        }
        return tie ? null : best;
    }

    static Plan plan(String oldDesc, String newDesc, boolean ctor, boolean instance, String owner, Lookup lookup) {
        Type[] o = Type.getArgumentTypes(oldDesc), n = Type.getArgumentTypes(newDesc);
        Type oRet = Type.getReturnType(oldDesc), nRet = Type.getReturnType(newDesc);
        Conv ret = ctor ? Conv.SAME : retConv(nRet, oRet, instance, owner, lookup);
        if (ret == null) return null;
        Plan best = null;
        if (n.length == o.length) best = aligned(o, n, -1, -1, lookup);
        else if (n.length == o.length + 1) {
            for (int k = 0; k < n.length; k++) {
                if (!n[k].getDescriptor().equals("L" + PROVIDER + ";")) continue;
                Plan p = aligned(o, n, k, -1, lookup);
                if (p != null && (best == null || p.cost < best.cost)) best = p;
            }
        } else if (n.length == o.length - 1 && n.length > 0) { // a target that takes nothing at all would swallow everything the call said
            Plan only = null;
            int found = 0;
            for (int k = 0; k < o.length; k++) {
                Plan p = aligned(o, n, -1, k, lookup);
                if (p == null) continue;
                found++;
                if (only == null || p.cost < only.cost) only = p;
            }
            best = found == 1 ? only : null; // dropping is only taken when exactly one parameter can go
        }
        if (best == null) return null;
        int cost = best.cost + ret.cost;
        return new Plan(newDesc, best.args, ret, cost, best.change);
    }

    /** Pairs old and new arguments in order, with the provider inserted at {@code provider} or old argument {@code drop} left out. */
    private static Plan aligned(Type[] o, Type[] n, int provider, int drop, Lookup lookup) {
        List<Arg> args = new ArrayList<>();
        int cost = provider >= 0 ? Conv.PROVIDER.cost : drop >= 0 ? 3 : 0;
        int oi = 0;
        for (int ni = 0; ni < n.length; ni++) {
            if (ni == provider) {
                args.add(new Arg(-1, Conv.PROVIDER));
                continue;
            }
            if (oi == drop) oi++;
            Conv c = argConv(o[oi], n[ni], lookup);
            if (c == null) return null;
            args.add(new Arg(oi, c));
            cost += c.cost;
            oi++;
        }
        String change = provider >= 0 ? "provider added" : drop >= 0 ? "parameter " + (drop + 1) + " (" + o[drop].getClassName() + ") dropped" : "types converted";
        return new Plan(null, args, Conv.SAME, cost, change);
    }

    /** How a value of the old argument type becomes the new parameter type. */
    static Conv argConv(Type from, Type to, Lookup lookup) {
        if (from.equals(to)) return Conv.SAME;
        Conv p = primitive(from, to);
        if (p != null) return p;
        if (!ref(from) || !ref(to)) return null;
        String f = name(from), t = name(to);
        if (t.equals("java/lang/Object") || lookup.assignable(f, t)) return Conv.SAME;
        if (t.equals(OPTIONAL) && f.equals(LAZY)) return Conv.OPTIONAL_FROM_LAZY;
        if (t.equals(LAZY) && f.equals(OPTIONAL)) return Conv.LAZY_FROM_OPTIONAL;
        if (t.equals(OPTIONAL)) return Conv.WRAP_OPTIONAL;
        if (t.equals(LAZY)) return Conv.WRAP_LAZY;
        if (f.equals(OPTIONAL)) return Conv.UNWRAP_OPTIONAL;
        if (f.equals(LAZY)) return Conv.UNWRAP_LAZY;
        if (f.equals("java/lang/Object") || lookup.assignable(t, f)) return Conv.NARROW; // the new parameter is a subtype of what the mod passes
        return null;
    }

    /** How the new method's result becomes what the old call left on the stack. */
    static Conv retConv(Type from, Type to, boolean instance, String owner, Lookup lookup) {
        if (from.equals(to)) return Conv.SAME;
        if (to.getSort() == Type.VOID) return from.getSort() == Type.VOID ? Conv.SAME : Conv.DISCARD;
        if (from.getSort() == Type.VOID) {
            // a fluent method that no longer answers its receiver: the receiver is the result
            return instance && ref(to) && (name(to).equals(owner) || lookup.assignable(owner, name(to))) ? Conv.FLUENT : null;
        }
        Conv p = primitive(from, to);
        if (p != null) return p;
        if (!ref(from) || !ref(to)) return null;
        String f = name(from), t = name(to);
        if (t.equals("java/lang/Object") || lookup.assignable(f, t)) return Conv.SAME;
        if (t.equals(OPTIONAL) && f.equals(LAZY)) return Conv.OPTIONAL_FROM_LAZY;
        if (t.equals(LAZY) && f.equals(OPTIONAL)) return Conv.LAZY_FROM_OPTIONAL;
        if (t.equals(OPTIONAL)) return Conv.WRAP_OPTIONAL;
        if (t.equals(LAZY)) return Conv.WRAP_LAZY;
        if (f.equals(OPTIONAL)) return Conv.UNWRAP_OPTIONAL;
        if (f.equals(LAZY)) return Conv.UNWRAP_LAZY;
        if (lookup.assignable(t, f)) return Conv.CAST; // the new method answers a supertype: the old call's type is cast back
        // the value became a holder of it (a registry entry is a DeferredHolder in 1.21.1): the holder's get() is the old value
        if (!f.equals(SUPPLIER) && lookup.assignable(f, SUPPLIER)) return Conv.UNWRAP_SUPPLIER;
        return null;
    }

    private static Conv primitive(Type from, Type to) {
        int f = from.getSort(), t = to.getSort();
        if (f == Type.INT || f == Type.SHORT || f == Type.BYTE || f == Type.CHAR) {
            if (t == Type.LONG) return Conv.I2L;
            if (t == Type.FLOAT) return Conv.I2F;
            if (t == Type.DOUBLE) return Conv.I2D;
            if (t == Type.INT) return Conv.SAME;
        }
        if (f == Type.LONG && t == Type.FLOAT) return Conv.L2F;
        if (f == Type.LONG && t == Type.DOUBLE) return Conv.L2D;
        if (f == Type.FLOAT && t == Type.DOUBLE) return Conv.F2D;
        return null;
    }

    private static boolean ref(Type t) {
        return t.getSort() == Type.OBJECT || t.getSort() == Type.ARRAY;
    }

    private static String name(Type t) {
        return t.getSort() == Type.ARRAY ? t.getDescriptor() : t.getInternalName();
    }

    /**
     * Rewrites {@code call} in {@code m} to {@code plan}. The receiver (if any) stays on the stack; the old arguments are stored in fresh locals and loaded
     * back in the new order, converted.
     */
    static void apply(MethodNode m, MethodInsnNode call, Plan plan) {
        Type[] o = Type.getArgumentTypes(call.desc);
        Type[] n = Type.getArgumentTypes(plan.desc);
        Type oRet = Type.getReturnType(call.desc);
        int[] slot = new int[o.length];
        int next = m.maxLocals;
        for (int i = 0; i < o.length; i++) {
            slot[i] = next;
            next += o[i].getSize();
        }
        InsnList before = new InsnList();
        for (int i = o.length - 1; i >= 0; i--) before.add(new VarInsnNode(o[i].getOpcode(ISTORE), slot[i]));
        if (plan.ret == Conv.FLUENT) before.add(new InsnNode(DUP)); // the receiver, kept as the result
        for (int j = 0; j < n.length; j++) {
            Arg a = plan.args.get(j);
            if (a.from < 0) {
                before.add(new MethodInsnNode(INVOKESTATIC, CONTEXT, "provider", "()L" + PROVIDER + ";", false));
                continue;
            }
            before.add(new VarInsnNode(o[a.from].getOpcode(ILOAD), slot[a.from]));
            convert(before, a.conv, n[j]);
        }
        InsnList after = new InsnList();
        if (plan.ret == Conv.DISCARD) discard(after, Type.getReturnType(plan.desc));
        else convert(after, plan.ret, oRet);
        m.instructions.insertBefore(call, before);
        m.instructions.insert(call, after);
        call.desc = plan.desc;
        m.maxLocals = next;
        int width = 2;
        for (Type t : n) width += t.getSize();
        m.maxStack = Math.max(m.maxStack, 0) + width + 2;
    }

    private static void convert(InsnList out, Conv c, Type target) {
        switch (c) {
            case SAME, FLUENT, PROVIDER -> {
            }
            case CAST, NARROW -> out.add(new TypeInsnNode(CHECKCAST, target.getSort() == Type.ARRAY ? target.getDescriptor() : target.getInternalName()));
            case WRAP_OPTIONAL -> out.add(new MethodInsnNode(INVOKESTATIC, OPTIONAL, "ofNullable", "(Ljava/lang/Object;)Ljava/util/Optional;", false));
            case WRAP_LAZY -> out.add(new MethodInsnNode(INVOKESTATIC, LAZY, "ofNullable", "(Ljava/lang/Object;)L" + LAZY + ";", false));
            case UNWRAP_OPTIONAL -> {
                out.add(new InsnNode(ACONST_NULL));
                out.add(new MethodInsnNode(INVOKEVIRTUAL, OPTIONAL, "orElse", "(Ljava/lang/Object;)Ljava/lang/Object;", false));
                out.add(new TypeInsnNode(CHECKCAST, target.getSort() == Type.ARRAY ? target.getDescriptor() : target.getInternalName()));
            }
            case UNWRAP_LAZY -> {
                out.add(new InsnNode(ACONST_NULL));
                out.add(new MethodInsnNode(INVOKEVIRTUAL, LAZY, "orElse", "(Ljava/lang/Object;)Ljava/lang/Object;", false));
                out.add(new TypeInsnNode(CHECKCAST, target.getSort() == Type.ARRAY ? target.getDescriptor() : target.getInternalName()));
            }
            case LAZY_FROM_OPTIONAL -> {
                out.add(new InsnNode(ACONST_NULL));
                out.add(new MethodInsnNode(INVOKEVIRTUAL, OPTIONAL, "orElse", "(Ljava/lang/Object;)Ljava/lang/Object;", false));
                out.add(new MethodInsnNode(INVOKESTATIC, LAZY, "ofNullable", "(Ljava/lang/Object;)L" + LAZY + ";", false));
            }
            case UNWRAP_SUPPLIER -> {
                out.add(new MethodInsnNode(INVOKEINTERFACE, SUPPLIER, "get", "()Ljava/lang/Object;", true));
                out.add(new TypeInsnNode(CHECKCAST, target.getSort() == Type.ARRAY ? target.getDescriptor() : target.getInternalName()));
            }
            case OPTIONAL_FROM_LAZY -> out.add(new MethodInsnNode(INVOKEVIRTUAL, LAZY, "resolve", "()Ljava/util/Optional;", false));
            case I2L -> out.add(new InsnNode(Opcodes.I2L));
            case I2F -> out.add(new InsnNode(Opcodes.I2F));
            case I2D -> out.add(new InsnNode(Opcodes.I2D));
            case L2F -> out.add(new InsnNode(Opcodes.L2F));
            case L2D -> out.add(new InsnNode(Opcodes.L2D));
            case F2D -> out.add(new InsnNode(Opcodes.F2D));
            case DISCARD -> throw new IllegalStateException("a discarded result is handled by apply");
        }
    }

    /**
     * The conversion for a field the 1.21.1 side declares under the same name with another type: a read converts the new type to the old, a write the
     * old to the new. Null when the types do not convert (only casts, wraps, unwraps and widenings: a field has no provider or fluent form).
     */
    static Conv fieldConv(Type oldType, Type newType, boolean read, Lookup lookup) {
        Conv c = read ? retConv(newType, oldType, false, null, lookup) : argConv(oldType, newType, lookup);
        return c == null || c == Conv.DISCARD || c == Conv.FLUENT || c == Conv.PROVIDER ? null : c;
    }

    /** Rewrites a field instruction to the field's new type; the value is converted right after a read or right before a write. */
    static void applyField(MethodNode m, org.objectweb.asm.tree.FieldInsnNode fi, String newDesc, Conv c) {
        boolean read = fi.getOpcode() == GETFIELD || fi.getOpcode() == GETSTATIC;
        Type oldType = Type.getType(fi.desc), newType = Type.getType(newDesc);
        InsnList l = new InsnList();
        convert(l, c, read ? oldType : newType);
        if (read) m.instructions.insert(fi, l);
        else m.instructions.insertBefore(fi, l);
        fi.desc = newDesc;
        m.maxStack += 2;
    }

    /** {@link Conv#DISCARD} needs the size of what the new method answers; done here so {@link #convert} stays per value. */
    static void discard(InsnList out, Type newRet) {
        out.add(new InsnNode(newRet.getSize() == 2 ? POP2 : POP));
    }
}
