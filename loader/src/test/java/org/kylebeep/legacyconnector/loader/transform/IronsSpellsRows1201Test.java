package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/** The rows for add-ons of Iron's Spells 'n Spellbooks: what a constructor lost goes to the item's properties, once, and nothing changes for a translated copy. */
class IronsSpellsRows1201Test implements Opcodes {
    private static final String I = "io/redspace/ironsspellbooks/";
    private static final String HELPER = "org/kylebeep/legacyconnector/v1_20_1/compat/ironsspells/IronsSpellsCompat";
    private static final String TIER = "Lnet/minecraft/world/item/Tier;", PROPS = "Lnet/minecraft/world/item/Item$Properties;", SPELLS = "[L" + I + "api/registry/SpellDataRegistryHolder;";

    /** The calls of a constructor that only hands its own parameters to {@code super(...)}, after the migration. */
    private static List<MethodInsnNode> superCall(String owner, String desc) {
        ClassNode n = new ClassNode();
        n.version = V17;
        n.access = ACC_PUBLIC;
        n.name = "addon/Thing";
        n.superName = owner;
        MethodNode m = new MethodNode(ACC_PUBLIC, "<init>", desc, null, null);
        n.methods.add(m);
        m.instructions.add(new VarInsnNode(ALOAD, 0));
        int slot = 1;
        for (Type t : Type.getArgumentTypes(desc)) {
            m.instructions.add(new VarInsnNode(t.getOpcode(ILOAD), slot));
            slot += t.getSize();
        }
        m.maxLocals = slot;
        m.maxStack = slot;
        m.instructions.add(new MethodInsnNode(INVOKESPECIAL, owner, "<init>", desc, false));
        m.instructions.add(new InsnNode(RETURN));
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(n);
        Mc1201Migration.apply(n, h);
        List<MethodInsnNode> calls = new ArrayList<>();
        for (AbstractInsnNode in : m.instructions) if (in instanceof MethodInsnNode c) calls.add(c);
        return calls;
    }

    @Test
    void aStaffsDamageSpeedAndAttributesGoToItsProperties() {
        List<MethodInsnNode> calls = superCall(I + "item/weapons/StaffItem", "(" + PROPS + "DDLjava/util/Map;)V");
        assertEquals(2, calls.size());
        assertEquals(HELPER, calls.get(0).owner);
        assertEquals("weapon(" + PROPS + "DDLjava/util/Map;)" + PROPS, calls.get(0).name + calls.get(0).desc);
        assertEquals("(" + PROPS + ")V", calls.get(1).desc);
    }

    /** The shorter constructor has the same descriptor in both versions, so its row could match the call the longer one was rewritten to. */
    @Test
    void aMagicSwordsAttributesAreWrittenOnce() {
        String now = "(" + TIER + PROPS + SPELLS + ")V";
        for (String old : List.of("(" + TIER + "DD" + SPELLS + "Ljava/util/Map;" + PROPS + ")V", now)) {
            List<MethodInsnNode> calls = superCall(I + "api/item/weapons/MagicSwordItem", old);
            assertEquals(2, calls.size(), old);
            assertEquals("weapon", calls.get(0).name);
            assertEquals(now, calls.get(1).desc);
        }
    }

    @Test
    void aUniqueSpellBookGetsItsAttributesAfterTheConstructor() {
        List<MethodInsnNode> calls = superCall(I + "item/UniqueSpellBook", "(L" + I + "api/spells/SpellRarity;" + SPELLS + "ILjava/util/function/Supplier;)V");
        assertEquals("(" + SPELLS + "I)V", calls.get(0).desc);
        assertEquals("spellbookAttributes(Ljava/lang/Object;Ljava/lang/Object;)V", calls.get(1).name + calls.get(1).desc);
    }

    @Test
    void anArmourPieceTakesItsAttributesFromTheMaterial() {
        String material = "Lorg/kylebeep/legacyconnector/v1_20_1/compat/ironsspells/SpellArmorMaterial;", list = "[L" + I + "item/weapons/AttributeContainer;";
        List<MethodInsnNode> calls = superCall(I + "item/armor/ImbuableChestplateArmorItem", "(" + material + "Lnet/minecraft/world/item/ArmorItem$Type;" + PROPS + list + ")V");
        assertEquals(List.of("armorMaterial", "armorProperties", "armorAttributes", "<init>"), calls.stream().map(c -> c.name).toList());
        assertEquals("(Lnet/minecraft/core/Holder;Lnet/minecraft/world/item/ArmorItem$Type;" + PROPS + list + ")V", calls.get(3).desc);
    }

