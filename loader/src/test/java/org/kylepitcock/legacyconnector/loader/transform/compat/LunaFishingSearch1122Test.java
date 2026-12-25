package org.kylepitcock.legacyconnector.loader.transform.compat;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;

class LunaFishingSearch1122Test {
    @Test
    void searchesOnceEveryInterval() throws Exception {
        ClassNode node = new ClassNode();
        String name = "com/trolmastercard/sexmod/entity/LunaEntity";
        node.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, name, null, "java/lang/Object", null);
        node.visitField(Opcodes.ACC_PUBLIC, "fishingIdleTicks", "I", null, null);
        node.visitField(Opcodes.ACC_PUBLIC, "searches", "I", null, null);
        var init = node.visitMethod(Opcodes.ACC_PUBLIC, "<init>", "()V", null, null);
        init.visitVarInsn(Opcodes.ALOAD, 0);
        init.visitMethodInsn(Opcodes.INVOKESPECIAL, "java/lang/Object", "<init>", "()V", false);
        init.visitInsn(Opcodes.RETURN);
        init.visitMaxs(1, 1);
        var find = node.visitMethod(Opcodes.ACC_PUBLIC, "findFishingSpot", "()V", null, null);
        find.visitVarInsn(Opcodes.ALOAD, 0);
        find.visitInsn(Opcodes.DUP);
        find.visitFieldInsn(Opcodes.GETFIELD, name, "searches", "I");
        find.visitInsn(Opcodes.ICONST_1);
        find.visitInsn(Opcodes.IADD);
        find.visitFieldInsn(Opcodes.PUTFIELD, name, "searches", "I");
        find.visitInsn(Opcodes.RETURN);
        find.visitMaxs(3, 1);
        LunaFishingSearch1122.apply(node);
        ClassWriter out = new ClassWriter(0);
        node.accept(out);
        byte[] bytes = out.toByteArray();
        Class<?> type = new ClassLoader(getClass().getClassLoader()) {
            Class<?> define() {
                return defineClass(null, bytes, 0, bytes.length);
            }
        }.define();
        Object luna = type.getConstructor().newInstance();
        for (int tick = 1200; tick < 2200; tick++) {
            type.getField("fishingIdleTicks").setInt(luna, tick);
            type.getMethod("findFishingSpot").invoke(luna);
        }
        assertEquals(1000 / LunaFishingSearch1122.INTERVAL, type.getField("searches").getInt(luna));
    }
}
