package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * The bridges of the audit package "item and entity hooks" ({@code mc-bridges.tsv}, {@code mc-calls.tsv}): a mod class that overrides a 1.20.1 hook 1.21.1
 * removed or reshaped gets the 1.21.1-shaped method (or the interface the layer reads the old method through), with the real tables.
 */
class Hooks1201BridgeTest implements Opcodes {
    private static final String MIGRATE = "org/kylebeep/legacyconnector/v1_20_1/migrate/";
    private static final String STACK = "net/minecraft/world/item/ItemStack";
    private static final String LIVING = "net/minecraft/world/entity/LivingEntity";
    private static final String BLOCK_STATE = "Lnet/minecraft/world/level/block/state/BlockState;";
    private static final String MOB_TYPE = "L" + MIGRATE + "LegacyMobType;";

    private static ClassNode cls(String name, String sup) {
        ClassNode n = new ClassNode();
        n.version = V17;
        n.access = ACC_PUBLIC;
        n.name = name;
        n.superName = sup;
        return n;
    }

    private static MethodNode method(ClassNode n, int access, String name, String desc) {
        MethodNode m = new MethodNode(access, name, desc, null, null);
        n.methods.add(m);
        return m;
    }

    private static MethodNode declared(ClassNode node, String name, String desc) {
        for (MethodNode m : node.methods) if (m.name.equals(name) && m.desc.equals(desc)) return m;
        return null;
    }

    private static MethodInsnNode call(MethodNode m, String owner, String name) {
        for (AbstractInsnNode in : m.instructions) {
            if (in instanceof MethodInsnNode c && c.owner.equals(owner) && c.name.equals(name)) return c;
        }
        return null;
    }

    private static void apply(ClassNode... nodes) {
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        for (ClassNode n : nodes) h.add(n);
        for (ClassNode n : nodes) Mc1201Migration.apply(n, h);
    }

    private static ClassNode overriding(String owner, String name, String desc, int ret) {
        ClassNode node = cls("test/Mod_" + name, owner);
        MethodNode old = method(node, ACC_PUBLIC, name, desc);
        old.instructions.add(new InsnNode(ret == RETURN ? RETURN : ret == DRETURN ? DCONST_0 : ret == FRETURN ? FCONST_0 : ret == IRETURN ? ICONST_0 : ACONST_NULL));
        old.instructions.add(new InsnNode(ret));
        return node;
    }

    /** The bridge exists, has the 1.21.1 descriptor and calls the mod's old method on the receiver. */
    private static MethodNode bridge(ClassNode node, String newName, String newDesc, String oldName) {
        MethodNode bridge = declared(node, newName, newDesc);
        assertNotNull(bridge, newName + newDesc + " must be bridged");
        MethodInsnNode old = call(bridge, node.name, oldName);
        assertNotNull(old, "the bridge must call the mod's " + oldName);
        assertEquals(INVOKEVIRTUAL, old.getOpcode());
        return bridge;
    }

    /** #659: PostChain asks addPass with the filter flag while it loads; a chain with passes of its own was never asked and its shader kept its defaults. */
    @Test
    void aPostChainsOwnPassesAreMadeWhileItLoads() {
        String chain = "net/minecraft/client/renderer/PostChain";
        String target = "Lcom/mojang/blaze3d/pipeline/RenderTarget;";
        String pass = "Lnet/minecraft/client/renderer/PostPass;";
        String old = "(Ljava/lang/String;" + target + target + ")" + pass;
        String now = "(Ljava/lang/String;" + target + target + "Z)" + pass;
        ClassNode node = cls("test/OwnChain", chain);
        MethodNode add = method(node, ACC_PUBLIC, "addPass", old);
        for (int i = 0; i < 4; i++) add.instructions.add(new VarInsnNode(ALOAD, i));
        add.instructions.add(new MethodInsnNode(INVOKESPECIAL, chain, "addPass", old, false));
        add.instructions.add(new InsnNode(ARETURN));
        add.maxStack = 4;
        add.maxLocals = 4;
        apply(node);
        bridge(node, "addPass", now, "addPass");
        // its super call reaches the game's method, not the bridge
        MethodInsnNode up = call(declared(node, "addPass", old), chain, "addPass");
        assertNotNull(up);
        assertEquals(INVOKESPECIAL, up.getOpcode());
        assertEquals(now, up.desc);
    }

