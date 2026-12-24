package org.kylepitcock.legacyconnector.mixinplugin.compat;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.MethodNode;

class NativeMixinsOnHostedClassesTest implements Opcodes {
    private static final String MIXIN = "net.irisshaders.iris.mixin.forge.MixinVBOIE";
    private static final String TARGET = "blusunrize/immersiveengineering/client/utils/IEGLShaders";
    private static final String SHADER = "Lnet/minecraft/client/renderer/ShaderInstance;";

    /** Iris 1.8.14's MixinVBOIE: a shadowed static field and an overwritten static getter. */
    private static ClassNode mixin() {
        ClassNode n = new ClassNode();
        n.name = MIXIN.replace('.', '/');
        FieldNode f = new FieldNode(ACC_PRIVATE | ACC_STATIC, "vboShader", SHADER, null, null);
        f.invisibleAnnotations = new ArrayList<>(List.of(new AnnotationNode("Lorg/spongepowered/asm/mixin/Shadow;")));
        n.fields.add(f);
        MethodNode m = new MethodNode(ACC_PUBLIC | ACC_STATIC, "getVboShader", "()" + SHADER, null, null);
        m.invisibleAnnotations = new ArrayList<>(List.of(new AnnotationNode("Lorg/spongepowered/asm/mixin/Overwrite;")));
        n.methods.add(m);
        n.methods.add(new MethodNode(ACC_PUBLIC, "<init>", "()V", null, null));
        return n;
    }

    /** Hosted IE 1.20.1's IEGLShaders. */
    private static ClassNode hosted() {
        ClassNode n = new ClassNode();
        n.name = TARGET;
        n.fields.add(new FieldNode(ACC_PRIVATE | ACC_STATIC, "vboShader", SHADER, null, null));
        n.methods.add(new MethodNode(ACC_PUBLIC | ACC_STATIC, "getVboShader", "()" + SHADER, null, null));
        return n;
    }

    @Test
    void theListedPairWithTheSameShapeApplies() {
        assertTrue(NativeMixinsOnHostedClasses.allowed(MIXIN, mixin(), TARGET, hosted()));
    }

    @Test
    void anotherMixinOrClassOrShapeStaysOff() {
        assertFalse(NativeMixinsOnHostedClasses.allowed("net.irisshaders.iris.mixin.forge.Other", mixin(), TARGET, hosted()));
        assertFalse(NativeMixinsOnHostedClasses.allowed(MIXIN, mixin(), "blusunrize/immersiveengineering/client/utils/Other", hosted()));
        ClassNode noField = hosted();
        noField.fields.clear();
        assertFalse(NativeMixinsOnHostedClasses.allowed(MIXIN, mixin(), TARGET, noField), "a shadowed field the class lacks");
        ClassNode otherDesc = hosted();
        otherDesc.methods.get(0).desc = "()Ljava/lang/Object;";
        assertFalse(NativeMixinsOnHostedClasses.allowed(MIXIN, mixin(), TARGET, otherDesc), "an overwritten method of another descriptor");
        ClassNode instance = hosted();
        instance.methods.get(0).access = ACC_PUBLIC;
        assertFalse(NativeMixinsOnHostedClasses.allowed(MIXIN, mixin(), TARGET, instance), "static on one side only");
    }
}
