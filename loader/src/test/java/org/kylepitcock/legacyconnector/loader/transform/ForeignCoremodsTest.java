package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * A 1.12.2 coremod's hook applied to the 1.7.10 release of the class it patches (Incorporeal's inventory wrap hook in 1.7.10 Botania's
 * {@code wrapInventory}): the hook takes an {@code InvWithLocation} where the 1.7.10 method's slot holds an {@code IInventory}.
 */
class ForeignCoremodsTest {
    private static final String HOOK = "own/Hooks";
    private static final Set<String> OWN = Set.of(HOOK);
    private static final Map<String, String> CLASSES = Map.of("api/InvWithLocation", "fill/InvWithLocation");
    private static final List<String[]> ADAPTERS = List.<String[]>of(new String[] {"net/minecraft/inventory/IInventory", "api/InvWithLocation", "fill/InvWithLocation", "of"});

    /** {@code m()}: slot 1 an IInventory (checkcast), slot 2 a spark (null); with {@code hook} calls inserted before the return. */
    private static byte[] target(boolean withHook, String hookDesc) {
        ClassNode c = new ClassNode();
        c.version = Opcodes.V1_6;
        c.access = Opcodes.ACC_PUBLIC;
        c.name = "mod/Handler";
        c.superName = "java/lang/Object";
        MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC, "m", "()V", null, null);
        m.instructions.add(new InsnNode(Opcodes.ACONST_NULL));
        m.instructions.add(new TypeInsnNode(Opcodes.CHECKCAST, "net/minecraft/inventory/IInventory"));
        m.instructions.add(new VarInsnNode(Opcodes.ASTORE, 1));
        m.instructions.add(new InsnNode(Opcodes.ACONST_NULL));
        m.instructions.add(new VarInsnNode(Opcodes.ASTORE, 2));
        if (withHook) {
            m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 1));
            m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 2));
            m.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, HOOK, "hook", hookDesc, false));
        }
        m.instructions.add(new InsnNode(Opcodes.RETURN));
        m.maxLocals = 3;
        m.maxStack = 2;
        c.methods.add(m);
        ClassWriter w = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        c.accept(w);
        return w.toByteArray();
    }

    private static List<String> code(byte[] bytes) {
        ClassNode n = new ClassNode();
        new ClassReader(bytes).accept(n, 0);
        List<String> out = new ArrayList<>();
        for (AbstractInsnNode i : n.methods.get(0).instructions.toArray()) {
            if (i instanceof MethodInsnNode mi) out.add(mi.owner + "." + mi.name + mi.desc);
        }
        return out;
    }

    @Test
    void aSlotOfTheOlderTypeIsAdaptedAndTheHookNamesTheFill() {
        String desc = "(Lapi/InvWithLocation;Lother/Spark;)V";
        var r = ForeignCoremods.check(target(false, desc), target(true, desc), OWN, CLASSES, ADAPTERS);
        assertNotNull(r.bytes(), r.why());
        assertEquals(List.of("fill/InvWithLocation.of(Ljava/lang/Object;)Lfill/InvWithLocation;", "own/Hooks.hook(Lfill/InvWithLocation;Lother/Spark;)V"),
                code(r.bytes()));
        assertTrue(r.why().contains("IInventory -> api/InvWithLocation"), r.why());
    }

    @Test
    void aSlotOfAnotherTypeWithoutAnAdapterLeavesTheClass() {
        String desc = "(Lapi/InvWithLocation;Lother/Spark;)V";
        var r = ForeignCoremods.check(target(false, desc), target(true, desc), OWN, CLASSES, List.of());
        assertNull(r.bytes());
        assertTrue(r.why().contains("slot 1 holds net/minecraft/inventory/IInventory"), r.why());
    }

    @Test
    void typesThisVersionHasArePassedAsTheyAre() {
        // the hook takes the very type the slot holds (the inhibitor hook: a List and the spark entity): nothing to adapt
        String desc = "(Lnet/minecraft/inventory/IInventory;Lother/Spark;)V";
        var r = ForeignCoremods.check(target(false, desc), target(true, desc), OWN, CLASSES, ADAPTERS);
        assertNotNull(r.bytes(), r.why());
        assertEquals(List.of("own/Hooks.hook(Lnet/minecraft/inventory/IInventory;Lother/Spark;)V"), code(r.bytes()));
    }

    @Test
    void slotTypesComeFromTheirStores() {
        ClassNode n = new ClassNode();
        new ClassReader(target(false, "()V")).accept(n, 0);
        assertEquals("net/minecraft/inventory/IInventory", ForeignCoremods.slotType(n.methods.get(0), 1, 0));
        assertNull(ForeignCoremods.slotType(n.methods.get(0), 2, 0)); // only ever null: unknown
    }
}
