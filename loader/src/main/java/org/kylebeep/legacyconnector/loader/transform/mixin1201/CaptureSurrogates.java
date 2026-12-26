package org.kylebeep.legacyconnector.loader.transform.mixin1201;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * An {@code @Inject} handler that captures locals ({@code CAPTURE_FAILSOFT}) is only skipped when the target has other locals at the point. When it has
 * none at all there, Mixin takes the handler for a badly written one ("Invalid descriptor") and refuses the whole mixin class, whatever {@code locals} and
 * {@code require} say. Mixin first looks for a {@code @Surrogate}: a method of the handler's name that captures nothing. Each such handler gets an empty
 * one, so that injection alone does nothing and the rest of the mixin applies.
 */
public final class CaptureSurrogates {
    private static final String INJECT = "Lorg/spongepowered/asm/mixin/injection/Inject;";
    private static final String SURROGATE = "Lorg/spongepowered/asm/mixin/injection/Surrogate;";
    private static final String CALLBACK = "Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfo";

    private CaptureSurrogates() {}

    /** Adds the missing surrogates of a mixin class. @return how many */
    public static int add(ClassNode mixin) {
        if ((mixin.access & Opcodes.ACC_INTERFACE) != 0) return 0;
        int added = 0;
        for (MethodNode m : List.copyOf(mixin.methods)) {
            if (!capturesLocals(m)) continue;
            Type[] args = Type.getArgumentTypes(m.desc);
            int callback = 0;
            while (callback < args.length && !args[callback].getDescriptor().startsWith(CALLBACK)) callback++;
            if (callback >= args.length - 1 || annotated(m, callback + 1)) continue; // MixinExtras sugar is no captured local
            String desc = Type.getMethodDescriptor(Type.VOID_TYPE, Arrays.copyOf(args, callback + 1));
            if (mixin.methods.stream().anyMatch(o -> o.name.equals(m.name) && o.desc.equals(desc))) continue;
            MethodNode s = new MethodNode(m.access & ~(Opcodes.ACC_SYNTHETIC | Opcodes.ACC_BRIDGE), m.name, desc, null, null);
            s.visibleAnnotations = new ArrayList<>(List.of(new AnnotationNode(SURROGATE)));
            s.instructions.add(new InsnNode(Opcodes.RETURN));
            s.maxLocals = (Type.getArgumentsAndReturnSizes(desc) >> 2) - ((m.access & Opcodes.ACC_STATIC) != 0 ? 1 : 0);
            // right after its handler: Mixin numbers handlers of one name in order, and a surrogate takes the number of the one before it
            mixin.methods.add(mixin.methods.indexOf(m) + 1, s);
            added++;
        }
        return added;
    }

    private static boolean capturesLocals(MethodNode m) {
        for (List<AnnotationNode> list : Arrays.asList(m.visibleAnnotations, m.invisibleAnnotations)) {
            if (list == null) continue;
            for (AnnotationNode a : list) if (INJECT.equals(a.desc) && InjectionRepair.hasLocalsCapture(a)) return true;
        }
        return false;
    }

    private static boolean annotated(MethodNode m, int from) {
        for (List<AnnotationNode>[] params : Arrays.asList(m.visibleParameterAnnotations, m.invisibleParameterAnnotations)) {
            if (params == null) continue;
            for (int i = from; i < params.length; i++) if (params[i] != null && !params[i].isEmpty()) return true;
        }
        return false;
    }
}
