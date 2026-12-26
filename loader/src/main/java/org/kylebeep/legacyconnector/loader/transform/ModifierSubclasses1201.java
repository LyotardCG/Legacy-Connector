package org.kylebeep.legacyconnector.loader.transform;

import org.objectweb.asm.Handle;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.InvokeDynamicInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiPredicate;
import java.util.function.Predicate;

/**
 * Subclasses of the attribute modifier (1.16 to 1.20.1, stage D). The modifier was a class a mod could extend, mostly to compute its amount
 * ({@code getAmount()} overridden by an anonymous class); 1.21.1's modifier is a final record. A subclass
 * extends the layer's {@code LegacyAttributeModifier1201} instead (its constructors and methods are the old modifier's), and each
 * {@code new Sub(...)}, in any class of the set, is followed by {@code LegacyAttributeModifier1201.record(sub)}, which makes the 1.21.1 modifier and
 * remembers its source: the mod's code then holds a modifier as it declared. The 1.20.1 call table reads the source's amount again when such a
 * modifier is added to an attribute or read ({@code addTransientModifier}, {@code addPermanentModifier}, {@code getAmount}).
 *
 * <p>A subclass may have a name and be used by it (a 1.15.2 mod has one for some fifty abilities, with a method of its own). Outside the subclass the
 * value is the 1.21.1 modifier wherever the mod names the subclass: fields, variables and descriptors are retyped, a call of a method the subclass
 * declares goes through a static bridge in it ({@code lc$name}) that finds the mod's object again ({@code own}), and what is read or written of its
 * fields and {@code instanceof} do the same. Inside the subclass {@code this} is the mod's object: it becomes the modifier where it is returned,
 * stored or passed on as one (as the last argument), and a modifier cast to the subclass becomes the object.
 *
 * <p>Not covered: a constructor of the subclass that takes another one, a constructor reference ({@code Sub::new}), a subclass of a subclass.
 */
final class ModifierSubclasses1201 {
    private ModifierSubclasses1201() {
    }

    static final String MODIFIER = "net/minecraft/world/entity/ai/attributes/AttributeModifier";
    static final String BASE = "org/kylebeep/legacyconnector/v1_20_1/migrate/LegacyAttributeModifier1201";

    static final String BRIDGE = "lc$";
    private static final String TYPE = "L" + MODIFIER + ";";

    /**
     * {@code subclasses}: the classes of the jar and of the other jars of the set whose superclass is the modifier; {@code declares}: whether such a class
     * declares the method {@code name + descriptor} itself. Returns the changes made.
     */
    static int apply(ClassNode node, Predicate<String> subclasses, BiPredicate<String, String> declares) {
        int n = 0;
        if (MODIFIER.equals(node.superName)) {
            node.superName = BASE;
            n++;
            for (MethodNode m : node.methods) {
                if (m.instructions == null) continue;
                for (AbstractInsnNode in = m.instructions.getFirst(); in != null; in = in.getNext()) {
                    // the super constructor call and super.getAmount() and the like go to the layer's class
                    if (in instanceof MethodInsnNode call && call.getOpcode() == Opcodes.INVOKESPECIAL && call.owner.equals(MODIFIER)) {
                        call.owner = BASE;
                        n++;
                    }
                }
            }
        }
        for (MethodNode m : node.methods) {
            if (m.instructions == null) continue;
            // the NEW instructions not yet constructed, innermost last: a constructor call with one pending is a construction, else a super call
            Deque<String> pending = new ArrayDeque<>();
            for (AbstractInsnNode in = m.instructions.getFirst(); in != null; in = in.getNext()) {
                if (in instanceof TypeInsnNode type && type.getOpcode() == Opcodes.NEW) {
                    pending.push(type.desc);
                } else if (in instanceof MethodInsnNode call && call.getOpcode() == Opcodes.INVOKESPECIAL && call.name.equals("<init>")) {
                    if (pending.isEmpty() || !pending.peek().equals(call.owner)) continue;
                    pending.pop();
                    if (!subclasses.test(call.owner) || call.owner.equals(node.name)) continue;
                    MethodInsnNode record = new MethodInsnNode(Opcodes.INVOKESTATIC, BASE, "record", "(Ljava/lang/Object;)L" + MODIFIER + ";", false);
                    m.instructions.insert(call, record);
                    in = record;
                    n++;
                }
            }
        }
        return n + (subclasses.test(node.name) ? inside(node, subclasses) : outside(node, subclasses, declares));
    }

