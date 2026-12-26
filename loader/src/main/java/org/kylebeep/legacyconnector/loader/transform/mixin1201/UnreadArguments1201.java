package org.kylebeep.legacyconnector.loader.transform.mixin1201;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.kylebeep.legacyconnector.loader.transform.NativeClasses1201;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FrameNode;
import org.objectweb.asm.tree.IincInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * An {@code @Inject} of a translated mod into a class of a mod that is there as its native 1.21.1 build. The hooked method's parameters may have other types
 * there (a Forge tick event is NeoForge's), and Mixin refuses the handler for its descriptor. A handler that never reads those arguments does not need
 * them: Mixin also takes one with the callback alone, called at the same place.
 */
public final class UnreadArguments1201 implements Opcodes {
    private static final String INJECT = "Lorg/spongepowered/asm/mixin/injection/Inject;";
    private static final String CALLBACK = "Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfo";

    private UnreadArguments1201() {}

    /** Drops the unread arguments of the handlers that no longer fit {@code target}'s native methods; answers how many handlers changed. */
    public static int apply(ClassNode node, String target) {
        if (target.startsWith("net/minecraft/") || target.startsWith("net/neoforged/")) return 0;
        NativeClasses1201.Info host = NativeClasses1201.info(target);
        if (host == null) return 0;
        int changed = 0;
        for (MethodNode m : node.methods) {
            AnnotationNode inject = InjectorCopy.find(m.visibleAnnotations, INJECT);
            if (inject == null) inject = InjectorCopy.find(m.invisibleAnnotations, INJECT);
            if (inject == null || InjectorCopy.value(inject, "locals") != null || annotated(m.visibleParameterAnnotations) || annotated(m.invisibleParameterAnnotations)) continue;
            Type[] args = Type.getArgumentTypes(m.desc);
            if (args.length < 2 || !args[args.length - 1].getDescriptor().startsWith(CALLBACK)) continue;
            List<Object> fitted = misfits(InjectorCopy.selectors(inject), args, host);
            if (fitted == null) continue;
            int first = (m.access & ACC_STATIC) != 0 ? 0 : 1, callback = first;
            for (int i = 0; i < args.length - 1; i++) callback += args[i].getSize();
            if (reads(m, first, callback)) continue;
            drop(m, first, callback, args[args.length - 1]);
            InjectorCopy.remove(inject, "method");
            inject.values.add("method");
            inject.values.add(fitted);
            changed++;
        }
        return changed;
    }

    private static boolean annotated(List<AnnotationNode>[] parameters) {
        return parameters != null && Arrays.stream(parameters).anyMatch(p -> p != null && !p.isEmpty());
    }

    /**
     * The selectors without a descriptor (the later passes would read the native one as 1.20.1's), when each names exactly one native method and none has the arguments the handler takes; else null.
     * Of several methods with the name nothing says which one the hook is for.
     */
    private static List<Object> misfits(List<String> selectors, Type[] args, NativeClasses1201.Info host) {
        if (selectors.isEmpty()) return null;
        List<Object> out = new ArrayList<>();
        for (String selector : selectors) {
            String name = selector.indexOf('(') < 0 ? selector : selector.substring(0, selector.indexOf('('));
            String owner = name.substring(0, name.indexOf(';') + 1);
            name = name.substring(owner.length());
            String only = null;
            for (String method : host.methods()) {
                if (!method.startsWith(name + "(")) continue;
                if (only != null) return null;
                only = method;
                // Mixin takes the callback alone or all the arguments: a method that gained some at the end fits no more than one with others
                if (Arrays.equals(Type.getArgumentTypes(method.substring(name.length())), Arrays.copyOf(args, args.length - 1))) return null;
            }
            if (only == null) return null;
            out.add(owner + name);
        }
        return out;
    }

    /** The handler touches a slot of an argument, or holds a full frame, which names their types. */
    private static boolean reads(MethodNode m, int first, int callback) {
        for (AbstractInsnNode in : m.instructions) {
            int slot = in instanceof VarInsnNode v ? v.var : in instanceof IincInsnNode i ? i.var : -1;
            if (slot >= first && slot < callback || in instanceof FrameNode f && (f.type == F_NEW || f.type == F_FULL)) return true;
        }
        return false;
    }

    private static void drop(MethodNode m, int first, int callback, Type info) {
        int gone = callback - first;
        for (AbstractInsnNode in : m.instructions) {
            if (in instanceof VarInsnNode v && v.var >= callback) v.var -= gone;
            else if (in instanceof IincInsnNode i && i.var >= callback) i.var -= gone;
        }
        if (m.localVariables != null) {
            m.localVariables.removeIf(l -> l.index >= first && l.index < callback);
            for (var l : m.localVariables) if (l.index >= callback) l.index -= gone;
        }
        m.visibleLocalVariableAnnotations = null;
        m.invisibleLocalVariableAnnotations = null;
        m.visibleParameterAnnotations = null;
        m.invisibleParameterAnnotations = null;
        m.parameters = null;
        m.signature = null;
        m.desc = "(" + info.getDescriptor() + ")V";
        m.maxLocals -= gone;
    }
}
