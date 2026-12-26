package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;

/** Nothing names an accessor interface whose mixin was dropped: Mixin loads no class of a mixin package. */
class DroppedAccessors1201Test {
    private static final String ACC = "my/mod/mixin/DiscAccessor", DISC = "org/kylebeep/legacyconnector/v1_20_1/migrate/LegacyRecordItem";
    private static final String GONE = "net/minecraft/world/level/block/grower/AzaleaTreeGrower";

    private static ClassNode accessor(String target) {
        ClassNode n = new ClassNode();
        n.visit(Opcodes.V17, Opcodes.ACC_PUBLIC | Opcodes.ACC_INTERFACE | Opcodes.ACC_ABSTRACT, ACC, null, "java/lang/Object", null);
        AnnotationNode mixin = new AnnotationNode("Lorg/spongepowered/asm/mixin/Mixin;");
        mixin.values = new ArrayList<>(List.of("value", new ArrayList<>(List.of(Type.getObjectType(target)))));
        n.invisibleAnnotations = new ArrayList<>(List.of(mixin));
        add(n, Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "create", "(II)L" + target + ";", "Invoker", "<init>");
        add(n, Opcodes.ACC_PUBLIC | Opcodes.ACC_ABSTRACT, "getAnalogOutput", "()I", "Accessor", null);
        add(n, Opcodes.ACC_PUBLIC | Opcodes.ACC_ABSTRACT, "callTick", "(J)V", "Invoker", null);
        return n;
    }

    private static void add(ClassNode n, int access, String name, String desc, String kind, String value) {
        MethodNode m = new MethodNode(access, name, desc, null, null);
        AnnotationNode a = new AnnotationNode("Lorg/spongepowered/asm/mixin/gen/" + kind + ";");
        if (value != null) a.values = new ArrayList<>(List.of("value", value));
        m.visibleAnnotations = new ArrayList<>(List.of(a));
        n.methods.add(m);
    }

    /** {@code static int f(Object o) { create(1, 1); acc = (Accessor) o; acc.callTick(1); return o instanceof Accessor ? .. : acc.getAnalogOutput(); }}, much shortened. */
    private static ClassNode caller(String target) {
        ClassNode n = new ClassNode();
        n.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, "my/mod/Main", null, "java/lang/Object", null);
        MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "f", "(Ljava/lang/Object;)I", null, null);
        m.instructions.add(new InsnNode(Opcodes.ICONST_1));
        m.instructions.add(new InsnNode(Opcodes.ICONST_1));
        m.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, ACC, "create", "(II)L" + target + ";", true));
        m.instructions.add(new InsnNode(Opcodes.POP));
        m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        m.instructions.add(new TypeInsnNode(Opcodes.CHECKCAST, ACC));
        m.instructions.add(new InsnNode(Opcodes.LCONST_1));
        m.instructions.add(new MethodInsnNode(Opcodes.INVOKEINTERFACE, ACC, "callTick", "(J)V", true));
        m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        m.instructions.add(new TypeInsnNode(Opcodes.INSTANCEOF, ACC));
        m.instructions.add(new InsnNode(Opcodes.POP));
        m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        m.instructions.add(new TypeInsnNode(Opcodes.CHECKCAST, ACC));
        m.instructions.add(new MethodInsnNode(Opcodes.INVOKEINTERFACE, ACC, "getAnalogOutput", "()I", true));
        m.instructions.add(new InsnNode(Opcodes.IRETURN));
        m.maxStack = 3;
        m.maxLocals = 1;
        n.methods.add(m);
        MethodNode typed = new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_ABSTRACT, "take", "(L" + ACC + ";)V", null, null);
        n.methods.add(typed);
        n.access |= Opcodes.ACC_ABSTRACT;
        return n;
    }

    private static ClassNode redirected(String target, List<String> notes) {
        ClassNode acc = accessor(target), main = caller(target);
        Map<String, DroppedAccessors1201.Dropped> dropped = new TreeMap<>();
        assertTrue(DroppedAccessors1201.remember(acc, List.of(target), dropped));
        assertEquals(3, DroppedAccessors1201.redirect(List.of(acc, main), dropped, notes));
        ClassWriter w = new ClassWriter(0);
        main.accept(w);
        assertFalse(new String(w.toByteArray(), java.nio.charset.StandardCharsets.ISO_8859_1).contains(ACC), "the class names the interface no more");
        return main;
    }

    private static boolean creates(ClassNode n, String type) {
        for (MethodNode m : n.methods) for (AbstractInsnNode in : m.instructions) if (in instanceof TypeInsnNode t && t.getOpcode() == Opcodes.NEW && t.desc.equals(type)) return true;
        return false;
    }

    @Test
    void theLayersStandInIsReachedDirectly() {
        List<String> notes = new ArrayList<>();
        assertTrue(creates(redirected(DISC, notes), DISC));
        assertTrue(notes.get(0).contains("1 accessor/invoker interface(s)") && notes.get(0).contains("3 reach the target class directly and 0 have"), notes.get(0));
    }

    @Test
    void withoutATargetACallSaysSoWhenItRuns() {
        ClassNode main = caller(GONE);
        ClassNode acc = accessor(GONE);
        Map<String, DroppedAccessors1201.Dropped> dropped = new TreeMap<>();
        DroppedAccessors1201.remember(acc, List.of(GONE), dropped);
        // no index of the game on the class path says nothing about a class; with one the class is known to be gone
        if (dropped.get(ACC).present()) return;
        List<String> notes = new ArrayList<>();
        DroppedAccessors1201.redirect(List.of(acc, main), dropped, notes);
        assertTrue(creates(main, "java/lang/UnsupportedOperationException"));
        assertFalse(creates(main, GONE));
        assertTrue(notes.get(0).contains("3 have no target"), notes.get(0));
    }

    @Test
    void anInterfaceWithOtherMethodsIsLeftAlone() {
        ClassNode acc = accessor(DISC);
        acc.methods.add(new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_ABSTRACT, "other", "()V", null, null));
        assertFalse(DroppedAccessors1201.remember(acc, List.of(DISC), new TreeMap<>()));
    }
}
