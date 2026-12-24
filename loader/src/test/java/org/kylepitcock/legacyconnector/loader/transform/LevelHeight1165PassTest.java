package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;
import org.objectweb.asm.tree.analysis.Analyzer;
import org.objectweb.asm.tree.analysis.BasicVerifier;

/**
 * 1.16's static Level.isInWorldBounds / isOutsideBuildHeight take the level the calling method holds. The shapes are the 1.16.5 corpus's: a
 * block's {@code pullDown(Item, World, pos)} (a level parameter, not first), an item's avatar hook {@code onAvatarUpdate(IAvatarTile, ItemStack)}
 * (no level-like parameter: this and the object parameters), a helper on ints (the level-less row), a method that overwrites its level parameter.
 */
class LevelHeight1165PassTest {
    private static final String POS = LevelHeight1165Pass.POS;

    private static void call(MethodVisitor mv, boolean byPos, int posSlot) {
        if (byPos) {
            mv.visitVarInsn(Opcodes.ALOAD, posSlot);
            mv.visitMethodInsn(Opcodes.INVOKESTATIC, LevelHeight1165Pass.LEVEL, "isInWorldBounds", "(" + POS + ")Z", false);
        } else {
            mv.visitIntInsn(Opcodes.BIPUSH, 64);
            mv.visitMethodInsn(Opcodes.INVOKESTATIC, LevelHeight1165Pass.LEVEL, "isOutsideBuildHeight", "(I)Z", false);
        }
        mv.visitInsn(Opcodes.IRETURN);
        mv.visitMaxs(0, 0);
        mv.visitEnd();
    }

