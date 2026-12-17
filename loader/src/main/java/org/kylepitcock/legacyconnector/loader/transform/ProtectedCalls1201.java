package org.kylepitcock.legacyconnector.loader.transform;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Set;
import java.util.zip.GZIPInputStream;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FrameNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * 1.21.1 made a large part of {@code BlockBehaviour}, {@code Item}, {@code Entity}, ... protected that 1.20.1 had public ({@code state.getBlock().onRemove(...)},
 * {@code neighborChanged}, {@code onProjectileHit}, ...). A mod class that calls such a method on an object that is not its own class (or a subclass of it) fails
 * verification ("Bad access to protected data"). The call goes through {@code ProtectedAccess1201.invoke}, which reaches the method by reflection (the
 * receiver and the dispatch are the same). {@code new Target(...)} of a constructor 1.21.1 made protected goes through {@code ProtectedAccess1201.construct}
 * ({@link #rewriteProtectedConstructors}). The table of protected methods ({@code mc-protected.tsv.gz}) is made by {@code tools/dev/gen_protected_members_1201.py}.
 */
final class ProtectedCalls1201 {
    private ProtectedCalls1201() {}

    private static final String HELPER = "org/kylepitcock/legacyconnector/v1_20_1/migrate/ProtectedAccess1201";
    private static volatile Set<String> protectedMethods;
    /** Classes with at least one protected constructor (the table lists a constructor under the class's simple name, as javap prints it). */
    private static volatile Set<String> protectedConstructorOwners;

    private static Set<String> table() {
        Set<String> t = protectedMethods;
        if (t != null) return t;
        synchronized (ProtectedCalls1201.class) {
            if (protectedMethods != null) return protectedMethods;
            Set<String> set = new HashSet<>(8192);
            Set<String> ctorOwners = new HashSet<>();
            try (InputStream raw = ForwardStage.D_1201.open("mc-protected.tsv.gz")) {
                if (raw != null) {
                    BufferedReader r = new BufferedReader(new InputStreamReader(new GZIPInputStream(raw), StandardCharsets.UTF_8));
                    for (String l = r.readLine(); l != null; l = r.readLine()) {
                        if (l.isEmpty() || l.charAt(0) == '#') continue;
                        set.add(l);
                        int tab = l.indexOf('\t');
                        int paren = l.indexOf('(', tab + 1);
                        if (tab > 0 && paren > tab && l.substring(tab + 1, paren).equals(constructorName(l.substring(0, tab)))) ctorOwners.add(l.substring(0, tab));
                    }
                }
            } catch (IOException e) {
                // no table: nothing is rewritten
            }
            protectedConstructorOwners = ctorOwners;
            protectedMethods = set;
            return set;
        }
    }

    /** The name the table gives a constructor of {@code owner}: its simple name (javap's; the part after the last {@code $} for a nested class). */
    private static String constructorName(String owner) {
        String simple = owner.substring(owner.lastIndexOf('/') + 1);
        return simple.substring(simple.lastIndexOf('$') + 1);
    }

    /** Whether 1.21.1 declares the constructor {@code owner.<init>desc} protected. */
    static boolean isProtectedConstructor(String owner, String desc) {
        Set<String> t = table();
        if (!protectedConstructorOwners.contains(owner)) return false;
        return t.contains(owner + "\t" + constructorName(owner) + desc) || t.contains(owner + "\t<init>" + desc);
    }

    /** @return the number of calls rewritten in {@code node} */
    static int apply(ClassNode node, Mc1201Hierarchy h) {
        int count = 0;
        for (MethodNode m : node.methods) {
            if (m.instructions == null || m.instructions.size() == 0) continue;
            for (AbstractInsnNode in : m.instructions.toArray()) {
                if (!(in instanceof MethodInsnNode call) || call.getOpcode() != Opcodes.INVOKEVIRTUAL || call.owner.startsWith("[")) continue;
                String declaring = protectedDeclarer(call, h);
                if (declaring == null) continue;
                // legal protected access: the caller extends the declaring class and the receiver is the caller or one of its subclasses
                if (h.isSubclassOf(node.name, declaring) && (call.owner.equals(node.name) || h.isSubclassOf(call.owner, node.name))) continue;
                rewrite(m, call, declaring);
                count++;
            }
            count += rewriteProtectedConstructors(node.name, m);
        }
        return count;
    }

    /**
     * {@code new Target(args)} of a Minecraft constructor 1.21.1 declares protected ({@code LegacySinglePoolElement}, {@code SinglePoolElement},
     * {@code FeaturePoolElement}, ... gained a parameter and are protected; a mod reached the old one through a constructor {@code @Invoker}, which the loader
     * turns into a plain {@code new}, see {@code Mixin1201.standInInPlaceConstructorInvoker}): a class outside the target's package may not create it (the JVM's
     * IllegalAccessError, even from a subclass). The NEW and its DUP go, the constructor call becomes
     * {@code (Target) ProtectedAccess1201.construct(Target.class, desc, new Object[] {args})}: the same vanilla class (its codec and type stay), built
     * through the constructor the call named. A super constructor call ({@code super(...)} of a subclass, legal) has no NEW and is left alone.
     *
     * @return the number of constructor calls rewritten in {@code m}
     */
    static int rewriteProtectedConstructors(String caller, MethodNode m) {
        if (m.instructions == null || m.instructions.size() == 0) return 0;
        int count = 0;
        AbstractInsnNode[] insns = m.instructions.toArray();
        for (int i = 0; i < insns.length; i++) {
            if (!(insns[i] instanceof TypeInsnNode nw) || nw.getOpcode() != Opcodes.NEW || !nw.desc.startsWith("net/minecraft/")) continue;
            if (samePackage(caller, nw.desc)) continue;
            table();
            if (!protectedConstructorOwners.contains(nw.desc)) continue;
            AbstractInsnNode dup = next(nw);
            if (dup == null || dup.getOpcode() != Opcodes.DUP) continue;
            MethodInsnNode init = matchingInit(insns, i);
            if (init == null || !init.owner.equals(nw.desc) || !isProtectedConstructor(nw.desc, init.desc)) continue;
            if (frameBetween(nw, init)) continue;   // the stack map names the uninitialized object: leave such a site as it was
            rewriteConstructor(m, nw, dup, init);
            count++;
        }
        return count;
    }

    private static boolean samePackage(String a, String b) {
        int ia = a.lastIndexOf('/');
        int ib = b.lastIndexOf('/');
        return ia == ib && (ia < 0 || a.regionMatches(0, b, 0, ia));
    }

    /** The next real instruction (labels, line numbers and frames skipped). */
    private static AbstractInsnNode next(AbstractInsnNode in) {
        AbstractInsnNode n = in.getNext();
        while (n != null && n.getOpcode() < 0) n = n.getNext();
        return n;
    }

    /** The {@code INVOKESPECIAL <init>} that initializes the object the NEW at {@code from} made: nested NEWs in the arguments are matched first. */
    private static MethodInsnNode matchingInit(AbstractInsnNode[] insns, int from) {
        int depth = 0;
        for (int j = from + 1; j < insns.length; j++) {
            AbstractInsnNode in = insns[j];
            if (in.getOpcode() == Opcodes.NEW) depth++;
            else if (in instanceof MethodInsnNode mi && mi.getOpcode() == Opcodes.INVOKESPECIAL && mi.name.equals("<init>")) {
                if (depth == 0) return mi;
                depth--;
            }
        }
        return null;
    }

    private static boolean frameBetween(AbstractInsnNode from, AbstractInsnNode to) {
        for (AbstractInsnNode n = from.getNext(); n != null && n != to; n = n.getNext()) if (n instanceof FrameNode) return true;
        return false;
    }

    private static void rewriteConstructor(MethodNode m, TypeInsnNode nw, AbstractInsnNode dup, MethodInsnNode init) {
        Type[] args = Type.getArgumentTypes(init.desc);
        int[] slot = new int[args.length];
        int next = m.maxLocals;
        for (int i = 0; i < args.length; i++) {
            slot[i] = next;
            next += args[i].getSize();
        }
        m.maxLocals = next;
        InsnList il = new InsnList();
        for (int i = args.length - 1; i >= 0; i--) il.add(new VarInsnNode(args[i].getOpcode(Opcodes.ISTORE), slot[i]));
        il.add(new LdcInsnNode(Type.getObjectType(init.owner)));
        il.add(new LdcInsnNode(init.desc));
        il.add(new LdcInsnNode(args.length));
        il.add(new TypeInsnNode(Opcodes.ANEWARRAY, "java/lang/Object"));
        for (int i = 0; i < args.length; i++) {
            il.add(new InsnNode(Opcodes.DUP));
            il.add(new LdcInsnNode(i));
            il.add(new VarInsnNode(args[i].getOpcode(Opcodes.ILOAD), slot[i]));
            box(il, args[i]);
            il.add(new InsnNode(Opcodes.AASTORE));
        }
        il.add(new MethodInsnNode(Opcodes.INVOKESTATIC, HELPER, "construct", "(Ljava/lang/Class;Ljava/lang/String;[Ljava/lang/Object;)Ljava/lang/Object;", false));
        il.add(new TypeInsnNode(Opcodes.CHECKCAST, init.owner));
        m.instructions.insertBefore(init, il);
        m.instructions.remove(init);
        m.instructions.remove(dup);
        m.instructions.remove(nw);
        // below the call: whatever was there (at most maxStack - 2, NEW and DUP gone); on top: class, descriptor, array, array, index, a (wide) argument
        m.maxStack += 5;
    }

    /** The Minecraft class that declares the (protected) method the call resolves to, or null when it is not protected or a mod class declares it. */
    private static String protectedDeclarer(MethodInsnNode call, Mc1201Hierarchy h) {
        if (call.name.equals("<init>") || call.name.equals("<clinit>")) return null;
        if (h.declaredIn(call.owner, call.name, call.desc) == Mc1201Hierarchy.Origin.MOD) return null;
        String sig = call.name + call.desc;
        for (String a : h.minecraftAncestors(call.owner)) {
            McMembers1201.Members members = McMembers1201.get(a);
            if (members == null || !members.methods().contains(sig)) continue;
            return table().contains(a + "\t" + sig) ? a : null;
        }
        return null;
    }

    /** {@code recv, args...} becomes {@code ProtectedAccess1201.invoke(recv, Declaring.class, name, desc, new Object[] {args})} with the result converted back. */
    private static void rewrite(MethodNode m, MethodInsnNode call, String declaring) {
        Type[] args = Type.getArgumentTypes(call.desc);
        Type ret = Type.getReturnType(call.desc);
        int[] slot = new int[args.length];
        int next = m.maxLocals;
        for (int i = 0; i < args.length; i++) {
            slot[i] = next;
            next += args[i].getSize();
        }
        m.maxLocals = next;
        InsnList il = new InsnList();
        for (int i = args.length - 1; i >= 0; i--) il.add(new VarInsnNode(args[i].getOpcode(Opcodes.ISTORE), slot[i]));
        il.add(new LdcInsnNode(Type.getObjectType(declaring)));
        il.add(new LdcInsnNode(call.name));
        il.add(new LdcInsnNode(call.desc));
        il.add(new LdcInsnNode(args.length));
        il.add(new TypeInsnNode(Opcodes.ANEWARRAY, "java/lang/Object"));
        for (int i = 0; i < args.length; i++) {
            il.add(new InsnNode(Opcodes.DUP));
            il.add(new LdcInsnNode(i));
            il.add(new VarInsnNode(args[i].getOpcode(Opcodes.ILOAD), slot[i]));
            box(il, args[i]);
            il.add(new InsnNode(Opcodes.AASTORE));
        }
        il.add(new MethodInsnNode(Opcodes.INVOKESTATIC, HELPER, "invoke",
                "(Ljava/lang/Object;Ljava/lang/Class;Ljava/lang/String;Ljava/lang/String;[Ljava/lang/Object;)Ljava/lang/Object;", false));
        unbox(il, ret);
        m.instructions.insertBefore(call, il);
        m.instructions.remove(call);
        m.maxStack = Math.max(m.maxStack, 6 + 3);
    }

    private static void box(InsnList il, Type t) {
        String[] w = wrapper(t);
        if (w != null) il.add(new MethodInsnNode(Opcodes.INVOKESTATIC, w[0], "valueOf", "(" + t.getDescriptor() + ")L" + w[0] + ";", false));
    }

    private static void unbox(InsnList il, Type t) {
        if (t.getSort() == Type.VOID) {
            il.add(new InsnNode(Opcodes.POP));
            return;
        }
        String[] w = wrapper(t);
        if (w != null) {
            il.add(new TypeInsnNode(Opcodes.CHECKCAST, w[0]));
            il.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, w[0], w[1], "()" + t.getDescriptor(), false));
        } else if (!t.getInternalName().equals("java/lang/Object")) {
            il.add(new TypeInsnNode(Opcodes.CHECKCAST, t.getSort() == Type.ARRAY ? t.getDescriptor() : t.getInternalName()));
        }
    }

    /** wrapper class and unboxing method of a primitive, null for references */
    private static String[] wrapper(Type t) {
        return switch (t.getSort()) {
            case Type.BOOLEAN -> new String[] {"java/lang/Boolean", "booleanValue"};
            case Type.BYTE -> new String[] {"java/lang/Byte", "byteValue"};
            case Type.CHAR -> new String[] {"java/lang/Character", "charValue"};
            case Type.SHORT -> new String[] {"java/lang/Short", "shortValue"};
            case Type.INT -> new String[] {"java/lang/Integer", "intValue"};
            case Type.LONG -> new String[] {"java/lang/Long", "longValue"};
            case Type.FLOAT -> new String[] {"java/lang/Float", "floatValue"};
            case Type.DOUBLE -> new String[] {"java/lang/Double", "doubleValue"};
            default -> null;
        };
    }
}
