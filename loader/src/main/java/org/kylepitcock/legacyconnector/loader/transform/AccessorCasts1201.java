package org.kylepitcock.legacyconnector.loader.transform;

import java.util.Collection;
import java.util.HashSet;
import java.util.Set;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;

/**
 * Casts to a jar's own accessor-only mixin interfaces go through {@code AccessorCasts.cast} first: an object of a layer class that stands in for a
 * subclass of the mixin's target (Forge 40's {@code ForgeModelBakery}, a {@code ModelBakery}) is not one of them, and the runtime answers it with a
 * proxy of the interface instead of a {@code ClassCastException}. Only casts of a value a layer method just returned are wrapped ({@link #fromLayer}). The interface goes as its name: a class constant would load the mixin class
 * itself, which Mixin refuses ("cannot be referenced directly"). Mixin classes themselves are left alone.
 */
final class AccessorCasts1201 {
    static final String HELPER = "org/kylepitcock/legacyconnector/v1_20_1/migrate/AccessorCasts";

    private AccessorCasts1201() {}

    /** The jar's interface mixins whose every method is an {@code @Accessor} or {@code @Invoker}. */
    static Set<String> accessorMixins(Collection<ClassNode> nodes) {
        Set<String> out = new HashSet<>();
        for (ClassNode n : nodes) if (Mixin1201.isMixin(n) && LegacyMixinConfigs.accessorOnly(n)) out.add(n.name);
        return out;
    }

    /**
     * Whether the cast value comes straight from a call that returns a layer class (Botania's {@code ForgeModelBakery.instance()}): only those can be
     * a stand-in that is not the mixin's target. Every other cast stays as the mod wrote it (a game object is one by Mixin).
     */
    static boolean fromLayer(AbstractInsnNode cast) {
        AbstractInsnNode prev = cast.getPrevious();
        while (prev != null && prev.getOpcode() < 0) prev = prev.getPrevious();
        if (!(prev instanceof MethodInsnNode call)) return false;
        org.objectweb.asm.Type ret = org.objectweb.asm.Type.getReturnType(call.desc);
        if (ret.getSort() != org.objectweb.asm.Type.OBJECT) return false;
        String n = ret.getInternalName();
        return n.startsWith("legacyconnector/") || n.startsWith("org/kylepitcock/legacyconnector/");
    }

    /** Returns how many casts were wrapped. */
    static int apply(ClassNode node, Set<String> accessors) {
        if (accessors.isEmpty() || Mixin1201.isMixin(node)) return 0;
        int n = 0;
        for (MethodNode m : node.methods) {
            if (m.instructions == null) continue;
            int before0 = n;
            for (AbstractInsnNode insn = m.instructions.getFirst(); insn != null; insn = insn.getNext()) {
                if (insn.getOpcode() != Opcodes.CHECKCAST || !accessors.contains(((TypeInsnNode) insn).desc) || !fromLayer(insn)) continue;
                InsnList before = new InsnList();
                before.add(new LdcInsnNode(((TypeInsnNode) insn).desc.replace('/', '.')));
                before.add(new MethodInsnNode(Opcodes.INVOKESTATIC, HELPER, "cast", "(Ljava/lang/Object;Ljava/lang/String;)Ljava/lang/Object;", false));
                m.instructions.insertBefore(insn, before);
                n++;
            }
            if (n > before0) m.maxStack += 1;   // the class constant above the cast value
        }
        return n;
    }
}
