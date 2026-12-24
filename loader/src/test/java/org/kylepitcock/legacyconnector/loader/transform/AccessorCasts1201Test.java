package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;

/** Botania's {@code (ForgeAccessorModelBakery) ForgeModelBakery.instance()}: the cast goes through the runtime's {@code AccessorCasts.cast}. */
class AccessorCasts1201Test {
    private static final String ACCESSOR = "mod/mixin/AccessorModelBakery";

    private static ClassNode accessor() {
        ClassNode n = new ClassNode();
        n.access = Opcodes.ACC_PUBLIC | Opcodes.ACC_ABSTRACT | Opcodes.ACC_INTERFACE;
        n.name = ACCESSOR;
        n.superName = "java/lang/Object";
        AnnotationNode mixin = new AnnotationNode("Lorg/spongepowered/asm/mixin/Mixin;");
        mixin.values = new ArrayList<>(List.of("value", List.of(Type.getObjectType("net/minecraft/client/resources/model/ModelBakery"))));
        n.invisibleAnnotations = new ArrayList<>(List.of(mixin));
        MethodNode get = new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_ABSTRACT, "getResourceManager",
                "()Lnet/minecraft/server/packs/resources/ResourceManager;", null, null);
        get.invisibleAnnotations = new ArrayList<>(List.of(new AnnotationNode("Lorg/spongepowered/asm/mixin/gen/Accessor;")));
        n.methods.add(get);
        return n;
    }

    @Test
    void aCastToAnAccessorMixinGoesThroughTheHelper() {
        ClassNode caller = new ClassNode();
        caller.name = "mod/client/Init";
        MethodNode m = new MethodNode(Opcodes.ACC_STATIC, "init", "(Ljava/lang/Object;)V", null, null);
        m.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "legacyconnector/v1_20_1/net/minecraftforge/client/model/ForgeModelBakery", "instance",
                "()Llegacyconnector/v1_20_1/net/minecraftforge/client/model/ForgeModelBakery;", false));
        m.instructions.add(new TypeInsnNode(Opcodes.CHECKCAST, ACCESSOR));
        m.instructions.add(new InsnNode(Opcodes.POP));
        m.instructions.add(new InsnNode(Opcodes.RETURN));
        m.maxStack = 1;
        caller.methods.add(m);
        Set<String> accessors = AccessorCasts1201.accessorMixins(List.of(accessor(), caller));
        assertEquals(Set.of(ACCESSOR), accessors);
        assertEquals(1, AccessorCasts1201.apply(caller, accessors));
        assertEquals("mod.mixin.AccessorModelBakery", ((LdcInsnNode) m.instructions.get(1)).cst, "the name: a class constant would load the mixin");
        MethodInsnNode call = (MethodInsnNode) m.instructions.get(2);
        assertEquals(AccessorCasts1201.HELPER, call.owner);
        assertEquals(Opcodes.CHECKCAST, m.instructions.get(3).getOpcode());
        assertEquals(2, m.maxStack);
    }

    @Test
    void aCastOfAGameObjectIsLeftAlone() {
        ClassNode caller = new ClassNode();
        caller.name = "mod/client/Init";
        MethodNode m = new MethodNode(Opcodes.ACC_STATIC, "init", "(Ljava/lang/Object;)V", null, null);
        m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        m.instructions.add(new TypeInsnNode(Opcodes.CHECKCAST, ACCESSOR));
        m.instructions.add(new InsnNode(Opcodes.POP));
        m.instructions.add(new InsnNode(Opcodes.RETURN));
        caller.methods.add(m);
        assertEquals(0, AccessorCasts1201.apply(caller, Set.of(ACCESSOR)));
    }

    @Test
    void theMixinItselfIsLeftAlone() {
        ClassNode a = accessor();
        assertEquals(0, AccessorCasts1201.apply(a, Set.of(ACCESSOR)));
    }
}
