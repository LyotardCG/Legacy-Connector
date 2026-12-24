package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.ClassReader;

/** 1.16's {@code map.put(GameType.NOT_SET, x)} goes to the helper; a put with another key, or NOT_SET as the value, stays. */
class NotSet1165PassTest {
    private static final String GT = "L" + NotSet1165Pass.GAME_TYPE + ";";

    private static ClassNode table() {
        ClassWriter cw = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        cw.visit(Opcodes.V1_8, Opcodes.ACC_PUBLIC, "test/ModePlayer", null, "java/lang/Object", null);
        cw.visitField(Opcodes.ACC_STATIC | Opcodes.ACC_FINAL, "MAP", "Ljava/util/Map;", null, null).visitEnd();
        MethodVisitor mv = cw.visitMethod(Opcodes.ACC_STATIC, "<clinit>", "()V", null, null);
        mv.visitCode();
        mv.visitTypeInsn(Opcodes.NEW, "java/util/EnumMap");
        mv.visitInsn(Opcodes.DUP);
        mv.visitLdcInsn(org.objectweb.asm.Type.getObjectType(NotSet1165Pass.GAME_TYPE));
        mv.visitMethodInsn(Opcodes.INVOKESPECIAL, "java/util/EnumMap", "<init>", "(Ljava/lang/Class;)V", false);
        mv.visitFieldInsn(Opcodes.PUTSTATIC, "test/ModePlayer", "MAP", "Ljava/util/Map;");
        // MAP.put(SURVIVAL, "s")
        put(mv, "SURVIVAL", true);
        // MAP.put(NOT_SET, "s")
        put(mv, "NOT_SET", true);
        // MAP.put("k", NOT_SET): NOT_SET is the value
        mv.visitFieldInsn(Opcodes.GETSTATIC, "test/ModePlayer", "MAP", "Ljava/util/Map;");
        mv.visitLdcInsn("k");
        mv.visitFieldInsn(Opcodes.GETSTATIC, NotSet1165Pass.GAME_TYPE, "NOT_SET", GT);
        mv.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/Map", "put", NotSet1165Pass.PUT_DESC, true);
        mv.visitInsn(Opcodes.POP);
        mv.visitInsn(Opcodes.RETURN);
        mv.visitMaxs(0, 0);
        mv.visitEnd();
        cw.visitEnd();
        ClassNode node = new ClassNode();
        new ClassReader(cw.toByteArray()).accept(node, 0);
        return node;
    }

    private static void put(MethodVisitor mv, String mode, boolean itf) {
        mv.visitFieldInsn(Opcodes.GETSTATIC, "test/ModePlayer", "MAP", "Ljava/util/Map;");
        mv.visitFieldInsn(Opcodes.GETSTATIC, NotSet1165Pass.GAME_TYPE, mode, GT);
        mv.visitLdcInsn("s");
        mv.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/Map", "put", NotSet1165Pass.PUT_DESC, itf);
        mv.visitInsn(Opcodes.POP);
    }

    @Test
    void onlyThePutKeyedByNotSetMoves() {
        ClassNode node = table();
        assertEquals(1, NotSet1165Pass.apply(node));
        List<String> calls = new ArrayList<>();
        for (AbstractInsnNode in : node.methods.get(0).instructions) {
            if (in instanceof MethodInsnNode call && !call.name.equals("<init>")) calls.add(call.owner + "." + call.name);
        }
        assertEquals(List.of("java/util/Map.put", NotSet1165Pass.HELPER + ".putNotSet", "java/util/Map.put"), calls);
    }

    @Test
    void classesWithoutNotSetAreLeftAlone() {
        ClassNode node = table();
        NotSet1165Pass.apply(node);
        assertEquals(0, NotSet1165Pass.apply(node), "a second run finds nothing more");
    }
}
