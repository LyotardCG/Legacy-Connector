package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.IntInsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;

/**
 * A {@code values()} row that narrows an enum to its 1.20.1 constants (ArmorItem.Type: the four wearable types) must not shrink a compiler-made switch
 * map, whose size is {@code E.values().length}; a mod's own per-constant table elsewhere keeps the legacy size.
 */
class SwitchMapValues1201Test {
    private static final String TYPE = "net/minecraft/world/item/ArmorItem$Type";

    private static MethodNode method(String name) {
        return new MethodNode(Opcodes.ACC_STATIC, name, "()V", null, null);
    }

    private static MethodInsnNode values(MethodNode m) {
        MethodInsnNode call = new MethodInsnNode(Opcodes.INVOKESTATIC, TYPE, "values", "()[L" + TYPE + ";", false);
        m.instructions.add(call);
        return call;
    }

    @Test
    void javacSwitchMapIsRecognised() {
        MethodNode clinit = method("<clinit>");
        MethodInsnNode call = values(clinit);
        clinit.instructions.add(new LabelNode());
        clinit.instructions.add(new InsnNode(Opcodes.ARRAYLENGTH));
        clinit.instructions.add(new IntInsnNode(Opcodes.NEWARRAY, Opcodes.T_INT));
        clinit.instructions.add(new FieldInsnNode(Opcodes.PUTSTATIC, "test/Owner$1", "$SwitchMap$net$minecraft$world$item$ArmorItem$Type", "[I"));
        assertTrue(Mc1201Migration.switchMapSize(clinit, call));
    }

    @Test
    void ecjSwitchTableIsRecognised() {
        MethodNode table = method("$SWITCH_TABLE$net$minecraft$world$item$ArmorItem$Type");
        MethodInsnNode call = values(table);
        table.instructions.add(new InsnNode(Opcodes.ARRAYLENGTH));
        table.instructions.add(new IntInsnNode(Opcodes.NEWARRAY, Opcodes.T_INT));
        assertTrue(Mc1201Migration.switchMapSize(table, call));
    }

    @Test
    void otherUsesAreNot() {
        MethodNode loop = method("each");
        MethodInsnNode iterated = values(loop);
        loop.instructions.add(new InsnNode(Opcodes.DUP));
        assertFalse(Mc1201Migration.switchMapSize(loop, iterated));

        MethodNode perType = method("stacks");
        MethodInsnNode sized = values(perType);
        perType.instructions.add(new InsnNode(Opcodes.ARRAYLENGTH));
        perType.instructions.add(new TypeInsnNode(Opcodes.ANEWARRAY, "net/minecraft/world/item/ItemStack"));
        assertFalse(Mc1201Migration.switchMapSize(perType, sized));

        // an int table of the mod's own, outside a switch map: sized by the legacy constants
        MethodNode cache = method("legacyCache");
        MethodInsnNode own = values(cache);
        cache.instructions.add(new InsnNode(Opcodes.ARRAYLENGTH));
        cache.instructions.add(new IntInsnNode(Opcodes.NEWARRAY, Opcodes.T_INT));
        assertFalse(Mc1201Migration.switchMapSize(cache, own));
    }
}
