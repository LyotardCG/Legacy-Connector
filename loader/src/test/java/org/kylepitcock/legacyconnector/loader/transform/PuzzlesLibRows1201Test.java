package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Handle;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.InvokeDynamicInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;

/** The PuzzlesLib 8 to 21.1 rows of the 1.20.1 tables (moved and renamed event fields, the reordered toss listener, the loader filter), on synthetic classes. */
class PuzzlesLibRows1201Test implements Opcodes {
    private static final String P = "fuzs/puzzleslib/api/";
    private static final String EI = "L" + P + "event/v1/core/EventInvoker;";
    private static final String ER = "L" + P + "event/v1/core/EventResult;";
    private static final String TOSS = P + "event/v1/entity/player/ItemEntityEvents$Toss";
    private static final String MANAGER = "org/kylepitcock/legacyconnector/v1_20_1/migrate/PuzzlesLibCompat$RegistryManager";

    private static ClassNode cls(String name) {
        ClassNode n = new ClassNode();
        n.version = V17;
        n.access = ACC_PUBLIC;
        n.name = name;
        n.superName = "java/lang/Object";
        return n;
    }

    private static MethodNode method(ClassNode n, int access, String name, String desc) {
        MethodNode m = new MethodNode(access, name, desc, null, null);
        n.methods.add(m);
        return m;
    }

    private static Mc1201Migration.Counts apply(ClassNode n) {
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(n);
        return Mc1201Migration.apply(n, h);
    }

    private static List<FieldInsnNode> fields(MethodNode m) {
        List<FieldInsnNode> out = new ArrayList<>();
        for (AbstractInsnNode in : m.instructions) if (in instanceof FieldInsnNode f) out.add(f);
        return out;
    }

    /** {@code LOAD_V2} is {@code LOAD} in 21.1, and the toss event (already renamed to {@code ItemEntityEvents$Toss} by lib-classes) moved to {@code ItemEntityEvents.TOSS}. */
    @Test
    void eventFieldsAreRenamedAndMovedToTheirNewClass() {
        ClassNode c = cls("test/Mod");
        MethodNode m = method(c, ACC_PUBLIC | ACC_STATIC, "events", "()V");
        m.instructions.add(new FieldInsnNode(GETSTATIC, P + "event/v1/entity/ServerEntityLevelEvents", "LOAD_V2", EI));
        m.instructions.add(new InsnNode(POP));
        m.instructions.add(new FieldInsnNode(GETSTATIC, TOSS, "EVENT", EI));
        m.instructions.add(new InsnNode(POP));
        m.instructions.add(new InsnNode(RETURN));
        assertEquals(2, apply(c).fields);
        List<FieldInsnNode> f = fields(m);
        assertEquals(P + "event/v1/entity/ServerEntityLevelEvents", f.get(0).owner);
        assertEquals("LOAD", f.get(0).name);
        assertEquals(P + "event/v1/entity/player/ItemEntityEvents", f.get(1).owner);
        assertEquals("TOSS", f.get(1).name);
        assertEquals(EI, f.get(1).desc);
    }