    private static ClassNode mod() {
        ClassWriter cw = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        cw.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, "test/Rope", null, "java/lang/Object", null);
        MethodVisitor mv = cw.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "pullDown",
                "(Lnet/minecraft/world/item/Item;Lnet/minecraft/world/level/Level;" + POS + ")Z", null, null);
        mv.visitCode();
        call(mv, true, 2);
        mv = cw.visitMethod(Opcodes.ACC_PUBLIC, "onAvatarUpdate", "(Ltest/AvatarTile;Lnet/minecraft/world/item/ItemStack;Ljava/lang/String;)Z", null, null);
        mv.visitCode();
        call(mv, false, 0);
        mv = cw.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "addToBuffer", "(III)Z", null, null);
        mv.visitCode();
        call(mv, false, 0);
        mv = cw.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "reassigned", "(Lnet/minecraft/world/level/Level;" + POS + ")Z", null, null);
        mv.visitCode();
        mv.visitInsn(Opcodes.ACONST_NULL);
        mv.visitVarInsn(Opcodes.ASTORE, 0);
        call(mv, true, 1);
        // a command's level looked up into a local: World world = getLevel(dimension); ... isInWorldBounds(pos)
        mv = cw.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "blockInfo", "(Ljava/util/Optional;" + POS + ")Z", null, null);
        mv.visitCode();
        mv.visitVarInsn(Opcodes.ALOAD, 0);
        mv.visitMethodInsn(Opcodes.INVOKESTATIC, "test/Rope", "getLevel", "(Ljava/util/Optional;)Lnet/minecraft/world/level/Level;", false);
        mv.visitVarInsn(Opcodes.ASTORE, 2);
        call(mv, true, 1);
        cw.visitEnd();
        ClassNode node = new ClassNode();
        new ClassReader(cw.toByteArray()).accept(node, 0);
        return node;
    }

    private static MethodNode method(ClassNode node, String name) {
        return node.methods.stream().filter(m -> m.name.equals(name)).findFirst().orElseThrow();
    }

    private static MethodInsnNode target(MethodNode m) {
        for (AbstractInsnNode in = m.instructions.getFirst(); in != null; in = in.getNext()) {
            if (in instanceof MethodInsnNode c && (c.name.equals("isInWorldBounds") || c.name.equals("isOutsideBuildHeight"))) return c;
        }
        throw new AssertionError("no call in " + m.name);
    }

    @Test
    void aToolsOwnLevelFieldAnswersWhenNoLocalHasOne() throws Exception {
        // a building tool's add_to_buffer(int, int, int): the class holds its level in a field
        ClassWriter cw = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        cw.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, "test/Wand", null, "java/lang/Object", null);
        cw.visitField(Opcodes.ACC_PUBLIC, "level", "Lnet/minecraft/world/level/Level;", null, null).visitEnd();
        MethodVisitor mv = cw.visitMethod(Opcodes.ACC_PUBLIC, "addToBuffer", "(III)Z", null, null);
        mv.visitCode();
        call(mv, false, 0);
        cw.visitEnd();
        ClassNode node = new ClassNode();
        new ClassReader(cw.toByteArray()).accept(node, 0);
        assertEquals(1, LevelHeight1165Pass.apply(node));
        MethodInsnNode c = target(method(node, "addToBuffer"));
        assertEquals(LevelHeight1165Pass.HELPER, c.owner);
        assertTrue(c.getPrevious() instanceof org.objectweb.asm.tree.FieldInsnNode f && f.name.equals("level") && f.getOpcode() == Opcodes.GETFIELD);
        MethodNode m = method(node, "addToBuffer");
        m.maxStack = Math.max(m.maxStack, 8);
        new Analyzer<>(new BasicVerifier()).analyze(node.name, m);
    }

    @Test
    void theCallTakesTheLevelTheCallerHolds() throws Exception {
        ClassNode node = mod();
        assertEquals(3, LevelHeight1165Pass.apply(node));

        // a level parameter (the second one): loaded right before the call
        MethodInsnNode pull = target(method(node, "pullDown"));
        assertEquals(LevelHeight1165Pass.HELPER, pull.owner);
        assertEquals("(" + POS + "Ljava/lang/Object;)Z", pull.desc);
        assertTrue(pull.getPrevious() instanceof VarInsnNode v && v.getOpcode() == Opcodes.ALOAD && v.var == 1, "the World parameter");

        // no level-like parameter: this and the mod's own object parameters (not java.*), searched at run time
        MethodNode avatarMethod = method(node, "onAvatarUpdate");
        MethodInsnNode avatar = target(avatarMethod);
        assertEquals(LevelHeight1165Pass.HELPER, avatar.owner);
        assertEquals("(ILjava/lang/Object;)Z", avatar.desc);
        List<Integer> loaded = new ArrayList<>();
        boolean array = false;
        for (AbstractInsnNode in = avatarMethod.instructions.getFirst(); in != avatar; in = in.getNext()) {
            if (in instanceof TypeInsnNode t && t.getOpcode() == Opcodes.ANEWARRAY) array = true;
            if (in instanceof VarInsnNode v && v.getOpcode() == Opcodes.ALOAD) loaded.add(v.var);
        }
        assertTrue(array);
        assertEquals(List.of(0, 1, 2), loaded, "this, the tile, the stack; not the String");

        // no object at all, or the level parameter overwritten: the level-less row (the overworld's height)
        assertEquals(LevelHeight1165Pass.LEVEL, target(method(node, "addToBuffer")).owner);
        assertEquals(LevelHeight1165Pass.LEVEL, target(method(node, "reassigned")).owner);
        MethodInsnNode info = target(method(node, "blockInfo"));
        assertEquals(LevelHeight1165Pass.HELPER, info.owner);
        assertTrue(info.getPrevious() instanceof VarInsnNode v && v.getOpcode() == Opcodes.ALOAD && v.var == 2, "the level local");

        // the rewritten methods still verify
        for (MethodNode m : node.methods) {
            m.maxStack = Math.max(m.maxStack, 8);
            new Analyzer<>(new BasicVerifier()).analyze(node.name, m);
        }
    }
}
