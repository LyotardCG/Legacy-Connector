package org.kylebeep.legacyconnector.loader.transform;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.objectweb.asm.Handle;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FrameNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.InvokeDynamicInsnNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;

/**
 * The callers of an accessor/invoker interface whose whole mixin was dropped. Such an interface is in no config any more, but it still lies in a mixin
 * package, and Mixin refuses to load any class of one ("is in a defined mixin package ... and cannot be referenced directly"): the first call, cast or
 * verified descriptor that named it ended the mod, and a Fabric mod's start with it (a music disc made by {@code @Invoker("<init>")} of the disc class,
 * which the layer hosts with a stand-in). So nothing names the interface afterwards:
 * <ul>
 *   <li>a call goes to a private static helper of the calling class, which reaches the target itself: the layer's stand-in, or the game class (a member
 *       it lacks is the soft link's business, like the mod's own call of it);</li>
 *   <li>a target that is gone has no objects either: its helper does nothing (void) or throws and names the accessor;</li>
 *   <li>casts go, {@code instanceof} asks for the target, descriptors take Object ({@link Mixin1201#retypeToObject}).</li>
 * </ul>
 * Calls that {@link Mixin1201#redirectStandIns} has a helper for were redirected before and are not seen here.
 */
final class DroppedAccessors1201 {
    private DroppedAccessors1201() {}

    /** A dropped interface: its one target, whether that class is there, and what each of its methods reaches. */
    record Dropped(String target, boolean present, Map<String, AccessorCalls.Plan> plans) {}

    /** Notes an accessor-only interface before its mixin marker goes; answers whether it is one. */
    static boolean remember(ClassNode node, List<String> targets, Map<String, Dropped> into) {
        if (targets.size() != 1 || !StandInAccessors1201.accessorOnly(node)) return false;
        Map<String, String> refs = new HashMap<>();
        for (MethodNode m : node.methods) { // a member given with its descriptor: the plan reads that from a refmap's entry
            for (List<AnnotationNode> list : Arrays.asList(m.visibleAnnotations, m.invisibleAnnotations)) {
                if (list == null) continue;
                for (AnnotationNode a : list) {
                    if (a.values == null) continue;
                    for (Object v : a.values) if (v instanceof String s && (s.indexOf('(') > 0 || s.indexOf(':') > 0)) refs.put(s, s);
                }
            }
        }
        Map<String, AccessorCalls.Plan> plans = AccessorCalls.plan(node, targets.get(0), refs);
        if (plans == null || plans.isEmpty()) return false;
        String target = targets.get(0);
        into.put(node.name, new Dropped(target, target.startsWith("org/kylebeep/legacyconnector/") || McMembers1201.get(target) != null, plans));
        return true;
    }