    @Test
    void anEatOverrideAnswersTheThreeArgumentMethodAndItsSuperCallKeepsGoingUp() {
        String level = "Lnet/minecraft/world/level/Level;";
        String old = "(" + level + "L" + STACK + ";)L" + STACK + ";";
        String now = "(" + level + "L" + STACK + ";Lnet/minecraft/world/food/FoodProperties;)L" + STACK + ";";
        ClassNode node = cls("test/FakePlayer", LIVING);
        MethodNode eat = method(node, ACC_PUBLIC, "eat", old);
        eat.instructions.add(new org.objectweb.asm.tree.VarInsnNode(ALOAD, 0));
        eat.instructions.add(new org.objectweb.asm.tree.VarInsnNode(ALOAD, 1));
        eat.instructions.add(new org.objectweb.asm.tree.VarInsnNode(ALOAD, 2));
        eat.instructions.add(new MethodInsnNode(INVOKESPECIAL, LIVING, "eat", old, false));
        eat.instructions.add(new InsnNode(ARETURN));
        eat.maxStack = 3;
        eat.maxLocals = 3;
        apply(node);
        // LivingEntity.eat(Level, ItemStack) is final in 1.21.1: the override is set aside, the three-argument method calls it
        assertNull(declared(node, "eat", old));
        assertEquals("mcc$disabled$eat", eat.name);
        MethodNode bridge = bridge(node, "eat", now, "mcc$disabled$eat");
        assertEquals(old, call(bridge, node.name, "mcc$disabled$eat").desc);
        // its super call goes to the super class's three-argument method (never back through the bridge), with the food the final method asks for
        MethodInsnNode sup = call(eat, LIVING, "eat");
        assertEquals(INVOKESPECIAL, sup.getOpcode());
        assertEquals(now, sup.desc);
        MethodInsnNode food = call(eat, MIGRATE + "MiscCompat", "foodOf");
        assertNotNull(food);
        assertEquals("(L" + LIVING + ";L" + STACK + ";)Lnet/minecraft/world/food/FoodProperties;", food.desc);
    }

    @Test
    void aBlockModelSubclassBakingItsOwnQuadsIsAskedThroughTheFiveArgumentBake() {
        String model = "net/minecraft/client/renderer/block/model/BlockModel";
        String head = "(Lnet/minecraft/client/resources/model/ModelBaker;L" + model + ";Ljava/util/function/Function;Lnet/minecraft/client/resources/model/ModelState;";
        String ret = ")Lnet/minecraft/client/resources/model/BakedModel;";
        String old = head + "Lnet/minecraft/resources/ResourceLocation;Z" + ret, now = head + "Z" + ret;
        ClassNode node = cls("test/OwnQuadsModel", model);
        MethodNode bake = method(node, ACC_PUBLIC, "bake", old);
        // a fallback to the vanilla bake: super.bake(baker, owner, sprites, state, location, guiLight)
        for (int i = 0; i <= 5; i++) bake.instructions.add(new VarInsnNode(ALOAD, i));
        bake.instructions.add(new VarInsnNode(ILOAD, 6));
        bake.instructions.add(new MethodInsnNode(INVOKESPECIAL, model, "bake", old, false));
        bake.instructions.add(new InsnNode(ARETURN));
        bake.maxStack = 7;
        bake.maxLocals = 7;
        apply(node);
        // 1.21.1's bakery calls the five-argument bake: it reaches the model's own, with the owner model's name as the location 1.20.1 passed
        MethodNode bridge = bridge(node, "bake", now, "bake");
        assertEquals(old, call(bridge, node.name, "bake").desc);
        MethodInsnNode name = call(bridge, MIGRATE + "MixinTargetClientCompat", "modelNameOf");
        assertNotNull(name, "the location must be the owner model's name");
        assertEquals("(L" + model + ";)Lnet/minecraft/resources/ResourceLocation;", name.desc);
        // the model's super call goes to BlockModel's own five-argument bake, never back through the bridge
        MethodInsnNode sup = call(bake, model, "bake");
        assertEquals(INVOKESPECIAL, sup.getOpcode());
        assertEquals(now, sup.desc);
    }