    /** Same signature in both versions, but the native code casts what is in the optional to a holder. */
    @Test
    void aProjectilesImpactSoundAnswersAHolder() {
        String projectile = I + "entity/spells/AbstractMagicProjectile";
        ClassNode n = new ClassNode();
        n.version = V17;
        n.access = ACC_PUBLIC;
        n.name = "addon/Bullet";
        n.superName = projectile;
        MethodNode get = new MethodNode(ACC_PUBLIC, "getImpactSound", "()Ljava/util/Optional;", null, null);
        get.instructions.add(new MethodInsnNode(INVOKESTATIC, "java/util/Optional", "empty", "()Ljava/util/Optional;", false));
        get.instructions.add(new InsnNode(ARETURN));
        n.methods.add(get);
        MethodNode play = new MethodNode(ACC_PROTECTED, "doImpactSound", "(Ljava/util/function/Supplier;)V", null, null);
        play.instructions.add(new InsnNode(RETURN));
        n.methods.add(play);
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(n);
        Mc1201Migration.apply(n, h);
        MethodInsnNode adapted = (MethodInsnNode) get.instructions.getLast().getPrevious();
        assertEquals("impactSound(Ljava/util/Optional;)Ljava/util/Optional;", adapted.name + adapted.desc);
        assertEquals(1, n.methods.stream().filter(m -> m.name.equals("doImpactSound") && m.desc.equals("(Lnet/minecraft/core/Holder;)V")).count());
        assertEquals(3, n.methods.size());
    }

    /** Without the native build the mod's 1.20.1 jar runs translated and keeps its own classes: no row may touch it or its add-ons. */
    @Test
    void aTranslatedCopyKeepsItsOwnMembers() {
        String staff = I + "item/weapons/StaffItem.<init>(" + PROPS + "DDLjava/util/Map;)V";
        try {
            assertNotNull(Mc1201Tables.load().calls.get(staff));
            Mc1201Tables.setFallbackRoots(Set.of(I));
            Mc1201Tables off = Mc1201Tables.load();
            assertNull(off.calls.get(staff));
            assertTrue(off.calls.keySet().stream().noneMatch(k -> k.startsWith(I)));
            assertTrue(off.classes.keySet().stream().noneMatch(k -> k.startsWith(I)));
            assertTrue(off.fields.keySet().stream().noneMatch(k -> k.startsWith(I)));
        } finally {
            Mc1201Tables.setFallbackRoots(Set.of());
        }
    }

    /** The native method knows nothing of the target's kind, so Smite and Bane of Arthropods are added by the helper. */
    @Test
    void weaponDamageStillCountsTheTargetsKind() {
        String desc = "(Lnet/minecraft/world/entity/LivingEntity;Lorg/kylebeep/legacyconnector/v1_20_1/migrate/LegacyMobType;)F";
        ClassNode n = new ClassNode();
        n.version = V17;
        n.access = ACC_PUBLIC;
        n.name = "addon/Spell";
        n.superName = "java/lang/Object";
        MethodNode m = new MethodNode(ACC_PUBLIC | ACC_STATIC, "damage", desc, null, null);
        m.instructions.add(new VarInsnNode(ALOAD, 0));
        m.instructions.add(new VarInsnNode(ALOAD, 1));
        m.instructions.add(new MethodInsnNode(INVOKESTATIC, I + "api/util/Utils", "getWeaponDamage", desc, false));
        m.instructions.add(new InsnNode(FRETURN));
        n.methods.add(m);
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(n);
        Mc1201Migration.apply(n, h);
        MethodInsnNode call = null;
        for (AbstractInsnNode in : m.instructions) if (in instanceof MethodInsnNode c) call = c;
        assertEquals(HELPER + ".weaponDamage" + desc, call.owner + "." + call.name + call.desc);
    }

    /** 1.20.1 read a new container from the stack on every call; the component is one object for all copies of a stack. */
    @Test
    void aContainerReadFromAStackIsTheCallersOwn() {
        String type = I + "api/spells/ISpellContainer", stack = "Lnet/minecraft/world/item/ItemStack;";
        ClassNode n = new ClassNode();
        n.version = V17;
        n.access = ACC_PUBLIC;
        n.name = "addon/Table";
        n.superName = "java/lang/Object";
        MethodNode m = new MethodNode(ACC_STATIC, "run", "(" + stack + "L" + type + ";)V", null, null);
        for (String name : List.of("get", "getOrCreate")) {
            m.instructions.add(new org.objectweb.asm.tree.VarInsnNode(ALOAD, 0));
            m.instructions.add(new MethodInsnNode(INVOKESTATIC, type, name, "(" + stack + ")L" + type + ";", true));
            m.instructions.add(new InsnNode(POP));
        }
        m.instructions.add(new org.objectweb.asm.tree.VarInsnNode(ALOAD, 0));
        m.instructions.add(new org.objectweb.asm.tree.VarInsnNode(ALOAD, 1));
        m.instructions.add(new MethodInsnNode(INVOKESTATIC, type, "set", "(" + stack + "L" + type + ";)V", true));
        m.instructions.add(new InsnNode(RETURN));
        m.maxStack = m.maxLocals = 2;
        n.methods.add(m);
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(n);
        Mc1201Migration.apply(n, h);
        List<String> calls = new ArrayList<>();
        for (AbstractInsnNode in : m.instructions) if (in instanceof MethodInsnNode c) calls.add(c.owner.equals(HELPER) + " " + c.itf + " " + c.name);
        assertEquals(List.of("true false container", "true false containerOrNew", "true false setContainer"), calls);
    }
}
