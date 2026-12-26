package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/** A 1.15 block that overrides a method 1.16 made a block property hands it to its states at the end of its constructors; other classes are left alone. */
class BlockOverrides1152PassTest {
    private static ClassNode block(String name, String superName, boolean declares) {
        ClassNode c = new ClassNode();
        c.version = Opcodes.V17;
        c.access = Opcodes.ACC_PUBLIC;
        c.name = name;
        c.superName = superName;
        MethodNode init = new MethodNode(Opcodes.ACC_PUBLIC, "<init>", "()V", null, null);
        init.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        init.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, superName, "<init>", "()V", false));
        init.instructions.add(new InsnNode(Opcodes.RETURN));
        c.methods.add(init);
        if (declares) {
            MethodNode reg = new MethodNode(Opcodes.ACC_PUBLIC, "getLightEmission", "(Lnet/minecraft/world/level/block/state/BlockState;)I", null, null);
            reg.instructions.add(new InsnNode(Opcodes.ICONST_1));
            reg.instructions.add(new InsnNode(Opcodes.IRETURN));
            c.methods.add(reg);
        }
        return c;
    }

    private static long calls(MethodNode m, String name) {
        long n = 0;
        for (AbstractInsnNode in = m.instructions.getFirst(); in != null; in = in.getNext()) if (in instanceof MethodInsnNode c && c.name.equals(name)) n++;
        return n;
    }

    @Test
    void aBlockWithSuchAnOverrideHandsItToItsStates() {
        ClassNode lamp = block("mod/Lamp", "net/minecraft/world/level/block/Block", true);
        Mc1201Hierarchy h = new Mc1201Hierarchy().add(lamp);
        assertEquals(1, BlockOverrides1152Pass.apply(lamp, h));
        assertEquals(1, calls(lamp.methods.get(0), "overrides"));
        assertEquals(Opcodes.RETURN, lamp.methods.get(0).instructions.getLast().getOpcode());
    }

    @Test
    void otherClassesStayAsTheyAre() {
        ClassNode plain = block("mod/Thing", "java/lang/Object", true);
        ClassNode quiet = block("mod/Quiet", "net/minecraft/world/level/block/Block", false);
        Mc1201Hierarchy h = new Mc1201Hierarchy().add(plain).add(quiet);
        assertEquals(0, BlockOverrides1152Pass.apply(plain, h));
        assertEquals(0, BlockOverrides1152Pass.apply(quiet, h));
    }

    @Test
    void glowAndPostProcessCount() {
        String state = "Lnet/minecraft/world/level/block/state/BlockState;";
        for (String[] c : new String[][] {{"emissiveRendering", "(" + state + ")Z"}, {"hasPostProcess", "(" + state + "Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;)Z"}}) {
            ClassNode ore = block("mod/Ore", "net/minecraft/world/level/block/Block", false);
            ore.methods.add(new MethodNode(Opcodes.ACC_PUBLIC, c[0], c[1], null, null));
            assertEquals(1, BlockOverrides1152Pass.apply(ore, new Mc1201Hierarchy().add(ore)), c[0]);
        }
    }

    /** 1.15.2's {@code BlockState.getMaterial()} asked the block as well: an override of {@code getMaterial(BlockState)} alone counts. */
    @Test
    void aMaterialOfTheStateCounts() {
        ClassNode shell = block("mod/Shell", "net/minecraft/world/level/block/Block", false);
        shell.methods.add(new MethodNode(Opcodes.ACC_PUBLIC, "getMaterial",
                "(Lnet/minecraft/world/level/block/state/BlockState;)Lorg/kylebeep/legacyconnector/v1_19_2/migrate/LegacyMaterial1192;", null, null));
        assertEquals(1, BlockOverrides1152Pass.apply(shell, new Mc1201Hierarchy().add(shell)));
        assertEquals(1, calls(shell.methods.get(0), "overrides"));
    }
}
