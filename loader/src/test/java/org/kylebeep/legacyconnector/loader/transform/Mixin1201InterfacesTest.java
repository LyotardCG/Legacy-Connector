package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/** A mixin of the in-place lanes given up for one missing member keeps the interfaces it adds: the mod casts the game's objects to them. */
class Mixin1201InterfacesTest implements Opcodes {
    private static final String M = "Lorg/spongepowered/asm/mixin/";
    private static final String ZOMBIE = "net/minecraft/world/entity/monster/Zombie", ANIMAL = "net/minecraft/world/entity/animal/Animal";
    private static final String MIXIN = "m/ZombieMixin", DUCK = "m/Flagged";

    private static AnnotationNode annotation(String desc, Object... values) {
        AnnotationNode a = new AnnotationNode(desc);
        if (values.length > 0) a.values = new ArrayList<>(List.of(values));
        return a;
    }

    /** A mixin of the zombie with the duck interface, its field and {@code isFlagged()}, which answers the field. */
    private static ClassNode mixin(String parent) {
        ClassNode n = new ClassNode();
        n.version = V17;
        n.access = ACC_PUBLIC | ACC_ABSTRACT;
        n.name = MIXIN;
        n.superName = parent;
        n.interfaces = new ArrayList<>(List.of(DUCK));
        n.invisibleAnnotations = new ArrayList<>(List.of(annotation(M + "Mixin;", "value", new ArrayList<Object>(List.of(Type.getObjectType(ZOMBIE))))));
        n.fields.add(new FieldNode(ACC_PRIVATE, "flagged", "Z", null, null));
        MethodNode init = method(n, ACC_PUBLIC, "<init>", "()V", null);
        init.visitVarInsn(ALOAD, 0);
        init.visitMethodInsn(INVOKESPECIAL, parent, "<init>", "()V", false);
        init.visitInsn(RETURN);
        MethodNode flagged = method(n, ACC_PUBLIC, "isFlagged", "()Z", null);
        flagged.visitVarInsn(ALOAD, 0);
        flagged.visitFieldInsn(GETFIELD, MIXIN, "flagged", "Z");
        flagged.visitInsn(IRETURN);
        return n;
    }

    private static MethodNode method(ClassNode n, int access, String name, String desc, String annotation) {
        MethodNode m = new MethodNode(access, name, desc, null, null);
        if (annotation != null) m.visibleAnnotations = new ArrayList<>(List.of(annotation(annotation)));
        n.methods.add(m);
        return m;
    }

    private static Mixin1201.Stats run(ClassNode n) {
        ClassNode duck = new ClassNode();
        duck.version = V17;
        duck.access = ACC_PUBLIC | ACC_ABSTRACT | ACC_INTERFACE;
        duck.name = DUCK;
        duck.superName = "java/lang/Object";
        duck.methods.add(new MethodNode(ACC_PUBLIC | ACC_ABSTRACT, "isFlagged", "()Z", null, null));
        Mixin1201.Stats st = new Mixin1201.Stats();
        Mixin1201.apply(n, Map.of(), new Mc1201Hierarchy().add(n).add(duck), Mc1201Tables.get(), st);
        return st;
    }

    private static MethodNode find(ClassNode n, String name) {
        for (MethodNode m : n.methods) if (m.name.equals(name)) return m;
        return null;
    }

    @Test
    void anOverwriteThatNeedsAGoneMemberDoesNotTakeTheInterfaceWithIt() {
        ClassNode n = mixin("java/lang/Object");
        FieldNode gone = new FieldNode(ACC_PRIVATE, "fieldOfTheOldGame", "I", null, null);
        gone.visibleAnnotations = new ArrayList<>(List.of(annotation(M + "Shadow;")));
        n.fields.add(gone);
        MethodNode tick = method(n, ACC_PUBLIC, "tick", "()V", M + "Overwrite;");
        tick.visitVarInsn(ALOAD, 0);
        tick.visitFieldInsn(GETFIELD, MIXIN, "fieldOfTheOldGame", "I");
        tick.visitInsn(POP);
        tick.visitInsn(RETURN);
        Mixin1201.Stats st = run(n);
        assertEquals(List.of(), List.copyOf(st.droppedClasses));
        assertEquals(1, st.dropped.size());
        assertTrue(st.dropped.get(0).contains("fieldOfTheOldGame") && st.dropped.get(0).contains("the interfaces it adds stay: " + DUCK), st.dropped.get(0));
        assertTrue(Mixin1201.isMixin(n));
        assertEquals(List.of(DUCK), n.interfaces);
        assertNull(find(n, "tick"));
        assertNotNull(find(n, "isFlagged"));
        assertEquals(List.of("flagged"), n.fields.stream().map(f -> f.name).toList());
    }

    @Test
    void aLostSuperClassDoesNotTakeTheInterfaceWithIt() {
        ClassNode n = mixin(ANIMAL);
        MethodNode tick = method(n, ACC_PUBLIC, "tick", "()V", M + "Overwrite;");
        tick.visitVarInsn(ALOAD, 0);
        tick.visitMethodInsn(INVOKESPECIAL, ANIMAL, "tick", "()V", false);
        tick.visitInsn(RETURN);
        Mixin1201.Stats st = run(n);
        assertEquals(List.of(), List.copyOf(st.droppedClasses));
        assertEquals("java/lang/Object", n.superName);
        assertEquals(List.of(DUCK), n.interfaces);
        assertNull(find(n, "tick"));
        assertEquals("java/lang/Object", ((MethodInsnNode) find(n, "<init>").instructions.get(1)).owner);
    }

    @Test
    void anInterfaceWhoseMethodNeedsTheLostSuperClassGoes() {
        ClassNode n = mixin(ANIMAL);
        MethodNode flagged = find(n, "isFlagged");
        flagged.instructions.clear();
        flagged.visitVarInsn(ALOAD, 0);
        flagged.visitMethodInsn(INVOKESPECIAL, ANIMAL, "isInLove", "()Z", false);
        flagged.visitInsn(IRETURN);
        Mixin1201.Stats st = run(n);
        assertEquals(List.of(MIXIN), List.copyOf(st.droppedClasses));
        assertTrue(!Mixin1201.isMixin(n));
        assertEquals(ANIMAL, n.superName);
    }
}