    private static boolean names(String desc, Predicate<String> subclasses) {
        return CallRewrites1201.retyped(desc, subclasses, MODIFIER) != desc;
    }

    private static MethodInsnNode toModifier() {
        return new MethodInsnNode(Opcodes.INVOKESTATIC, BASE, "modifier", "(Ljava/lang/Object;)" + TYPE, false);
    }

    /** The mod's object of the modifier on the stack (any other object as it is); {@code cast}: as this class. */
    private static InsnList toOwn(String cast) {
        InsnList l = new InsnList();
        l.add(new MethodInsnNode(Opcodes.INVOKESTATIC, BASE, "own", "(Ljava/lang/Object;)Ljava/lang/Object;", false));
        if (cast != null) l.add(new TypeInsnNode(Opcodes.CHECKCAST, cast));
        return l;
    }

    private static String lastArgument(String desc) {
        Type[] args = Type.getArgumentTypes(desc);
        return args.length == 0 ? "" : args[args.length - 1].getDescriptor();
    }

    /** The subclass itself: {@code this} and what is typed by the class are the mod's object, everything typed by the modifier the 1.21.1 one. */
    private static int inside(ClassNode node, Predicate<String> subclasses) {
        int n = 0;
        List<MethodNode> bridges = new ArrayList<>();
        boolean anonymous = node.name.matches(".*\\$\\d+"); // no other class can name it
        for (MethodNode m : node.methods) {
            if (!anonymous && !m.name.startsWith("<") && (m.access & Opcodes.ACC_PRIVATE) == 0) bridges.add(bridge(node, m, subclasses));
            if (m.instructions == null) continue;
            boolean returnsModifier = Type.getReturnType(m.desc).getDescriptor().equals(TYPE);
            for (AbstractInsnNode in = m.instructions.getFirst(); in != null; in = in.getNext()) {
                if (in instanceof TypeInsnNode type && (type.getOpcode() == Opcodes.CHECKCAST || type.getOpcode() == Opcodes.INSTANCEOF) && subclasses.test(type.desc)) {
                    m.instructions.insertBefore(in, toOwn(null));
                    n++;
                } else if (in.getOpcode() == Opcodes.ARETURN && returnsModifier) {
                    m.instructions.insertBefore(in, toModifier());
                    n++;
                } else if (in instanceof FieldInsnNode f) {
                    boolean put = f.getOpcode() == Opcodes.PUTFIELD || f.getOpcode() == Opcodes.PUTSTATIC;
                    String was = f.desc;
                    if (!subclasses.test(f.owner)) f.desc = CallRewrites1201.retyped(f.desc, subclasses, MODIFIER);
                    if (put && f.desc.equals(TYPE)) {
                        m.instructions.insertBefore(in, toModifier());
                        n++;
                    } else if (!put && was != f.desc && f.desc.equals(TYPE)) {
                        in = after(m, in, toOwn(Type.getType(was).getInternalName()));
                        n++;
                    }
                } else if (in instanceof MethodInsnNode call && !call.owner.equals(BASE)) {
                    String was = call.desc;
                    if (!subclasses.test(call.owner)) call.desc = CallRewrites1201.retyped(call.desc, subclasses, MODIFIER);
                    if (lastArgument(call.desc).equals(TYPE)) {
                        m.instructions.insertBefore(in, toModifier());
                        n++;
                    }
                    Type returned = Type.getReturnType(was);
                    if (was != call.desc && returned.getSort() == Type.OBJECT && subclasses.test(returned.getInternalName())) {
                        in = after(m, in, toOwn(returned.getInternalName()));
                        n++;
                    }
                }
            }
        }
        node.methods.addAll(bridges);
        return n + bridges.size();
    }