    @Test
    void getUseDurationGainsTheUserParameterTheOldMethodDoesNotTake() {
        ClassNode node = overriding("net/minecraft/world/item/Item", "getUseDuration", "(L" + STACK + ";)I", IRETURN);
        apply(node);
        MethodNode bridge = bridge(node, "getUseDuration", "(L" + STACK + ";L" + LIVING + ";)I", "getUseDuration");
        assertEquals("(L" + STACK + ";)I", call(bridge, node.name, "getUseDuration").desc);
    }

    @Test
    void isCorrectToolForDropsDropsTheStack() {
        ClassNode node = overriding("net/minecraft/world/item/Item", "isCorrectToolForDrops", "(" + BLOCK_STATE + ")Z", IRETURN);
        apply(node);
        MethodNode bridge = bridge(node, "isCorrectToolForDrops", "(L" + STACK + ";" + BLOCK_STATE + ")Z", "isCorrectToolForDrops");
        // the state is the second new parameter (slot 2)
        boolean loadsState = false;
        for (AbstractInsnNode in : bridge.instructions) if (in instanceof VarInsnNode v && v.getOpcode() == ALOAD && v.var == 2) loadsState = true;
        assertTrue(loadsState);
    }

    @Test
    void rarityOverrideIsReachedThroughAnInterface() {
        ClassNode node = overriding("net/minecraft/world/item/Item", "getRarity", "(L" + STACK + ";)Lnet/minecraft/world/item/Rarity;", ARETURN);
        apply(node);
        assertTrue(node.interfaces.contains(MIGRATE + "LegacyRaritySource"));
        assertTrue((declared(node, "getRarity", "(L" + STACK + ";)Lnet/minecraft/world/item/Rarity;").access & ACC_PUBLIC) != 0);
    }

    @Test
    void attributeModifierOverrideBecomesTheStackSensitiveMethodAnsweredByTheHelper() {
        String old = "(Lnet/minecraft/world/entity/EquipmentSlot;)Lcom/google/common/collect/Multimap;";
        ClassNode node = overriding("net/minecraft/world/item/Item", "getDefaultAttributeModifiers", old, ARETURN);
        apply(node);
        assertTrue(node.interfaces.contains(MIGRATE + "LegacyAttributeSource"));
        String shaped = "(L" + STACK + ";)Lnet/minecraft/world/item/component/ItemAttributeModifiers;";
        MethodNode bridge = declared(node, "getDefaultAttributeModifiers", shaped);
        assertNotNull(bridge);
        MethodInsnNode helper = call(bridge, MIGRATE + "OverrideHooks1201", "itemAttributes");
        assertNotNull(helper);
        assertEquals("(Ljava/lang/Object;L" + STACK + ";)Lnet/minecraft/world/item/component/ItemAttributeModifiers;", helper.desc);
    }

