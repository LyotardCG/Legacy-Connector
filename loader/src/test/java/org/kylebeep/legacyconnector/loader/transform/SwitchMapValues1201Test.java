package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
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

    /** A row for a class that is no enum any more applies in a switch map too (values() is gone there); a row that narrows an enum does not. */
    @Test
    void aSwitchOverAClassThatWasAnEnumSizesItsTable() {
        assertEquals("plantTypes", switchMapCall("1.14.4", "legacyconnector/v1_20_1/net/minecraftforge/common/PlantType"));
        assertEquals("plantTypes", switchMapCall("1.15.2", "legacyconnector/v1_20_1/net/minecraftforge/common/PlantType"));
        for (String source : java.util.List.of("1.15.2", "1.16.5", "1.17.1", "1.18.2")) {
            assertEquals("org/kylebeep/legacyconnector/v1_16_5/migrate/Banners1165", switchMapOwner(source, "net/minecraft/world/level/block/entity/BannerPattern"), source);
        }
        for (String source : java.util.List.of("1.15.2", "1.16.5", "1.18.2")) {
            assertTrue(Mc1201Tables.forSource(source).calls.containsKey("net/minecraft/world/level/block/entity/BannerPattern.ordinal()I"), source);
        }
        assertEquals("net/minecraft/world/item/ArmorItem$Type", switchMapOwner("1.20.1", "net/minecraft/world/item/ArmorItem$Type"));
    }

    private static String switchMapCall(String source, String type) {
        return migratedSwitchMap(source, type).name;
    }

    private static String switchMapOwner(String source, String type) {
        return migratedSwitchMap(source, type).owner;
    }

    private static org.objectweb.asm.tree.MethodInsnNode migratedSwitchMap(String source, String type) {
        org.objectweb.asm.tree.ClassNode node = new org.objectweb.asm.tree.ClassNode();
        node.version = org.objectweb.asm.Opcodes.V1_8;
        node.name = "mod/Own$1";
        node.superName = "java/lang/Object";
        var m = new org.objectweb.asm.tree.MethodNode(org.objectweb.asm.Opcodes.ACC_STATIC, "<clinit>", "()V", null, null);
        m.instructions.add(new org.objectweb.asm.tree.MethodInsnNode(org.objectweb.asm.Opcodes.INVOKESTATIC, type, "values", "()[L" + type + ";", false));
        m.instructions.add(new org.objectweb.asm.tree.InsnNode(org.objectweb.asm.Opcodes.ARRAYLENGTH));
        m.instructions.add(new org.objectweb.asm.tree.IntInsnNode(org.objectweb.asm.Opcodes.NEWARRAY, org.objectweb.asm.Opcodes.T_INT));
        m.instructions.add(new org.objectweb.asm.tree.FieldInsnNode(org.objectweb.asm.Opcodes.PUTSTATIC, node.name, "$SwitchMap$x", "[I"));
        m.instructions.add(new org.objectweb.asm.tree.InsnNode(org.objectweb.asm.Opcodes.RETURN));
        m.maxStack = 1;
        node.methods.add(m);
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(node);
        Mc1201Migration.apply(node, h, Mc1201Tables.forSource(source));
        for (var in : m.instructions) if (in instanceof org.objectweb.asm.tree.MethodInsnNode call) return call;
        throw new AssertionError("no call left");
    }

    /** A value the table does not know (a data pack's banner pattern, another mod's plant type) takes the default branch; a mod's own array lookup stays. */
    @Test
    void theLookupOfAFormerEnumIsBounded() {
        String banner = "net/minecraft/world/level/block/entity/BannerPattern";
        String plant = "legacyconnector/v1_20_1/net/minecraftforge/common/PlantType";
        for (String source : java.util.List.of("1.14.4", "1.15.2", "1.16.5", "1.17.1", "1.18.2")) assertEquals(java.util.List.of("ordinal", "at"), lookup(source, banner, true), source);
        for (String source : java.util.List.of("1.14.4", "1.15.2")) assertEquals(java.util.List.of("plantOrdinal", "at"), lookup(source, plant, true), source);
        assertEquals(java.util.List.of("ordinal"), lookup("1.16.5", banner, false));
        assertEquals(java.util.List.of("ordinal"), lookup("1.15.2", "net/minecraft/core/Direction", true));
    }

    private static java.util.List<String> lookup(String source, String type, boolean inSwitch) {
        org.objectweb.asm.tree.ClassNode node = new org.objectweb.asm.tree.ClassNode();
        node.version = org.objectweb.asm.Opcodes.V1_8;
        node.name = "mod/Own";
        node.superName = "java/lang/Object";
        var m = new org.objectweb.asm.tree.MethodNode(org.objectweb.asm.Opcodes.ACC_STATIC, "f", "(L" + type + ";)V", null, null);
        m.instructions.add(new org.objectweb.asm.tree.FieldInsnNode(org.objectweb.asm.Opcodes.GETSTATIC, "mod/Own$1", "$SwitchMap$x", "[I"));
        m.instructions.add(new org.objectweb.asm.tree.VarInsnNode(org.objectweb.asm.Opcodes.ALOAD, 0));
        m.instructions.add(new org.objectweb.asm.tree.MethodInsnNode(org.objectweb.asm.Opcodes.INVOKEVIRTUAL, type, "ordinal", "()I", false));
        m.instructions.add(new org.objectweb.asm.tree.InsnNode(org.objectweb.asm.Opcodes.IALOAD));
        var end = new org.objectweb.asm.tree.LabelNode();
        if (inSwitch) m.instructions.add(new org.objectweb.asm.tree.LookupSwitchInsnNode(end, new int[] {1}, new org.objectweb.asm.tree.LabelNode[] {end}));
        else m.instructions.add(new org.objectweb.asm.tree.InsnNode(org.objectweb.asm.Opcodes.POP));
        m.instructions.add(end);
        m.instructions.add(new org.objectweb.asm.tree.InsnNode(org.objectweb.asm.Opcodes.RETURN));
        m.maxStack = 2;
        m.maxLocals = 1;
        node.methods.add(m);
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(node);
        Mc1201Migration.apply(node, h, Mc1201Tables.forSource(source));
        java.util.List<String> out = new java.util.ArrayList<>();
        for (var in : m.instructions) if (in instanceof org.objectweb.asm.tree.MethodInsnNode call) out.add(call.name);
        return out;
    }
}
