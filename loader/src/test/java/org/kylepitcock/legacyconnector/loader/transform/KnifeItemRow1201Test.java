package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * The library knife of a 1.20.1 mod: {@code KnifeItem(tier, damage, speed, properties)} became {@code KnifeItem(tier, properties)} with the damage and
 * speed as attribute modifiers, as vanilla's {@code DiggerItem} did; the row converts both a new knife and a subclass's super call.
 */
class KnifeItemRow1201Test implements Opcodes {
    private static final String KNIFE = "vectorwing/farmersdelight/common/item/KnifeItem";
    private static final String OLD = "(Lnet/minecraft/world/item/Tier;FFLnet/minecraft/world/item/Item$Properties;)V";
    private static final String NOW = "(Lnet/minecraft/world/item/Tier;Lnet/minecraft/world/item/Item$Properties;)V";

    @Test
    void aSubclassSuperCallGetsTheTierAndConvertedProperties() {
        ClassNode c = new ClassNode();
        c.version = V17;
        c.access = ACC_PUBLIC;
        c.name = "test/ModKnife";
        c.superName = KNIFE;
        MethodNode m = new MethodNode(ACC_PUBLIC, "<init>", "(Lnet/minecraft/world/item/Tier;Lnet/minecraft/world/item/Item$Properties;)V", null, null);
        m.instructions.add(new VarInsnNode(ALOAD, 0));
        m.instructions.add(new VarInsnNode(ALOAD, 1));
        m.instructions.add(new LdcInsnNode(3.5F));
        m.instructions.add(new LdcInsnNode(-2.0F));
        m.instructions.add(new VarInsnNode(ALOAD, 2));
        m.instructions.add(new MethodInsnNode(INVOKESPECIAL, KNIFE, "<init>", OLD, false));
        m.instructions.add(new InsnNode(RETURN));
        m.maxLocals = 3;
        c.methods.add(m);
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(c);
        Mc1201Migration.apply(c, h);

        List<MethodInsnNode> calls = new ArrayList<>();
        for (AbstractInsnNode in : m.instructions) if (in instanceof MethodInsnNode mi) calls.add(mi);
        assertEquals(List.of("org/kylepitcock/legacyconnector/v1_20_1/migrate/MiscCompat.diggerProps"
                        + "(Lnet/minecraft/world/item/Tier;FFLnet/minecraft/world/item/Item$Properties;)Lnet/minecraft/world/item/Item$Properties;",
                KNIFE + ".<init>" + NOW), calls.stream().map(mi -> mi.owner + "." + mi.name + mi.desc).toList());
    }
}