    private static AbstractInsnNode after(MethodNode m, AbstractInsnNode in, InsnList added) {
        AbstractInsnNode last = added.getLast();
        m.instructions.insert(in, added);
        return last;
    }

    /** {@code static lc$name(modifier, arguments)}: the method on the mod's object, for the classes that hold the 1.21.1 modifier. */
    private static MethodNode bridge(ClassNode node, MethodNode of, Predicate<String> subclasses) {
        boolean isStatic = (of.access & Opcodes.ACC_STATIC) != 0;
        MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC | Opcodes.ACC_SYNTHETIC, BRIDGE + of.name, bridgeDesc(of.desc, isStatic, subclasses), null, null);
        int local = 0;
        if (!isStatic) {
            m.instructions.add(new VarInsnNode(Opcodes.ALOAD, local++));
            m.instructions.add(toOwn(node.name));
        }
        for (Type arg : Type.getArgumentTypes(of.desc)) {
            m.instructions.add(new VarInsnNode(arg.getOpcode(Opcodes.ILOAD), local));
            local += arg.getSize();
            if (arg.getSort() == Type.OBJECT && subclasses.test(arg.getInternalName())) m.instructions.add(toOwn(arg.getInternalName()));
        }
        m.instructions.add(new MethodInsnNode(isStatic ? Opcodes.INVOKESTATIC : Opcodes.INVOKEVIRTUAL, node.name, of.name, of.desc, false));
        Type returned = Type.getReturnType(of.desc);
        if (returned.getSort() == Type.OBJECT && subclasses.test(returned.getInternalName())) m.instructions.add(toModifier());
        m.instructions.add(new InsnNode(returned.getOpcode(Opcodes.IRETURN)));
        m.maxLocals = local;
        m.maxStack = local + 2;
        return m;
    }

    private static String bridgeDesc(String desc, boolean isStatic, Predicate<String> subclasses) {
        String now = CallRewrites1201.retyped(desc, subclasses, MODIFIER);
        return isStatic ? now : "(" + TYPE + now.substring(1);
    }

    /** Any other class: what it types by a subclass is the 1.21.1 modifier. */
    private static int outside(ClassNode node, Predicate<String> subclasses, BiPredicate<String, String> declares) {
        int n = 0;
        // members of the subclass itself, which keep their descriptors, and the casts to it put in here
        Map<AbstractInsnNode, String> kept = new IdentityHashMap<>();
        for (MethodNode m : node.methods) {
            if (m.instructions == null) continue;
            for (AbstractInsnNode in = m.instructions.getFirst(); in != null; in = in.getNext()) {
                if (in instanceof TypeInsnNode type && type.getOpcode() == Opcodes.INSTANCEOF && subclasses.test(type.desc)) {
                    m.instructions.insertBefore(in, toOwn(null));
                    n++;
                } else if (in instanceof FieldInsnNode f && subclasses.test(f.owner)) {
                    kept.put(f, f.desc);
                    n++;
                    in = field(m, f, subclasses, kept);
                } else if (in instanceof MethodInsnNode call && subclasses.test(call.owner)) {
                    if (call.name.equals("<init>")) {
                        kept.put(call, call.desc);
                    } else if (declares.test(call.owner, call.name + call.desc)) {
                        call.desc = bridgeDesc(call.desc, call.getOpcode() == Opcodes.INVOKESTATIC, subclasses);
                        call.name = BRIDGE + call.name;
                        call.setOpcode(Opcodes.INVOKESTATIC);
                        n++;
                    } else {
                        call.owner = MODIFIER; // inherited: the game's own method, for the tables
                        n++;
                    }
                } else if (in instanceof InvokeDynamicInsnNode indy) {
                    for (int i = 0; i < indy.bsmArgs.length; i++) {
                        Object now = argument(indy.bsmArgs[i], subclasses, declares);
                        if (now != indy.bsmArgs[i]) n++;
                        indy.bsmArgs[i] = now;
                    }
                }
            }
        }
        n += CallRewrites1201.retype(node, subclasses, MODIFIER);
        kept.forEach((in, desc) -> {
            if (in instanceof FieldInsnNode f) f.desc = desc;
            else if (in instanceof TypeInsnNode type) type.desc = desc;
            else ((MethodInsnNode) in).desc = desc;
        });
        return n;
    }

    private static Object argument(Object arg, Predicate<String> subclasses, BiPredicate<String, String> declares) {
        if (arg instanceof Type t) {
            String now = CallRewrites1201.retyped(t.getDescriptor(), subclasses, MODIFIER);
            return now.equals(t.getDescriptor()) ? arg : Type.getType(now);
        }
        if (!(arg instanceof Handle h) || h.getTag() < Opcodes.H_INVOKEVIRTUAL || h.getTag() == Opcodes.H_NEWINVOKESPECIAL) return arg;
        if (subclasses.test(h.getOwner())) {
            if (!declares.test(h.getOwner(), h.getName() + h.getDesc())) return new Handle(h.getTag(), MODIFIER, h.getName(), h.getDesc(), h.isInterface());
            return new Handle(Opcodes.H_INVOKESTATIC, h.getOwner(), BRIDGE + h.getName(), bridgeDesc(h.getDesc(), h.getTag() == Opcodes.H_INVOKESTATIC, subclasses), false);
        }
        return names(h.getDesc(), subclasses)
                ? new Handle(h.getTag(), h.getOwner(), h.getName(), CallRewrites1201.retyped(h.getDesc(), subclasses, MODIFIER), h.isInterface()) : arg;
    }

    /** A field of the subclass: its owner is the mod's object, and a value typed by a subclass is one too. Returns the last instruction. */
    private static AbstractInsnNode field(MethodNode m, FieldInsnNode f, Predicate<String> subclasses, Map<AbstractInsnNode, String> kept) {
        Type type = Type.getType(f.desc);
        String own = type.getSort() == Type.OBJECT && subclasses.test(type.getInternalName()) ? type.getInternalName() : null;
        InsnList before = new InsnList();
        switch (f.getOpcode()) {
            case Opcodes.GETFIELD -> before.add(toOwn(f.owner));
            case Opcodes.PUTFIELD -> {
                if (own != null) before.add(toOwn(own));
                if (type.getSize() == 1) {
                    before.add(new InsnNode(Opcodes.SWAP));
                    before.add(toOwn(f.owner));
                    before.add(new InsnNode(Opcodes.SWAP));
                } else {
                    before.add(new InsnNode(Opcodes.DUP2_X1));
                    before.add(new InsnNode(Opcodes.POP2));
                    before.add(toOwn(f.owner));
                    before.add(new InsnNode(Opcodes.DUP_X2));
                    before.add(new InsnNode(Opcodes.POP));
                }
            }
            case Opcodes.PUTSTATIC -> {
                if (own != null) before.add(toOwn(own));
            }
            default -> { }
        }
        for (AbstractInsnNode in : before) if (in instanceof TypeInsnNode cast) kept.put(cast, cast.desc);
        m.instructions.insertBefore(f, before);
        if (own == null || f.getOpcode() != Opcodes.GETFIELD && f.getOpcode() != Opcodes.GETSTATIC) return f;
        MethodInsnNode now = toModifier();
        m.instructions.insert(f, now);
        return now;
    }
}