    /** A listener written as {@code (ItemEntity, Player)} gets an adapter of the 21.1 shape {@code (Player, ItemEntity)} that swaps the two back. */
    @Test
    void tossListenerLambdaGetsAnAdapterThatSwapsItsParameters() {
        String oldSam = "(Lnet/minecraft/world/entity/item/ItemEntity;Lnet/minecraft/world/entity/player/Player;)" + ER;
        String newSam = "(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/entity/item/ItemEntity;)" + ER;
        ClassNode c = cls("test/Mod");
        method(c, ACC_PRIVATE | ACC_STATIC, "onToss", oldSam).instructions.add(new InsnNode(ARETURN));
        MethodNode m = method(c, ACC_PUBLIC | ACC_STATIC, "make", "()L" + TOSS + ";");
        Handle bsm = new Handle(H_INVOKESTATIC, "java/lang/invoke/LambdaMetafactory", "metafactory",
                "(Ljava/lang/invoke/MethodHandles$Lookup;Ljava/lang/String;Ljava/lang/invoke/MethodType;Ljava/lang/invoke/MethodType;Ljava/lang/invoke/MethodHandle;"
                        + "Ljava/lang/invoke/MethodType;)Ljava/lang/invoke/CallSite;", false);
        Type sam = Type.getMethodType(oldSam);
        m.instructions.add(new InvokeDynamicInsnNode("onItemToss", "()L" + TOSS + ";", bsm, sam, new Handle(H_INVOKESTATIC, "test/Mod", "onToss", oldSam, false), sam));
        m.instructions.add(new InsnNode(ARETURN));
        apply(c);
        InvokeDynamicInsnNode indy = (InvokeDynamicInsnNode) m.instructions.getFirst();
        assertEquals(newSam, ((Type) indy.bsmArgs[0]).getDescriptor());
        Handle adapted = (Handle) indy.bsmArgs[1];
        assertEquals(newSam, adapted.getDesc());
        MethodNode adapter = null;
        for (MethodNode mn : c.methods) if (mn.name.equals(adapted.getName()) && mn.desc.equals(adapted.getDesc())) adapter = mn;
        assertNotNull(adapter);
        List<Integer> loads = new ArrayList<>();
        MethodInsnNode call = null;
        for (AbstractInsnNode in : adapter.instructions) {
            if (in instanceof VarInsnNode v && v.getOpcode() == ALOAD) loads.add(v.var);
            if (in instanceof MethodInsnNode mi) call = mi;
        }
        assertEquals(List.of(1, 0), loads, "the item entity (new parameter 1) first, then the player");
        assertNotNull(call);
        assertEquals("onToss", call.name);
        assertEquals(oldSam, call.desc);
    }

    /** {@code whenNotOn(ModLoader...)} names PuzzlesLib's loader enum, which the layer's stand-in cannot declare: a static helper takes it, cast back. */
    @Test
    void loaderFilterCallsGoToTheHelperAndAreCastBack() {
        String desc = "([L" + P + "core/v1/ModLoader;)L" + MANAGER + ";";
        ClassNode c = cls("test/Mod");
        MethodNode m = method(c, ACC_PUBLIC | ACC_STATIC, "filter", "(L" + MANAGER + ";[L" + P + "core/v1/ModLoader;)L" + MANAGER + ";");
        m.instructions.add(new VarInsnNode(ALOAD, 0));
        m.instructions.add(new VarInsnNode(ALOAD, 1));
        m.instructions.add(new MethodInsnNode(INVOKEINTERFACE, MANAGER, "whenNotOn", desc, true));
        m.instructions.add(new InsnNode(ARETURN));
        apply(c);
        MethodInsnNode call = null;
        for (AbstractInsnNode in : m.instructions) if (in instanceof MethodInsnNode mi) call = mi;
        assertNotNull(call);
        assertEquals(INVOKESTATIC, call.getOpcode());
        assertEquals("org/kylepitcock/legacyconnector/v1_20_1/migrate/PuzzlesLibCompat", call.owner);
        assertEquals("(Ljava/lang/Object;[Ljava/lang/Object;)Ljava/lang/Object;", call.desc);
        assertTrue(call.getNext() instanceof TypeInsnNode cast && cast.getOpcode() == CHECKCAST && cast.desc.equals(MANAGER));
    }

    /** {@code ModLoaderEnvironment.getModLoader()} answers PuzzlesLib's FORGE constant for a translated mod (a helper, cast back to the loader enum). */
    @Test
    void theModLoaderQueryGoesToTheHelper() {
        String env = P + "core/v1/ModLoaderEnvironment";
        String loader = P + "core/v1/ModLoader";
        ClassNode c = cls("test/Mod");
        MethodNode m = method(c, ACC_PUBLIC | ACC_STATIC, "loader", "()L" + loader + ";");
        m.instructions.add(new FieldInsnNode(GETSTATIC, env, "INSTANCE", "L" + env + ";"));
        m.instructions.add(new MethodInsnNode(INVOKEINTERFACE, env, "getModLoader", "()L" + loader + ";", true));
        m.instructions.add(new InsnNode(ARETURN));
        apply(c);
        MethodInsnNode call = null;
        for (AbstractInsnNode in : m.instructions) if (in instanceof MethodInsnNode mi) call = mi;
        assertNotNull(call);
        assertEquals("org/kylepitcock/legacyconnector/v1_20_1/migrate/PuzzlesLibCompat", call.owner);
        assertEquals("modLoader", call.name);
        assertTrue(call.getNext() instanceof TypeInsnNode cast && cast.getOpcode() == CHECKCAST && cast.desc.equals(loader));
    }
}