    @Test
    void stackAttributeOverrideStaysCallableAndItsSuperCallDoesNotReenterIt() {
        String desc = "(Lnet/minecraft/world/entity/EquipmentSlot;L" + STACK + ";)Lcom/google/common/collect/Multimap;";
        ClassNode node = cls("test/StackAttributes", "net/minecraft/world/item/Item");
        MethodNode old = method(node, ACC_PUBLIC, "getAttributeModifiers", desc);
        old.instructions.add(new VarInsnNode(ALOAD, 0));
        old.instructions.add(new VarInsnNode(ALOAD, 1));
        old.instructions.add(new VarInsnNode(ALOAD, 2));
        old.instructions.add(new MethodInsnNode(INVOKESPECIAL, node.superName, old.name, desc, false));
        old.instructions.add(new InsnNode(ARETURN));
        MethodNode query = method(node, ACC_PUBLIC | ACC_STATIC, "query", "(L" + node.name + ";" + desc.substring(1));
        query.instructions.add(new VarInsnNode(ALOAD, 0));
        query.instructions.add(new VarInsnNode(ALOAD, 1));
        query.instructions.add(new VarInsnNode(ALOAD, 2));
        query.instructions.add(new MethodInsnNode(INVOKEVIRTUAL, node.name, old.name, desc, false));
        query.instructions.add(new InsnNode(ARETURN));

        apply(node);

        assertTrue(node.interfaces.contains(MIGRATE + "LegacyStackAttributeSource"));
        assertNotNull(declared(node, "getAttributeModifiers", desc));
        assertNotNull(call(old, MIGRATE + "MiddleCompat", "superAttributeModifiers"));
        assertNull(call(old, MIGRATE + "MiddleCompat", "getAttributeModifiers"));
        assertNotNull(call(query, node.name, "getAttributeModifiers"));
    }

    @Test
    void legacyItemColorRegistrationsUseTheOpaqueHandlerAdapter() {
        String desc = "(Lnet/minecraft/client/color/item/ItemColor;[Lnet/minecraft/world/level/ItemLike;)V";
        for (String owner : new String[]{"net/minecraft/client/color/item/ItemColors",
                "net/neoforged/neoforge/client/event/RegisterColorHandlersEvent$Item"}) {
            ClassNode node = cls("test/Colors", "java/lang/Object");
            MethodNode register = method(node, ACC_PUBLIC | ACC_STATIC, "register", "(L" + owner + ";" + desc.substring(1));
            register.instructions.add(new VarInsnNode(ALOAD, 0));
            register.instructions.add(new VarInsnNode(ALOAD, 1));
            register.instructions.add(new VarInsnNode(ALOAD, 2));
            register.instructions.add(new MethodInsnNode(INVOKEVIRTUAL, owner, "register", desc, false));
            register.instructions.add(new InsnNode(RETURN));

            apply(node);

            MethodInsnNode adapter = call(register, MIGRATE + "ClientCompat", "registerItemColor");
            assertNotNull(adapter);
            assertEquals(INVOKESTATIC, adapter.getOpcode());
            assertEquals("(L" + owner + ";" + desc.substring(1), adapter.desc);
        }
    }

    @Test
    void mobTypeFeedsHealAndHarmInversionAndStaysReachable() {
        ClassNode node = overriding(LIVING, "getMobType", "()" + MOB_TYPE, ARETURN);
        apply(node);
        MethodNode bridge = bridge(node, "isInvertedHealAndHarm", "()Z", "getMobType");
        MethodInsnNode adapter = call(bridge, MIGRATE + "OverrideHooks1201", "invertsHealAndHarm");
        assertNotNull(adapter);
        assertEquals("(" + MOB_TYPE + ")Z", adapter.desc);
        assertTrue(node.interfaces.contains(MIGRATE + "LegacyMobTypeSource"));
    }

    @Test
    void ridingOffsetsStayReachable() {
        ClassNode passengers = overriding("net/minecraft/world/entity/Entity", "getPassengersRidingOffset", "()D", DRETURN);
        apply(passengers);
        assertTrue(passengers.interfaces.contains(MIGRATE + "LegacyPassengerOffsetSource"));

        ClassNode mine = overriding("net/minecraft/world/entity/Entity", "getMyRidingOffset", "()D", DRETURN);
        apply(mine);
        assertTrue(mine.interfaces.contains(MIGRATE + "LegacyMyRidingOffsetSource"));
    }

    @Test
    void lerpToLosesTheTeleportFlagTheOldMethodWantsBack() {
        ClassNode node = overriding("net/minecraft/world/entity/Entity", "lerpTo", "(DDDFFIZ)V", RETURN);
        apply(node);
        MethodNode bridge = bridge(node, "lerpTo", "(DDDFFI)V", "lerpTo");
        assertNotNull(call(bridge, MIGRATE + "OverrideHooks1201", "teleportFlag"));
        assertEquals("(DDDFFIZ)V", call(bridge, node.name, "lerpTo").desc);
    }

