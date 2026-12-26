package org.kylebeep.legacyconnector.loader.transform;

import static org.objectweb.asm.Opcodes.*;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * Injectors of mods up to 1.16.5 on the calls {@code ChunkMap.TrackedEntity} makes with its players. {@code broadcast} sent to {@code player.connection},
 * a {@code ServerGamePacketListenerImpl}; since 1.17 it sends to the {@code ServerPlayerConnection} its set holds. {@code updatePlayer} and
 * {@code removePlayer} gave the set a player and give it a connection now. The point follows the call, and a handler that sees the call's receiver or
 * arguments keeps its old signature behind an adapter that hands it what 1.16 did (the runtime's {@code TrackedPlayers1165} converts). Applied only for
 * jars whose stages have the {@code $get$seenBy} row.
 */
final class TrackedPlayerHooks1165 {
    static final String TRACKED = "net/minecraft/server/level/ChunkMap$TrackedEntity";
    private static final String HELPER = "org/kylebeep/legacyconnector/v1_16_5/migrate/TrackedPlayers1165";
    private static final String OLD = "net/minecraft/server/network/ServerGamePacketListenerImpl", NOW = "net/minecraft/server/network/ServerPlayerConnection";
    private static final String SEND = "send(Lnet/minecraft/network/protocol/Packet;)V";
    private static final String SET = "Ljava/util/Set;", OBJECT = "Ljava/lang/Object;";
    private static final Pattern SET_CALL = Pattern.compile("Ljava/util/(Set|Collection);(add|remove|contains)(\\(Ljava/lang/Object;\\)Z)?");
    private static final Pattern BROADCAST = Pattern.compile("(L[^;]+;)?broadcast(\\(.*)?");
    private static final String MODIFY_ARG = "Lorg/spongepowered/asm/mixin/injection/ModifyArg;";
    /** Injectors whose handler takes the call's receiver, then its arguments. */
    private static final java.util.Set<String> SEES_CALL = java.util.Set.of("Lorg/spongepowered/asm/mixin/injection/Redirect;",
            "Lcom/llamalad7/mixinextras/injector/wrapoperation/WrapOperation;", "Lcom/llamalad7/mixinextras/injector/WrapWithCondition;",
            "Lcom/llamalad7/mixinextras/injector/v2/WrapWithCondition;");

    private TrackedPlayerHooks1165() {}

    /** Returns the hooks changed; {@code notes} gets one line each. */
    static int apply(ClassNode node, String target, Mc1201Tables tables, List<String> notes) {
        if (!TRACKED.equals(target) || tables == null || !tables.calls.containsKey(TRACKED + ".$get$seenBy()" + SET)) return 0;
        int changed = 0;
        for (MethodNode m : List.copyOf(node.methods)) {
            AnnotationNode injector = injector(m);
            if (injector == null) continue;
            boolean send = sendsMoved(injector), set = !send && allPoints(injector, SET_CALL);
            if (!send && !set) continue;
            Type[] args = Type.getArgumentTypes(m.desc);
            boolean sees = SEES_CALL.contains(injector.desc);
            if (send && sees && args.length > 0 && args[0].getInternalName().equals(OLD)) {
                adapt(node, m, args, new String[] {"L" + NOW + ";"}, new Object[] {OLD}, null);
            } else if (set && sees && args.length > 1 && args[0].getDescriptor().equals(SET) && args[1].getDescriptor().equals(OBJECT)) {
                adapt(node, m, args, new String[] {SET, OBJECT}, new Object[] {call("players", SET, SET), call("player", OBJECT, OBJECT)}, null);
            } else if (set && injector.desc.equals(MODIFY_ARG) && m.desc.equals("(" + OBJECT + ")" + OBJECT)) {
                adapt(node, m, args, new String[] {OBJECT}, new Object[] {call("player", OBJECT, OBJECT)}, call("tracked", OBJECT, OBJECT));
            } else if (!send) {
                continue; // an @Inject at the set's call sees neither: nothing to do
            }
            changed++;
            notes.add("Mixin " + node.name + ": " + m.name + " hooks a call of the entity tracker with its players, which are connections in 1.21.1: "
                    + (send ? "the point follows the call" : "the handler still gets players"));
        }
        return changed;
    }

    private static MethodInsnNode call(String name, String from, String to) {
        return new MethodInsnNode(INVOKESTATIC, HELPER, name, "(" + from + ")" + to, false);
    }

    /** The method's only injector annotation, or null (none, or several that may need different adapters). */
    private static AnnotationNode injector(MethodNode m) {
        AnnotationNode found = null;
        for (List<AnnotationNode> l : java.util.Arrays.asList(m.visibleAnnotations, m.invisibleAnnotations)) {
            if (l != null) for (AnnotationNode a : l) {
                if (value(a, "at") == null || value(a, "method") == null) continue;
                if (found != null) return null;
                found = a;
            }
        }
        return found;
    }

    /**
     * The points of an injector into {@code broadcast} alone at the send of 1.16's packet listener, moved to the interface's. {@code broadcastAndSend}
     * still calls the listener of the entity itself, so an injector that names both methods stays.
     */
    private static boolean sendsMoved(AnnotationNode injector) {
        Object method = value(injector, "method");
        for (Object s : method instanceof List<?> l ? l : List.of(method)) if (!(s instanceof String name) || !BROADCAST.matcher(name).matches()) return false;
        Pattern old = Pattern.compile("L" + OLD + ";send(\\(Lnet/minecraft/network/protocol/Packet;\\)V)?");
        if (!allPoints(injector, old)) return false;
        for (AnnotationNode at : points(injector)) at.values.set(at.values.indexOf("target") + 1, "L" + NOW + ";" + SEND);
        return true;
    }

    private static boolean allPoints(AnnotationNode injector, Pattern target) {
        List<AnnotationNode> points = points(injector);
        for (AnnotationNode at : points) if (!(value(at, "target") instanceof String t) || !target.matcher(t).matches()) return false;
        return !points.isEmpty();
    }

    private static List<AnnotationNode> points(AnnotationNode injector) {
        List<AnnotationNode> out = new ArrayList<>();
        Object at = value(injector, "at");
        for (Object o : at instanceof List<?> l ? l : List.of(at)) if (o instanceof AnnotationNode a) out.add(a);
        return out;
    }

    private static Object value(AnnotationNode a, String key) {
        if (a.values != null) for (int i = 0; i + 1 < a.values.size(); i += 2) if (key.equals(a.values.get(i))) return a.values.get(i + 1);
        return null;
    }

    /**
     * Puts an adapter in the handler's place: it takes {@code types} for the first arguments (the rest as they are), converts each with {@code how} (a
     * helper call, or a class name to cast to) and its result with {@code back}, and carries the handler's annotations.
     */
    private static void adapt(ClassNode node, MethodNode handler, Type[] args, String[] types, Object[] how, MethodInsnNode back) {
        boolean isStatic = (handler.access & ACC_STATIC) != 0;
        Type ret = Type.getReturnType(handler.desc);
        Type[] now = args.clone();
        for (int i = 0; i < types.length; i++) now[i] = Type.getType(types[i]);
        MethodNode a = new MethodNode(handler.access, handler.name, Type.getMethodDescriptor(ret, now), null, null);
        a.visibleAnnotations = handler.visibleAnnotations;
        a.invisibleAnnotations = handler.invisibleAnnotations;
        a.visibleParameterAnnotations = handler.visibleParameterAnnotations;
        a.invisibleParameterAnnotations = handler.invisibleParameterAnnotations;
        a.visibleAnnotableParameterCount = handler.visibleAnnotableParameterCount;
        a.invisibleAnnotableParameterCount = handler.invisibleAnnotableParameterCount;
        handler.visibleAnnotations = handler.invisibleAnnotations = null;
        handler.visibleParameterAnnotations = handler.invisibleParameterAnnotations = null;
        handler.visibleAnnotableParameterCount = handler.invisibleAnnotableParameterCount = 0;
        handler.name += "$lc$players";
        handler.access = handler.access & ~(ACC_PUBLIC | ACC_PROTECTED) | ACC_PRIVATE;
        int slot = 0;
        if (!isStatic) a.instructions.add(new VarInsnNode(ALOAD, slot++));
        for (int i = 0; i < now.length; i++) {
            a.instructions.add(new VarInsnNode(now[i].getOpcode(ILOAD), slot));
            slot += now[i].getSize();
            if (i >= how.length) continue;
            if (how[i] instanceof String cast) a.instructions.add(new TypeInsnNode(CHECKCAST, cast));
            else a.instructions.add((MethodInsnNode) how[i]);
        }
        a.instructions.add(new MethodInsnNode(isStatic ? INVOKESTATIC : INVOKESPECIAL, node.name, handler.name, handler.desc, false));
        if (back != null) a.instructions.add(back);
        a.instructions.add(new InsnNode(ret.getOpcode(IRETURN)));
        a.maxLocals = slot;
        a.maxStack = Math.max(slot, ret.getSize());
        node.methods.add(node.methods.indexOf(handler), a);
    }
}
