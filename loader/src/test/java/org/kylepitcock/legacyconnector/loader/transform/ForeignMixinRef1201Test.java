package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.InvokeDynamicInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;

class ForeignMixinRef1201Test {
    private static final String ACCESSOR = "net/othermod/mixin/client/MinecraftClientAccessor";

    @Test
    void anAbsentModsAccessorCallIsAnsweredByTheReceiverAndOtherReferencesStillThrow() {
        ClassNode node = new ClassNode();
        node.name = "net/mod/mixin/DebugRendererMixin";
        node.superName = "java/lang/Object";
        node.invisibleAnnotations = new ArrayList<>(List.of(new AnnotationNode("Lorg/spongepowered/asm/mixin/Mixin;")));
        MethodNode m = new MethodNode(Opcodes.ACC_PRIVATE, "handler", "()V", null, null);
        m.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "net/minecraft/client/Minecraft", "getInstance", "()Lnet/minecraft/client/Minecraft;", false));
        m.instructions.add(new TypeInsnNode(Opcodes.CHECKCAST, ACCESSOR));
        m.instructions.add(new MethodInsnNode(Opcodes.INVOKEINTERFACE, ACCESSOR, "getEntityRenderDispatcher",
                "()Lnet/minecraft/client/renderer/entity/EntityRenderDispatcher;", true));
        m.instructions.add(new InsnNode(Opcodes.POP));
        m.instructions.add(new FieldInsnNode(Opcodes.GETSTATIC, "net/othermod/mixin/Holder", "VALUE", "I"));
        m.instructions.add(new InsnNode(Opcodes.POP));
        m.instructions.add(new InsnNode(Opcodes.RETURN));
        node.methods.add(m);

        int n = ForeignMixinRef1201.apply(node, Set.of(), Set.of(), owner -> false);

        assertEquals(3, n);
        List<AbstractInsnNode> insns = List.of(m.instructions.toArray());
        assertFalse(insns.stream().anyMatch(i -> i instanceof TypeInsnNode t && t.getOpcode() == Opcodes.CHECKCAST), "the cast to the absent interface is dropped");
        InvokeDynamicInsnNode indy = (InvokeDynamicInsnNode) insns.stream().filter(i -> i instanceof InvokeDynamicInsnNode).findFirst().orElseThrow();
        assertEquals("getEntityRenderDispatcher", indy.name);
        assertEquals("(Ljava/lang/Object;)Lnet/minecraft/client/renderer/entity/EntityRenderDispatcher;", indy.desc);
        assertEquals("org/kylepitcock/legacyconnector/v1_20_1/migrate/ForeignAccessors", indy.bsm.getOwner());
        assertEquals(ACCESSOR, indy.bsmArgs[0]);
        assertTrue(insns.stream().anyMatch(i -> i.getOpcode() == Opcodes.ATHROW), "a field of the absent class still throws when run");
        assertFalse(insns.stream().anyMatch(i -> i instanceof FieldInsnNode f && f.owner.contains("othermod")));
    }
}
