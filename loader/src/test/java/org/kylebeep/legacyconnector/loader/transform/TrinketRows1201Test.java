package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;
import org.objectweb.asm.tree.analysis.Analyzer;
import org.objectweb.asm.tree.analysis.BasicVerifier;

/** Fabric libraries in the 1.20.1 tables: a trinket's modifiers by slot id, and the four accessors of block properties whose types changed. */
class TrinketRows1201Test implements Opcodes {
    private static final String REF = "Ldev/emi/trinkets/api/SlotReference;", ID = "Lnet/minecraft/resources/ResourceLocation;", MAP = "Lcom/google/common/collect/Multimap;";
    private static final String HEAD = "(Lnet/minecraft/world/item/ItemStack;" + REF + "Lnet/minecraft/world/entity/LivingEntity;";
    private static final String OLD = HEAD + "Ljava/util/UUID;)" + MAP, NEW = HEAD + ID + ")" + MAP;
    private static final String HELPER = "org/kylebeep/legacyconnector/v1_20_1/migrate/AccessoryModifiers.";

    private static ClassNode type(String name, String superName, String... interfaces) {
        ClassNode n = new ClassNode();
        n.version = V17;
        n.access = ACC_PUBLIC;
        n.name = name;
        n.superName = superName;
        n.interfaces = new ArrayList<>(List.of(interfaces));
        return n;
    }

    private static MethodNode calls(int opcode, String owner, String name, String desc, boolean itf, String methodName, String methodDesc) {
        MethodNode m = new MethodNode(ACC_PUBLIC, methodName, methodDesc, null, null);
        int slot = opcode == INVOKESPECIAL ? 0 : 1;
        if (opcode == INVOKESPECIAL) m.instructions.add(new VarInsnNode(ALOAD, slot++));
        for (Type t : Type.getArgumentTypes(methodDesc)) {
            m.instructions.add(new VarInsnNode(t.getOpcode(ILOAD), slot));
            slot += t.getSize();
        }
        m.instructions.add(new MethodInsnNode(opcode, owner, name, desc, itf));
        m.instructions.add(new InsnNode(Type.getReturnType(desc).getOpcode(IRETURN)));
        m.maxLocals = slot;
        m.maxStack = 8;
        return m;
    }

    private static List<String> targets(MethodNode m) throws Exception {
        new Analyzer<>(new BasicVerifier()).analyzeAndComputeMaxs("my/mod/Ring", m);
        List<String> out = new ArrayList<>();
        for (AbstractInsnNode in : m.instructions) if (in instanceof MethodInsnNode c) out.add(c.owner + "." + c.name + c.desc);
        return out;
    }

    @Test
    void aTrinketAnswersForTheIdOfItsSlot() throws Exception {
        ClassNode item = type("dev/emi/trinkets/api/TrinketItem", "net/minecraft/world/item/Item", "dev/emi/trinkets/api/Trinket");
        ClassNode ring = type("my/mod/Ring", item.name);
        MethodNode own = calls(INVOKESPECIAL, item.name, "getModifiers", OLD, false, "getModifiers", OLD);
        ring.methods.add(own);
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(item);
        h.add(ring);
        Mc1201Migration.apply(ring, h);
        assertEquals(List.of(HELPER + "id(Ljava/util/UUID;)" + ID, item.name + ".getModifiers" + NEW, HELPER + "rawKeys(" + MAP + ")" + MAP), targets(own));
        MethodNode added = ring.methods.stream().filter(m -> m.name.equals("getModifiers") && m.desc.equals(NEW)).findFirst().orElseThrow();
        assertEquals(List.of(HELPER + "uuid(" + ID + ")Ljava/util/UUID;", "my/mod/Ring.getModifiers" + OLD, HELPER + "holderKeys(" + MAP + ")" + MAP), targets(added));
    }

    @Test
    void theSlotsUuidIsItsId() throws Exception {
        ClassNode n = type("my/mod/Ring", "java/lang/Object");
        MethodNode m = calls(INVOKESTATIC, "dev/emi/trinkets/api/SlotAttributes", "getUuid", "(" + REF + ")Ljava/util/UUID;", false, "uuid", "(" + REF + ")Ljava/util/UUID;");
        n.methods.add(m);
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(n);
        Mc1201Migration.apply(n, h);
        assertEquals(List.of("dev/emi/trinkets/api/SlotAttributes.getIdentifier(" + REF + ")" + ID, HELPER + "uuid(" + ID + ")Ljava/util/UUID;"), targets(m));
    }

    @Test
    void accessorsWithOtherTypesGoToTheLayer() throws Exception {
        String accessor = "net/fabricmc/fabric/mixin/object/builder/AbstractBlockSettingsAccessor";
        for (String[] row : new String[][] {{"getOffsetter", "()Ljava/util/Optional;"}, {"setOffsetter", "(Ljava/util/Optional;)V"}, {"getLootTableId", "()" + ID}, {"setLootTableId", "(" + ID + ")V"}}) {
            ClassNode n = type("my/mod/Ring", "java/lang/Object");
            MethodNode m = calls(INVOKEINTERFACE, accessor, row[0], row[1], true, "use", "(L" + accessor + ";" + row[1].substring(1));
            n.methods.add(m);
            Mc1201Hierarchy h = new Mc1201Hierarchy();
            h.add(n);
            Mc1201Migration.apply(n, h);
            List<String> to = targets(m);
            assertEquals(1, to.size());
            assertTrue(to.get(0).equals("org/kylebeep/legacyconnector/fabric/v1_20_1/FabricObjects." + row[0] + "(Ljava/lang/Object;" + row[1].substring(1)), to.get(0));
        }
    }
}
