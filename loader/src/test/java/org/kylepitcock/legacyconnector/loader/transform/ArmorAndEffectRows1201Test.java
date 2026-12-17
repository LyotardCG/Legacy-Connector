package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/** Two 1.20.1 members a mod's armour and effects use that 1.21.1 dropped: {@code ArmorItem.defaultModifiers} (a multimap) and {@code HealthBoostMobEffect}. */
class ArmorAndEffectRows1201Test implements Opcodes {
    private static final String MIGRATE = "org/kylepitcock/legacyconnector/v1_20_1/migrate/";
    private static final String MM = "Lcom/google/common/collect/Multimap;";

    private static List<AbstractInsnNode> apply(ClassNode c, MethodNode m) {
        c.methods.add(m);
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(c);
        Mc1201Migration.apply(c, h);
        List<AbstractInsnNode> out = new ArrayList<>();
        for (AbstractInsnNode in : m.instructions) out.add(in);
        return out;
    }

    private static ClassNode cls(String name, String sup) {
        ClassNode c = new ClassNode();
        c.version = V17;
        c.access = ACC_PUBLIC;
        c.name = name;
        c.superName = sup;
        return c;
    }

    /** A mod armour reads the widened field on itself, adds to it and writes it back (in its constructor): both go to the helpers. */
    @Test
    void theArmoursModifierFieldIsReadAndWrittenThroughHelpers() {
        ClassNode armor = cls("test/ModArmor", "net/minecraft/world/item/ArmorItem");
        MethodNode m = new MethodNode(ACC_PUBLIC, "addOwn", "()V", null, null);
        m.instructions.add(new VarInsnNode(ALOAD, 0));
        m.instructions.add(new VarInsnNode(ALOAD, 0));
        m.instructions.add(new FieldInsnNode(GETFIELD, "test/ModArmor", "defaultModifiers", MM));
        m.instructions.add(new FieldInsnNode(PUTFIELD, "test/ModArmor", "defaultModifiers", MM));
        m.instructions.add(new InsnNode(RETURN));
        List<AbstractInsnNode> out = apply(armor, m);

        assertTrue(out.stream().noneMatch(in -> in instanceof FieldInsnNode), "no field access is left");
        List<String> calls = out.stream().filter(in -> in instanceof MethodInsnNode).map(in -> (MethodInsnNode) in)
                .map(mi -> mi.getOpcode() + " " + mi.owner + "." + mi.name + mi.desc).toList();
        assertEquals(List.of(INVOKESTATIC + " " + MIGRATE + "Round6Compat.armorDefaultModifiers(Ljava/lang/Object;)" + MM,
                INVOKESTATIC + " " + MIGRATE + "Round6Compat.setArmorDefaultModifiers(Ljava/lang/Object;" + MM + ")V"), calls);
    }

    /** A mod sword or tool does the same with the field of {@code SwordItem} / {@code DiggerItem}: the item modifier helpers. */
    @Test
    void aSwordsAndAToolsModifierFieldGoToTheItemHelpers() {
        for (String sup : new String[] {"net/minecraft/world/item/SwordItem", "net/minecraft/world/item/PickaxeItem"}) {
            ClassNode item = cls("test/ModWeapon", sup);
            MethodNode m = new MethodNode(ACC_PUBLIC, "addOwn", "()V", null, null);
            m.instructions.add(new VarInsnNode(ALOAD, 0));
            m.instructions.add(new VarInsnNode(ALOAD, 0));
            m.instructions.add(new FieldInsnNode(GETFIELD, "test/ModWeapon", "defaultModifiers", MM));
            m.instructions.add(new FieldInsnNode(PUTFIELD, "test/ModWeapon", "defaultModifiers", MM));
            m.instructions.add(new InsnNode(RETURN));
            List<AbstractInsnNode> out = apply(item, m);

            assertTrue(out.stream().noneMatch(in -> in instanceof FieldInsnNode), sup);
            List<String> calls = out.stream().filter(in -> in instanceof MethodInsnNode).map(in -> (MethodInsnNode) in)
                    .map(mi -> mi.owner + "." + mi.name + mi.desc).toList();
            assertEquals(List.of(MIGRATE + "LegacyItemModifiers.get(Ljava/lang/Object;)" + MM, MIGRATE + "LegacyItemModifiers.set(Ljava/lang/Object;" + MM + ")V"),
                    calls, sup);
        }
    }

    /**
     * {@code HealthBoostMobEffect} is the layer's stand-in, a public subclass of {@code MobEffect}: a mod effect extending it that calls the 1.20.1
     * {@code addAttributeModifier} on itself still reaches the {@code MobEffect} rule.
     */
    @Test
    void aHealthBoostEffectIsTheStandIn() {
        assertEquals(MIGRATE + "LegacyHealthBoostMobEffect", Mc1201Tables.load().classes.get("net/minecraft/world/effect/HealthBoostMobEffect"));
        String desc = "(Lnet/minecraft/world/entity/ai/attributes/Attribute;Ljava/lang/String;DLnet/minecraft/world/entity/ai/attributes/AttributeModifier$Operation;)"
                + "Lnet/minecraft/world/effect/MobEffect;";
        ClassNode effect = cls("test/VitalityEffect", MIGRATE + "LegacyHealthBoostMobEffect");
        MethodNode m = new MethodNode(ACC_PUBLIC, "setUp", "()V", null, null);
        m.instructions.add(new MethodInsnNode(INVOKEVIRTUAL, "test/VitalityEffect", "addAttributeModifier", desc, false));
        m.instructions.add(new InsnNode(RETURN));
        List<AbstractInsnNode> out = apply(effect, m);

        assertTrue(out.stream().anyMatch(in -> in instanceof MethodInsnNode mi && mi.owner.equals(MIGRATE + "HolderCompat") && mi.name.equals("addEffectModifier")),
                "rewritten to the helper of MobEffect.addAttributeModifier");
    }
}
