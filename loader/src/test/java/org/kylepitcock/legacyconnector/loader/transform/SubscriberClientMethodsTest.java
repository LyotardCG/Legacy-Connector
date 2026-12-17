package org.kylepitcock.legacyconnector.loader.transform;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class SubscriberClientMethodsTest {
    private static ClassNode subscriber(String dist) {
        ClassNode c = new ClassNode();
        c.name = "m/Particles";
        c.visibleAnnotations = new java.util.ArrayList<>();
        AnnotationNode a = new AnnotationNode(SubscriberClientMethods.SUBSCRIBER);
        if (dist != null) {
            AnnotationNode values = a;
            values.values = new java.util.ArrayList<>(java.util.List.of("value", java.util.List.of((Object) new String[] {SubscriberClientMethods.DIST, dist})));
        }
        c.visibleAnnotations.add(a);
        c.methods.add(new MethodNode(Opcodes.ACC_PRIVATE | Opcodes.ACC_STATIC, "registerFactory",
                "(Lnet/minecraft/core/particles/ParticleType;Lnet/minecraft/client/particle/ParticleEngine$SpriteParticleRegistration;)V", null, null));
        c.methods.add(new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "registerParticles", "(Ljava/lang/Object;)V", null, null));
        return c;
    }

    @Test
    void aClientHelperOfACommonSubscriberIsMarkedClientOnly() {
        ClassNode c = subscriber(null);
        assertEquals(1, SubscriberClientMethods.apply(c));
        assertEquals(SubscriberClientMethods.ONLY_IN, c.methods.get(0).visibleAnnotations.get(0).desc);
        assertNull(c.methods.get(1).visibleAnnotations);
    }

    @Test
    void aClientSubscriberIsLeftAlone() {
        assertEquals(0, SubscriberClientMethods.apply(subscriber("CLIENT")));
    }
    @Test
    void aClientMethodCommonCodeCallsStays() {
        ClassNode c = subscriber(null);
        MethodNode init = c.methods.get(1);
        init.instructions.add(new org.objectweb.asm.tree.MethodInsnNode(Opcodes.INVOKESTATIC, "m/Particles", "registerFactory",
                c.methods.get(0).desc, false));
        assertEquals(0, SubscriberClientMethods.apply(c));
    }
    @Test
    void aPrivateHelperOfClientCodeGoesWithIt() {
        ClassNode c = subscriber(null);
        // onModelBake (@OnlyIn CLIENT) -> replaceModels (neutral signature, private) -> lambda (client signature)
        MethodNode bake = new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "onModelBake", "(Ljava/lang/Object;)V", null, null);
        bake.visibleAnnotations = new java.util.ArrayList<>(java.util.List.of(new AnnotationNode(SubscriberClientMethods.ONLY_IN)));
        MethodNode replace = new MethodNode(Opcodes.ACC_PRIVATE | Opcodes.ACC_STATIC, "replaceModels", "(Ljava/util/Map;)V", null, null);
        bake.instructions.add(new org.objectweb.asm.tree.MethodInsnNode(Opcodes.INVOKESTATIC, "m/Particles", "replaceModels", replace.desc, false));
        replace.instructions.add(new org.objectweb.asm.tree.MethodInsnNode(Opcodes.INVOKESTATIC, "m/Particles", "registerFactory", c.methods.get(0).desc, false));
        c.methods.add(bake);
        c.methods.add(replace);
        assertEquals(2, SubscriberClientMethods.apply(c));
    }
}
