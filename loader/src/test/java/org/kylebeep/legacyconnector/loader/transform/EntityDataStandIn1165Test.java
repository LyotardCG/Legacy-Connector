package org.kylebeep.legacyconnector.loader.transform;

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

/** A 1.16 mod's {@code SynchedEntityData} subclass that takes the place of a player's data and passes every call on to it. */
class EntityDataStandIn1165Test implements Opcodes {
    private static final String DATA = "net/minecraft/network/syncher/SynchedEntityData", ENTITY = "net/minecraft/world/entity/Entity", LIST = "()Ljava/util/List;";
    private static final String ITEM = "L" + DATA + "$DataItem;";

    private static List<String> calls(MethodNode m) {
        List<String> out = new ArrayList<>();
        for (AbstractInsnNode in : m.instructions) if (in instanceof MethodInsnNode c) out.add(c.owner.substring(c.owner.lastIndexOf('/') + 1) + "." + c.name + c.desc);
        return out;
    }

    private static MethodNode method(ClassNode n, String name, String desc) {
        return n.methods.stream().filter(m -> m.name.equals(name) && m.desc.equals(desc)).findFirst().orElseThrow();
    }

    private static ClassNode wrapper() {
        ClassNode n = new ClassNode();
        n.version = V1_8;
        n.access = ACC_PUBLIC;
        n.name = "test/Wrapper";
        n.superName = DATA;
        MethodNode init = new MethodNode(ACC_PUBLIC, "<init>", "(L" + ENTITY + ";)V", null, null);
        init.instructions.add(new VarInsnNode(ALOAD, 0));
        init.instructions.add(new VarInsnNode(ALOAD, 1));
        init.instructions.add(new MethodInsnNode(INVOKESPECIAL, DATA, "<init>", "(L" + ENTITY + ";)V", false));
        init.instructions.add(new InsnNode(RETURN));
        init.maxStack = init.maxLocals = 2;
        n.methods.add(init);
        n.methods.add(delegate("packDirty", LIST, ARETURN));
        n.methods.add(delegate("isEmpty", "()Z", IRETURN));
        MethodNode assign = delegate("assignValue", "(" + ITEM + ITEM + ")V", RETURN);
        assign.instructions.insertBefore(assign.instructions.getLast().getPrevious(), new VarInsnNode(ALOAD, 1));
        assign.instructions.insertBefore(assign.instructions.getLast().getPrevious(), new VarInsnNode(ALOAD, 2));
        assign.maxStack = assign.maxLocals = 3;
        n.methods.add(assign);
        return n;
    }

    private static MethodNode delegate(String name, String desc, int ret) {
        MethodNode m = new MethodNode(ACC_PUBLIC, name, desc, null, null);
        m.instructions.add(new VarInsnNode(ALOAD, 0));
        m.instructions.add(new FieldInsnNode(GETFIELD, "test/Wrapper", "parent", "L" + DATA + ";"));
        m.instructions.add(new MethodInsnNode(INVOKEVIRTUAL, DATA, name, desc, false));
        m.instructions.add(new InsnNode(ret));
        m.maxStack = m.maxLocals = 1;
        return m;
    }

    @Test
    void theSubclassSharesTheEntitysItemsAndAnswersWireValues() {
        for (String version : new String[] {"1.16.5", "1.19.2"}) {
            ClassNode n = wrapper();
            Mc1201Migration.apply(n, new Mc1201Hierarchy().add(n), Mc1201Tables.forSource(version));
            List<String> init = calls(method(n, "<init>", "(L" + ENTITY + ";)V"));
            assertTrue(init.contains("EntityDataShape1201.itemsOf(L" + ENTITY + ";)[" + ITEM), version + init);
            assertTrue(init.contains("SynchedEntityData.<init>(Lnet/minecraft/network/syncher/SyncedDataHolder;[" + ITEM + ")V"), version + init);
            assertEquals(List.of("EntityData1192.packDirty(L" + DATA + ";)Ljava/util/List;", "EntityData1192.wire(Ljava/util/List;)Ljava/util/List;"),
                    calls(method(n, "packDirty", LIST)), version);
            assertEquals(List.of("EntityDataShape1201.isEmpty(L" + DATA + ";)Z"), calls(method(n, "isEmpty", "()Z")), version);
            assertEquals(List.of("EntityData1192.assignValue(L" + DATA + ";" + ITEM + ITEM + ")V"), calls(method(n, "assignValue", "(" + ITEM + ITEM + ")V")), version);
        }
    }

    @Test
    void a1201SubclassKeepsItsDataValues() {
        ClassNode n = wrapper();
        Mc1201Migration.apply(n, new Mc1201Hierarchy().add(n), Mc1201Tables.forSource("1.20.1"));
        assertEquals(List.of("SynchedEntityData.packDirty" + LIST), calls(method(n, "packDirty", LIST)));
    }
}
