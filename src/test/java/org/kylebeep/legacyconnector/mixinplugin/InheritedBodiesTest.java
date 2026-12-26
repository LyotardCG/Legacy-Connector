package org.kylebeep.legacyconnector.mixinplugin;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/** The copy of an inherited body a translated mixin's injection inside it needs (1.16 Boat.attackEntityFrom -> 1.21.1 VehicleEntity.hurt). */
class InheritedBodiesTest {
    private static final String HURT = "hurt(Lnet/minecraft/world/damagesource/DamageSource;F)Z";

    private static ClassNode read(String internalName) {
        try (InputStream in = InheritedBodiesTest.class.getClassLoader().getResourceAsStream(internalName + ".class")) {
            if (in == null) return null;
            ClassNode n = new ClassNode();
            new ClassReader(in).accept(n, 0);
            return n;
        } catch (Exception e) {
            return null;
        }
    }

    private static ClassNode marker(String... methods) {
        ClassNode m = new ClassNode();
        m.name = "m/BoatMixin$LcInherited1";
        AnnotationNode a = new AnnotationNode(InheritedBodies.DESC);
        a.values = new ArrayList<>(List.of("value", new ArrayList<>(List.of(methods))));
        m.invisibleAnnotations = new ArrayList<>(List.of(a));
        return m;
    }

    private static MethodNode find(ClassNode c, String md) {
        for (MethodNode m : c.methods) if ((m.name + m.desc).equals(md)) return m;
        return null;
    }

    @Test
    void boatGetsACopyOfTheVehicleHurtBodyWithItsDiscardAndDestroyCalls() {
        ClassNode boat = read("net/minecraft/world/entity/vehicle/Boat");
        assertNotNull(boat, "Boat on the test classpath");
        assertNull(find(boat, HURT), "1.21.1 Boat only inherits hurt");
        assertEquals(1, InheritedBodies.apply(boat, marker(HURT), InheritedBodiesTest::read));
        MethodNode copy = find(boat, HURT);
        assertNotNull(copy);
        assertEquals(0, copy.access & (Opcodes.ACC_SYNTHETIC | Opcodes.ACC_BRIDGE));
        List<String> calls = new ArrayList<>();
        for (AbstractInsnNode in : copy.instructions) if (in instanceof MethodInsnNode mi) calls.add(mi.owner + "." + mi.name);
        assertTrue(calls.contains("net/minecraft/world/entity/vehicle/VehicleEntity.discard"), calls.toString());
        assertTrue(calls.contains("net/minecraft/world/entity/vehicle/VehicleEntity.destroy"), calls.toString());
        // asked twice (two mods): the class declares it now, nothing more is added
        assertEquals(0, InheritedBodies.apply(boat, marker(HURT), InheritedBodiesTest::read));
    }

    @Test
    void aBodyUsingAPrivateMemberOfTheClassAboveIsRefused() {
        ClassNode parent = new ClassNode();
        parent.name = "p/Parent";
        parent.superName = "java/lang/Object";
        parent.fields = new ArrayList<>(List.of(new org.objectweb.asm.tree.FieldNode(Opcodes.ACC_PRIVATE, "secret", "I", null, null)));
        MethodNode get = new MethodNode(Opcodes.ACC_PUBLIC, "value", "()I", null, null);
        get.visitVarInsn(Opcodes.ALOAD, 0);
        get.visitFieldInsn(Opcodes.GETFIELD, "p/Parent", "secret", "I");
        get.visitInsn(Opcodes.IRETURN);
        parent.methods = new ArrayList<>(List.of(get));
        ClassNode child = new ClassNode();
        child.name = "p/Child";
        child.superName = "p/Parent";
        child.methods = new ArrayList<>();
        java.util.function.Function<String, ClassNode> classes = n -> n.equals("p/Parent") ? parent : n.equals("p/Child") ? child : null;
        assertEquals(0, InheritedBodies.apply(child, marker("value()I"), classes));
        assertTrue(InheritedBodies.refusal("p/Child", get, classes).contains("private"));
    }
}