    @Test
    void ignoreExplosionAndExperienceRewardAndRaidBuffsAndLeashAreBridged() {
        ClassNode explosion = overriding("net/minecraft/world/entity/Entity", "ignoreExplosion", "()Z", IRETURN);
        apply(explosion);
        bridge(explosion, "ignoreExplosion", "(Lnet/minecraft/world/level/Explosion;)Z", "ignoreExplosion");

        ClassNode xp = overriding(LIVING, "getExperienceReward", "()I", IRETURN);
        apply(xp);
        bridge(xp, "getBaseExperienceReward", "()I", "getExperienceReward");

        ClassNode raider = overriding("net/minecraft/world/entity/raid/Raider", "applyRaidBuffs", "(IZ)V", RETURN);
        apply(raider);
        MethodNode buffs = bridge(raider, "applyRaidBuffs", "(Lnet/minecraft/server/level/ServerLevel;IZ)V", "applyRaidBuffs");
        assertEquals("(IZ)V", call(buffs, raider.name, "applyRaidBuffs").desc);

        String player = "Lnet/minecraft/world/entity/player/Player;";
        ClassNode leash = overriding("net/minecraft/world/entity/Mob", "canBeLeashed", "(" + player + ")Z", IRETURN);
        apply(leash);
        assertTrue(leash.interfaces.contains(MIGRATE + "LegacyLeashSource"));
        MethodNode leashBridge = declared(leash, "canBeLeashed", "()Z");
        assertNotNull(leashBridge);
        assertEquals("(Ljava/lang/Object;)Z", call(leashBridge, MIGRATE + "OverrideHooks1201", "legacyCanBeLeashed").desc);
    }

    @Test
    void superCallsOfTheBridgedHooksDoNotDispatchBackIntoTheOverride() {
        ClassNode node = cls("test/Zombie2", "net/minecraft/world/entity/monster/Zombie");
        MethodNode mobType = method(node, ACC_PUBLIC, "getMobType", "()" + MOB_TYPE);
        mobType.instructions.add(new VarInsnNode(ALOAD, 0));
        mobType.instructions.add(new MethodInsnNode(INVOKESPECIAL, "net/minecraft/world/entity/monster/Zombie", "getMobType", "()" + MOB_TYPE, false));
        mobType.instructions.add(new InsnNode(ARETURN));
        MethodNode offset = method(node, ACC_PUBLIC, "getMyRidingOffset", "()D");
        offset.instructions.add(new VarInsnNode(ALOAD, 0));
        offset.instructions.add(new MethodInsnNode(INVOKESPECIAL, "net/minecraft/world/entity/monster/Zombie", "getMyRidingOffset", "()D", false));
        offset.instructions.add(new InsnNode(DRETURN));

        apply(node);

        assertNotNull(call(mobType, MIGRATE + "MiscCompat", "superMobType"));
        assertNull(call(mobType, MIGRATE + "MiscCompat", "getMobType"));
        assertNotNull(call(offset, MIGRATE + "OldBody1201", "superMyRidingOffset"));
    }

    @Test
    void canBeHurtByGainsTheStack() {
        String source = "Lnet/minecraft/world/damagesource/DamageSource;";
        ClassNode node = overriding("net/minecraft/world/item/Item", "canBeHurtBy", "(" + source + ")Z", IRETURN);
        apply(node);
        bridge(node, "canBeHurtBy", "(L" + STACK + ";" + source + ")Z", "canBeHurtBy");
    }

    @Test
    void aPlainEntitysEyeHeightOverrideFeedsTheDimensions() {
        String pose = "Lnet/minecraft/world/entity/Pose;";
        String dims = "Lnet/minecraft/world/entity/EntityDimensions;";
        ClassNode node = overriding("net/minecraft/world/entity/Entity", "getEyeHeight", "(" + pose + dims + ")F", FRETURN);
        apply(node);
        assertTrue(node.interfaces.contains(MIGRATE + "LegacyEyeHeightSource")); // EntityOldBody1201Mixin asks it wherever the dimensions are read
    }
}
