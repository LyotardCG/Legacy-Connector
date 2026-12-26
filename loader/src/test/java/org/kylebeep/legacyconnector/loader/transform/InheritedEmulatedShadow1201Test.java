package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/** A shadow of a method the layer puts back on a superclass of the mixin's target (Axolotl shadowing LivingEntity.getMobType) means that superclass's. */
class InheritedEmulatedShadow1201Test {
    @Test
    void theShadowBecomesACallOfTheSuperclass() {
        String target = "net/minecraft/world/entity/animal/axolotl/Axolotl";
        String desc = "()Lorg/kylebeep/legacyconnector/v1_20_1/migrate/LegacyMobType;";
        ClassNode node = new ClassNode();
        node.name = "mod/mixins/AxolotlMixin";
        node.superName = "java/lang/Object";
        MethodNode shadow = new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_ABSTRACT, "getMobType", desc, null, null);
        shadow.visibleAnnotations = new ArrayList<>(List.of(new AnnotationNode("Lorg/spongepowered/asm/mixin/Shadow;")));
        MethodNode use = new MethodNode(Opcodes.ACC_PUBLIC, "use", "()V", null, null);
        use.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        MethodInsnNode call = new MethodInsnNode(Opcodes.INVOKEVIRTUAL, node.name, "getMobType", desc, false);
        use.instructions.add(call);
        use.instructions.add(new InsnNode(Opcodes.POP));
        use.instructions.add(new InsnNode(Opcodes.RETURN));
        node.methods.add(shadow);
        node.methods.add(use);
        assertEquals(1, Mixin1201.retargetInheritedShadowMethods(node, List.of(target), new Mc1201Hierarchy()));
        assertEquals("net/minecraft/world/entity/LivingEntity", call.owner);
        assertEquals(List.of(use), node.methods);
    }
}
