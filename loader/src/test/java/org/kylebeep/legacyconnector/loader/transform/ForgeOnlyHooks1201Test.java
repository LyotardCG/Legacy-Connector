package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/** Methods Forge itself had added and NeoForge dropped: a mod's override is reached through the layer, with the real tables. */
class ForgeOnlyHooks1201Test implements Opcodes {
    private static final String MIGRATE = "org/kylebeep/legacyconnector/v1_20_1/migrate/";
    private static final String ITEM = "net/minecraft/world/item/Item", EFFECT = "net/minecraft/world/effect/MobEffect";
    private static final String BREAK = "(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/entity/player/Player;)Z";
    private static final String LIST = "()Ljava/util/List;";

    /** A class whose {@code name} answers with its super call, and a second method that calls {@code name} on a {@code owner}. */
    private static ClassNode overriding(String owner, String name, String desc, int args, int ret) {
        ClassNode n = new ClassNode();
        n.version = V17;
        n.access = ACC_PUBLIC;
        n.name = "test/Mod_" + name;
        n.superName = owner;
        MethodNode own = new MethodNode(ACC_PUBLIC, name, desc, null, null);
        call(own, INVOKESPECIAL, owner, name, desc, args, ret);
        n.methods.add(own);
        MethodNode other = new MethodNode(ACC_PUBLIC | ACC_STATIC, "other", "(L" + owner + ";" + desc.substring(1), null, null);
        call(other, INVOKEVIRTUAL, owner, name, desc, args, ret);
        n.methods.add(other);
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(n);
        Mc1201Migration.apply(n, h);
        return n;
    }

    private static void call(MethodNode m, int op, String owner, String name, String desc, int args, int ret) {
        for (int i = 0; i <= args; i++) m.instructions.add(new VarInsnNode(ALOAD, i));
        m.instructions.add(new MethodInsnNode(op, owner, name, desc, false));
        m.instructions.add(new InsnNode(ret));
        m.maxStack = m.maxLocals = args + 1;
    }

    private static MethodNode method(ClassNode n, String name) {
        for (MethodNode m : n.methods) if (m.name.equals(name)) return m;
        return null;
    }

    private static boolean calls(MethodNode m, String owner, String name) {
        for (AbstractInsnNode in : m.instructions) if (in instanceof MethodInsnNode c && c.owner.equals(owner) && c.name.equals(name)) return true;
        return false;
    }

    @Test
    void anItemsStartBreakIsReachedThroughTheInterface() {
        ClassNode n = overriding(ITEM, "onBlockStartBreak", BREAK, 3, IRETURN);
        assertTrue(n.interfaces.contains(MIGRATE + "StartBreak1201$Asked"));
        MethodNode own = method(n, "onBlockStartBreak");
        assertEquals(BREAK, own.desc);
        assertTrue(calls(own, MIGRATE + "StartBreak1201", "goesOn"), "the super call is Forge's default, never the override again");
        assertTrue(calls(method(n, "other"), MIGRATE + "StartBreak1201", "item"));
    }

    @Test
    void anEffectsCurativeItemsFillTheCures() {
        ClassNode n = overriding(EFFECT, "getCurativeItems", LIST, 0, ARETURN);
        assertTrue(n.interfaces.contains(MIGRATE + "Cures1201$Named"));
        MethodNode fill = method(n, "fillEffectCures");
        assertNotNull(fill);
        assertEquals("(Ljava/util/Set;Lnet/minecraft/world/effect/MobEffectInstance;)V", fill.desc);
        assertTrue(calls(fill, MIGRATE + "Cures1201", "fill"));
        MethodNode own = method(n, "getCurativeItems");
        assertTrue(calls(own, MIGRATE + "Cures1201", "milk"));
        assertFalse(calls(own, MIGRATE + "Cures1201", "ofEffect"));
        assertTrue(calls(method(n, "other"), MIGRATE + "Cures1201", "ofEffect"));
    }

    @Test
    void aBlockEntitysBoxIsAskedByTheRenderer() {
        String be = "net/minecraft/world/level/block/entity/BlockEntity", box = "()Lnet/minecraft/world/phys/AABB;";
        ClassNode n = overriding(be, "getRenderBoundingBox", box, 0, ARETURN);
        assertTrue(n.interfaces.contains(MIGRATE + "RenderBox1201$Own"));
        assertTrue(calls(method(n, "getRenderBoundingBox"), MIGRATE + "RenderBox1201", "standard"));
        assertTrue(calls(method(n, "other"), MIGRATE + "RenderBox1201", "of"));

        ClassNode renderer = new ClassNode();
        renderer.version = V17;
        renderer.access = ACC_PUBLIC;
        renderer.name = "test/MachineRenderer";
        renderer.superName = "java/lang/Object";
        renderer.interfaces.add("net/minecraft/client/renderer/blockentity/BlockEntityRenderer");
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(renderer);
        Mc1201Migration.apply(renderer, h);
        MethodNode asked = method(renderer, "getRenderBoundingBox");
        assertNotNull(asked);
        assertEquals("(L" + be + ";)Lnet/minecraft/world/phys/AABB;", asked.desc);
        assertTrue(calls(asked, MIGRATE + "RenderBox1201", "ofRenderer"));
    }

    @Test
    void aBlockWithLightOfItsPlaceSaysThatItChanges() {
        String light = "(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;)I";
        ClassNode n = overriding("net/minecraft/world/level/block/Block", "getLightEmission", light, 3, IRETURN);
        assertEquals(1, DynamicLight1201Pass.apply(n));
    }

    @Test
    void theLightOfA1165BlockIsAskedUnderItsNewName() {
        String light = "(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;)I";
        ClassNode n = new ClassNode();
        n.version = V17;
        n.access = ACC_PUBLIC;
        n.name = "test/Lamp";
        n.superName = "net/minecraft/world/level/block/Block";
        MethodNode own = new MethodNode(ACC_PUBLIC, "getLightValue", light, null, null);
        own.instructions.add(new InsnNode(ICONST_5));
        own.instructions.add(new InsnNode(IRETURN));
        own.maxStack = 1;
        own.maxLocals = 4;
        n.methods.add(own);
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(n);
        Mc1201Migration.apply(n, h, Mc1201Tables.loadChain(ForwardStage.chainFrom("1.16.5")));
        MethodNode asked = method(n, "getLightEmission");
        assertNotNull(asked);
        assertTrue(calls(asked, n.name, "getLightValue"));
        assertEquals(1, DynamicLight1201Pass.apply(n), "and it says that its light changes");
    }

    @Test
    void whoCanWearAnItemIsAskedAboutALivingEntity() {
        String head = "(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/EquipmentSlot;Lnet/minecraft/world/entity/";
        ClassNode n = overriding(ITEM, "canEquip", head + "Entity;)Z", 3, IRETURN);
        MethodNode bridge = null;
        for (MethodNode m : n.methods) if (m.name.equals("canEquip") && m.desc.equals(head + "LivingEntity;)Z")) bridge = m;
        assertNotNull(bridge);
        assertTrue(calls(bridge, n.name, "canEquip"));
    }
}
