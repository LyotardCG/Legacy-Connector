package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * A mixin that writes a static constant 1.21.1 no longer has (1.19.2's OreFeatures.NETHERRACK, a local of the data bootstrap since 1.19.3: a mod made
 * the nether ores replace every nether stone by setting it in the class's static init): the write goes to the helper that every legacy reader of the
 * constant asks, and a read of the shadow to the same helper, instead of dropping the injector.
 */
class StaticShadowFieldTest {
    private static final String ORES = "net/minecraft/data/worldgen/features/OreFeatures";
    private static final String RULE = "Lnet/minecraft/world/level/levelgen/structure/templatesystem/RuleTest;";

    @Test
    void aStaticShadowOfARemovedConstantGoesToItsHelpers() {
        ClassNode node = new ClassNode();
        node.name = "mod/OreFeaturesMixin";
        FieldNode shadow = new FieldNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "NETHERRACK", RULE, null, null);
        node.fields.add(shadow);
        MethodNode m = new MethodNode(Opcodes.ACC_PRIVATE | Opcodes.ACC_STATIC, "swap", "()V", null, null);
        m.instructions.add(new FieldInsnNode(Opcodes.GETSTATIC, node.name, "NETHERRACK", RULE));
        m.instructions.add(new FieldInsnNode(Opcodes.PUTSTATIC, node.name, "NETHERRACK", RULE));
        m.instructions.add(new InsnNode(Opcodes.RETURN));
        node.methods.add(m);
        assertTrue(Mixin1201.rerouteShadowedField(node, shadow, ORES, Mc1201Tables.forSource("1.19.2")));
        List<String> calls = new ArrayList<>();
        for (var in : m.instructions) {
            if (in instanceof MethodInsnNode mi) calls.add(mi.owner.substring(mi.owner.lastIndexOf('/') + 1) + "." + mi.name + mi.desc);
            assertTrue(!(in instanceof FieldInsnNode), "no access to the shadow is left");
        }
        assertEquals(List.of("Worldgen1192.netherrack()" + RULE, "Worldgen1192.setNetherrack(" + RULE + ")V"), calls);
    }

    /** javac's copy of a shadow's initialiser ("= 0.1F") in the mixin constructor: Mixin parses it as an initialiser ending in a PUTFIELD, so it goes. */
    @Test
    void aShadowInitialiserInTheMixinConstructorIsDropped() {
        String source = "net/minecraft/world/damagesource/DamageSource";
        ClassNode node = new ClassNode();
        node.name = "mod/DamageSourceMixin";
        FieldNode shadow = new FieldNode(Opcodes.ACC_PRIVATE, "exhaustion", "F", null, null);
        node.fields.add(shadow);
        MethodNode init = new MethodNode(Opcodes.ACC_PUBLIC, "<init>", "()V", null, null);
        init.instructions.add(new org.objectweb.asm.tree.VarInsnNode(Opcodes.ALOAD, 0));
        init.instructions.add(new org.objectweb.asm.tree.LdcInsnNode(0.1F));
        init.instructions.add(new FieldInsnNode(Opcodes.PUTFIELD, node.name, "exhaustion", "F"));
        init.instructions.add(new InsnNode(Opcodes.RETURN));
        node.methods.add(init);
        MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC, "copy", "()V", null, null);
        m.instructions.add(new org.objectweb.asm.tree.VarInsnNode(Opcodes.ALOAD, 0));
        m.instructions.add(new org.objectweb.asm.tree.LdcInsnNode(0.3F));
        m.instructions.add(new FieldInsnNode(Opcodes.PUTFIELD, node.name, "exhaustion", "F"));
        m.instructions.add(new InsnNode(Opcodes.RETURN));
        node.methods.add(m);
        assertTrue(Mixin1201.rerouteShadowedField(node, shadow, source, Mc1201Tables.forSource("1.19.2")));
        assertEquals(1, init.instructions.size(), "only the return is left: Mixin parses no initialiser");
        boolean helper = false;
        for (var in : m.instructions) helper |= in instanceof MethodInsnNode mi && mi.name.equals("exhaustion");
        assertTrue(helper, "a write elsewhere still goes to the helper");
    }
}