    /** Rewrites the callers in {@code nodes}; returns the number of calls. */
    static int redirect(Iterable<ClassNode> nodes, Map<String, Dropped> dropped, List<String> notes) {
        if (dropped.isEmpty()) return 0;
        int direct = 0, without = 0;
        for (ClassNode c : nodes) {
            if (dropped.containsKey(c.name)) continue;
            boolean itf = (c.access & Opcodes.ACC_INTERFACE) != 0;
            Map<String, MethodNode> helpers = new HashMap<>();
            for (MethodNode m : c.methods) {
                for (AbstractInsnNode in : m.instructions.toArray()) {
                    if (in instanceof MethodInsnNode call && dropped.containsKey(call.owner)) {
                        Dropped d = dropped.get(call.owner);
                        MethodNode helper = helper(c, helpers, call.owner, d, call.name, call.desc, call.getOpcode() == Opcodes.INVOKESTATIC);
                        if (helper == null) continue;
                        m.instructions.set(call, new MethodInsnNode(Opcodes.INVOKESTATIC, c.name, helper.name, helper.desc, itf));
                        if (d.present) direct++;
                        else without++;
                    } else if (in instanceof InvokeDynamicInsnNode indy) {
                        for (int i = 0; i < indy.bsmArgs.length; i++) {
                            if (!(indy.bsmArgs[i] instanceof Handle h) || !dropped.containsKey(h.getOwner())) continue;
                            Dropped d = dropped.get(h.getOwner());
                            MethodNode helper = helper(c, helpers, h.getOwner(), d, h.getName(), h.getDesc(), h.getTag() == Opcodes.H_INVOKESTATIC);
                            if (helper == null) continue;
                            indy.bsmArgs[i] = new Handle(Opcodes.H_INVOKESTATIC, c.name, helper.name, helper.desc, itf);
                            if (d.present) direct++;
                            else without++;
                        }
                    } else if (in instanceof TypeInsnNode t && dropped.containsKey(t.desc)) {
                        Dropped d = dropped.get(t.desc);
                        if (t.getOpcode() == Opcodes.CHECKCAST) {
                            m.instructions.remove(t);
                        } else if (t.getOpcode() == Opcodes.INSTANCEOF) {
                            if (d.present) {
                                t.desc = d.target;
                            } else {
                                m.instructions.insertBefore(t, new InsnNode(Opcodes.POP));
                                m.instructions.set(t, new InsnNode(Opcodes.ICONST_0));
                            }
                        }
                    } else if (in instanceof FrameNode f) {
                        for (List<Object> l : Arrays.asList(f.local, f.stack)) {
                            if (l != null) l.replaceAll(x -> x instanceof String s && dropped.containsKey(s) ? "java/lang/Object" : x);
                        }
                    }
                }
            }
            c.methods.addAll(helpers.values());
        }
        Set<String> names = new HashSet<>(dropped.keySet());
        Mixin1201.retypeToObject(nodes, names);
        notes.add("Dropped accessor mixins: " + dropped.size() + " accessor/invoker interface(s) left their config (" + String.join(", ", new java.util.TreeSet<>(names))
                + "); of their call sites " + direct + " reach the target class directly and " + without + " have no target in 1.21.1 (a void one does nothing, another throws when it runs)");
        return direct + without;
    }

    /** The calling class's helper for one method of the interface, made on first use; null for a method that is no accessor. */
    private static MethodNode helper(ClassNode c, Map<String, MethodNode> helpers, String owner, Dropped d, String name, String desc, boolean isStatic) {
        AccessorCalls.Plan plan = d.plans.get(name + desc);
        if (plan == null) return null;
        String key = owner + "." + name + desc;
        MethodNode made = helpers.get(key);
        if (made != null) return made;
        String helperDesc = isStatic ? desc : "(Ljava/lang/Object;" + desc.substring(1);
        String helperName = "lc$dropped$" + helpers.size() + "$" + name;
        made = d.present ? AccessorCalls.helperMethod(helperName, helperDesc, plan, isStatic) : gone(helperName, helperDesc, owner, d.target);
        helpers.put(key, made);
        return made;
    }

    private static MethodNode gone(String name, String desc, String owner, String target) {
        MethodNode m = new MethodNode(Opcodes.ACC_PRIVATE | Opcodes.ACC_STATIC | Opcodes.ACC_SYNTHETIC, name, desc, null, null);
        if (Type.getReturnType(desc).getSort() == Type.VOID) {
            m.instructions.add(new InsnNode(Opcodes.RETURN));
        } else {
            String error = "java/lang/UnsupportedOperationException";
            m.instructions.add(new TypeInsnNode(Opcodes.NEW, error));
            m.instructions.add(new InsnNode(Opcodes.DUP));
            m.instructions.add(new LdcInsnNode("Legacy Connector: " + target.replace('/', '.') + " does not exist in 1.21.1, so the mod's accessor " + owner.replace('/', '.')
                    + " has nothing to reach"));
            m.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, error, "<init>", "(Ljava/lang/String;)V", false));
            m.instructions.add(new InsnNode(Opcodes.ATHROW));
        }
        m.maxStack = 3;
        m.maxLocals = Type.getArgumentsAndReturnSizes(desc) >> 2;
        return m;
    }
}
