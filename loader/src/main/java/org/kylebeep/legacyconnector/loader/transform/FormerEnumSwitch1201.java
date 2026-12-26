package org.kylebeep.legacyconnector.loader.transform;

import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * A switch over a class that was an enum when the mod was built and is open now ({@code BannerPattern}, Forge's {@code PlantType}: the classes with an
 * {@code ordinal()} row). The compiler's table has one entry per constant known when the table was made; a value of a data pack or of another mod has an
 * index behind them, and {@code table[value.ordinal()]} threw ArrayIndexOutOfBoundsException where an unknown constant takes the default branch. Only the
 * lookup of a switch is changed ({@code ordinal(), IALOAD} followed by the switch): a mod's own array indexed by {@code ordinal()} keeps its behaviour.
 */
final class FormerEnumSwitch1201 {
    private static final String TABLES = "org/kylebeep/legacyconnector/v1_20_1/migrate/SwitchTables1201";

    private FormerEnumSwitch1201() {}

    /** Before the call rows are applied (they replace the {@code ordinal()} call this looks for); answers the number of lookups changed. */
    static int apply(ClassNode node, Mc1201Tables tables) {
        int changes = 0;
        for (MethodNode m : node.methods) {
            if (m.instructions == null) continue;
            for (AbstractInsnNode in : m.instructions.toArray()) {
                if (!(in instanceof MethodInsnNode call) || !call.name.equals("ordinal") || !call.desc.equals("()I")
                        || !tables.calls.containsKey(call.owner + ".ordinal()I")) continue;
                AbstractInsnNode load = next(call);
                if (load == null || load.getOpcode() != Opcodes.IALOAD) continue;
                AbstractInsnNode branch = next(load);
                if (branch == null || branch.getOpcode() != Opcodes.TABLESWITCH && branch.getOpcode() != Opcodes.LOOKUPSWITCH) continue;
                m.instructions.set(load, new MethodInsnNode(Opcodes.INVOKESTATIC, TABLES, "at", "([II)I", false));
                changes++;
            }
        }
        return changes;
    }

    private static AbstractInsnNode next(AbstractInsnNode in) {
        AbstractInsnNode n = in.getNext();
        while (n != null && n.getOpcode() < 0) n = n.getNext();
        return n;
    }
}
