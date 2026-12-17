package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/** An armor subclass of a 1.19.2 or 1.18.2 jar reading the {@code slot} field 1.19.4 replaced with the armor type: the read goes to a stage C helper. */
class ArmorSlotRow1192Test implements Opcodes {
    @Test
    void theSlotFieldOfAnArmorSubclassIsReadThroughTheHelper() {
        ClassNode n = new ClassNode();
        n.version = V17;
        n.access = ACC_PUBLIC;
        n.name = "test/DivingArmor";
        n.superName = "net/minecraft/world/item/ArmorItem";
        MethodNode m = new MethodNode(ACC_PUBLIC, "slotOf", "()Lnet/minecraft/world/entity/EquipmentSlot;", null, null);
        m.instructions.add(new VarInsnNode(ALOAD, 0));
        m.instructions.add(new FieldInsnNode(GETFIELD, "test/DivingArmor", "slot", "Lnet/minecraft/world/entity/EquipmentSlot;"));
        m.instructions.add(new InsnNode(ARETURN));
        n.methods.add(m);
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(n);
        Mc1201Migration.apply(n, h, Mc1201Tables.forSource("1.19.2"));
        MethodInsnNode read = (MethodInsnNode) m.instructions.getLast().getPrevious();
        assertEquals("org/kylepitcock/legacyconnector/v1_19_2/migrate/Entities1192.armorSlot(Lnet/minecraft/world/item/ArmorItem;)Lnet/minecraft/world/entity/EquipmentSlot;",
                read.owner + "." + read.name + read.desc);
    }
}
