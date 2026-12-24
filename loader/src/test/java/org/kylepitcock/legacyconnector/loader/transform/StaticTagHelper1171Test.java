package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * 1.16/1.17's static tag helpers (round 10): {@code BlockTags.HELPER} and its siblings read the StaticTagHelper1171 stand-ins, {@code StaticTagHelper} and
 * {@code StaticTags} are renamed onto it, and {@code FluidTags.getStaticTags()} (1.17's name of 1.16's getWrappers) reaches the fluid tag list.
 */
class StaticTagHelper1171Test {
    private static final String H = "org/kylepitcock/legacyconnector/v1_17_1/migrate/StaticTagHelper1171";

    private static MethodNode run(MethodNode m, Mc1201Tables tables) {
        ClassNode node = new ClassNode();
        node.version = Opcodes.V17;
        node.access = Opcodes.ACC_PUBLIC;
        node.name = "mod/Tags";
        node.superName = "java/lang/Object";
        node.methods.add(m);
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(node);
        Mc1201Migration.apply(node, h, tables);
        return node.methods.get(0);
    }

    @Test
    void theStaticTagClassesAreRenamedOntoTheStandIn() {
        for (String source : List.of("1.16.5", "1.17.1")) {
            Mc1201Tables tables = Mc1201Tables.forSource(source);
            assertEquals(H, tables.classes.get("net/minecraft/tags/StaticTagHelper"), source);
            assertEquals(H + "$All", tables.classes.get("net/minecraft/tags/StaticTags"), source);
        }
    }

    @Test
    void helperFieldsAndFluidStaticTagsReachTheHelpers() {
        for (String source : List.of("1.16.5", "1.17.1")) {
            MethodNode m = new MethodNode(Opcodes.ACC_STATIC, "f", "()V", null, null);
            for (String owner : List.of("BlockTags", "ItemTags", "FluidTags", "EntityTypeTags")) {
                m.instructions.add(new FieldInsnNode(Opcodes.GETSTATIC, "net/minecraft/tags/" + owner, "HELPER", "L" + H + ";"));
                m.instructions.add(new InsnNode(Opcodes.POP));
            }
            m.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "net/minecraft/tags/FluidTags", "getStaticTags", "()Ljava/util/List;", false));
            m.instructions.add(new InsnNode(Opcodes.POP));
            m.instructions.add(new InsnNode(Opcodes.RETURN));
            m.maxStack = 1;
            m = run(m, Mc1201Tables.forSource(source));
            int helpers = 0;
            boolean fluids = false;
            for (AbstractInsnNode in : m.instructions.toArray()) {
                assertTrue(!(in instanceof FieldInsnNode f) || !f.name.equals("HELPER"), source + ": HELPER still read as a field");
                if (in instanceof MethodInsnNode mi && mi.owner.equals(H)) helpers++;
                if (in instanceof MethodInsnNode mi && mi.name.equals("fluidWrappers")) fluids = true;
            }
            assertEquals(4, helpers, source);
            assertTrue(fluids, source);
        }
    }
}
