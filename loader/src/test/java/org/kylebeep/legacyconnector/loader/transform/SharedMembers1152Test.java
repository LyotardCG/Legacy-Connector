package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/** Members of 1.14 and 1.15 many mods share: Optional answers of the DataFixerUpper, map colours, hoppers, game rules, the light coordinates of 1.14's GLX. */
class SharedMembers1152Test {
    private static final String BLOCK = "net/minecraft/world/level/block/Block";
    private static final String COLOR_ARGS = "(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;";
    private static final String COLOR = "Lnet/minecraft/world/level/material/MapColor;";
    private static final String HOPPER = "net/minecraft/world/level/block/entity/Hopper";
    private static final String SHAPE = "Lnet/minecraft/world/phys/shapes/VoxelShape;";

    private static ClassNode node(String superName, String... interfaces) {
        ClassNode node = new ClassNode();
        node.version = Opcodes.V1_8;
        node.access = Opcodes.ACC_PUBLIC;
        node.name = "mod/Own";
        node.superName = superName;
        node.interfaces.addAll(List.of(interfaces));
        return node;
    }

    private static MethodNode method(ClassNode node, String name, String desc, AbstractInsnNode... body) {
        MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC, name, desc, null, null);
        for (AbstractInsnNode in : body) m.instructions.add(in);
        m.maxStack = 12;
        m.maxLocals = 12;
        node.methods.add(m);
        return m;
    }

    private static void migrate(ClassNode node, String source) {
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(node);
        Mc1201Migration.apply(node, h, Mc1201Tables.forSource(source));
    }

    /** The calls {@code insn} becomes in a mod of that version. */
    private static List<String> calls(String source, AbstractInsnNode insn) {
        ClassNode node = node("java/lang/Object");
        MethodNode m = method(node, "f", "()V", insn, new InsnNode(Opcodes.RETURN));
        migrate(node, source);
        return Arrays.stream(m.instructions.toArray()).filter(i -> i instanceof MethodInsnNode)
                .map(i -> ((MethodInsnNode) i).owner.replaceAll(".*/", "") + "." + ((MethodInsnNode) i).name).toList();
    }

    private static MethodInsnNode virtual(String owner, String name, String desc) {
        return new MethodInsnNode(Opcodes.INVOKEVIRTUAL, owner, name, desc, false);
    }

    @Test
    void optionalAnswersOfDynamics() {
        for (String source : List.of("1.14.4", "1.15.2")) {
            assertTrue(calls(source, virtual("com/mojang/serialization/OptionalDynamic", "map", "(Ljava/util/function/Function;)Ljava/util/Optional;")).contains("Members1152.map"));
            assertTrue(calls(source, virtual("com/mojang/serialization/Dynamic", "asString", "()Ljava/util/Optional;")).contains("Members1152.asString"));
            assertTrue(calls(source, new MethodInsnNode(Opcodes.INVOKESTATIC, "com/mojang/datafixers/DSL", "nilType", "()Lcom/mojang/datafixers/types/Type;", false))
                    .contains("DSL.emptyPartType"));
        }
    }

    @Test
    void aBlocksOwnMapColorAnswersForgesQuestion() {
        for (String source : List.of("1.14.4", "1.15.2")) {
            ClassNode node = node(BLOCK);
            method(node, "getMapColor", COLOR_ARGS + ")" + COLOR, new InsnNode(Opcodes.ACONST_NULL), new InsnNode(Opcodes.ARETURN));
            migrate(node, source);
            assertTrue(node.methods.stream().anyMatch(m -> m.name.equals("getMapColor") && m.desc.equals(COLOR_ARGS + COLOR + ")" + COLOR)), source);
            assertTrue(calls(source, virtual(BLOCK, "getMapColor", COLOR_ARGS + ")" + COLOR)).contains("Members1152.mapColor"), source);
        }
    }

    /** The game's own {@code addModifier} is private and forgets the modifier at the next save; from 1.16 on a mod has two methods to choose from. (The classes have their new names here.) */
    @Test
    void attributeModifiersGoWhereTheirFlagIsRead() {
        String at = "net/minecraft/world/entity/ai/attributes/", mod = "L" + at + "AttributeModifier;";
        for (String source : List.of("1.13.2", "1.14.4", "1.15.2")) {
            for (String owner : List.of("AttributeInstance")) {
                assertEquals(List.of("Modifiers1152.addModifier"), calls(source, virtual(at + owner, "addModifier", "(" + mod + ")V")), source + owner);
            }
            for (String owner : List.of("AttributeMap")) {
                assertEquals(List.of("Modifiers1152.addModifiers"), calls(source, virtual(at + owner, "addAttributeModifiers", "(Lcom/google/common/collect/Multimap;)V")),
                        source + owner);
            }
            assertEquals(List.of("Modifiers1152.setSerialize"), calls(source, virtual(at + "AttributeModifier", "setSerialize", "(Z)" + mod)), source);
            assertEquals(List.of("Modifiers1152.isSerializable"), calls(source, virtual(at + "AttributeModifier", "isSerializable", "()Z")), source);
        }
        assertEquals(List.of("LegacyAttributeModifier1201.addPermanent"), calls("1.16.5", virtual(at + "AttributeInstance", "addPermanentModifier", "(" + mod + ")V")));
    }

    /** {@code class Own extends AttributeModifier { Own() { super(name, 1, op); setSerialize(false); } }}: the super call stays a constructor call. */
    @Test
    void aModsOwnModifierClassSetsTheFlagInItsConstructor() {
        String modifier = "net/minecraft/world/entity/ai/attributes/AttributeModifier", ctor = "(Ljava/lang/String;DL" + modifier + "$Operation;)V";
        for (String source : List.of("1.14.4", "1.15.2")) {
            ClassNode node = node(modifier);
            MethodNode m = method(node, "<init>", "()V", new MethodInsnNode(Opcodes.INVOKESPECIAL, modifier, "<init>", ctor, false),
                    virtual("mod/Own", "setSerialize", "(Z)L" + modifier + ";"), new InsnNode(Opcodes.RETURN));
            migrate(node, source);
            assertEquals(List.of("AttributeModifier.<init>", "Modifiers1152.setSerialize"), Arrays.stream(m.instructions.toArray()).filter(i -> i instanceof MethodInsnNode)
                    .map(i -> ((MethodInsnNode) i).owner.replaceAll(".*/", "") + "." + ((MethodInsnNode) i).name).toList(), source);
        }
    }

    @Test
    void hoppers() {
        for (String source : List.of("1.14.4", "1.15.2", "1.16.5", "1.17.1", "1.18.2", "1.19.2", "1.20.1")) {
            ClassNode node = node("java/lang/Object", HOPPER);
            method(node, "getSuckShape", "()" + SHAPE, new InsnNode(Opcodes.ACONST_NULL), new InsnNode(Opcodes.ARETURN));
            migrate(node, source);
            assertTrue(node.methods.stream().anyMatch(m -> m.name.equals("getSuckAabb") && m.desc.equals("()Lnet/minecraft/world/phys/AABB;")), source);
            assertTrue(calls(source, new FieldInsnNode(Opcodes.GETSTATIC, HOPPER, "SUCK", SHAPE)).contains("HopperShapes1201.suck"), source);
        }
        assertTrue(calls("1.15.2", new MethodInsnNode(Opcodes.INVOKEINTERFACE, HOPPER, "getLevel", "()Lnet/minecraft/world/level/Level;", true)).contains("HopperShapes1201.level"));
    }

    @Test
    void namesOnlyForge28AndItsRendererHad() {
        assertEquals(List.of("GlFixed1165.lastBrightnessX"), calls("1.14.4", new FieldInsnNode(Opcodes.GETSTATIC, "com/mojang/blaze3d/platform/GLX", "lastBrightnessX", "F")));
        String holder = "net/minecraft/world/InteractionResultHolder";
        for (String source : List.of("1.13.2", "1.14.4")) {
            assertTrue(calls(source, new MethodInsnNode(Opcodes.INVOKESTATIC, holder, "newResult", "(Lnet/minecraft/world/InteractionResult;Ljava/lang/Object;)L" + holder + ";", false))
                    .contains("Entity1132.newResult"), source);
        }
    }

    @Test
    void gameRulesAndMayInteract() {
        String rules = "net/minecraft/world/level/GameRules";
        assertEquals(List.of("Members1152.miscCategory", "GameRules.register"), calls("1.15.2", new MethodInsnNode(Opcodes.INVOKESTATIC, rules, "register",
                "(Ljava/lang/String;L" + rules + "$Type;)L" + rules + "$Key;", false)));
        assertEquals(List.of("Level.mayInteract"), calls("1.15.2", virtual("net/minecraft/world/level/Level", "canMineBlockBody",
                "(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/core/BlockPos;)Z")));
    }

    @Test
    void anEntitysOwnWaterCheckIsAskedAndItsSuperCallStays() {
        String entity = "net/minecraft/world/entity/Entity";
        String now = "updateInWaterStateAndDoFluidPushing";
        for (String source : List.of("1.14.4", "1.15.2")) {
            ClassNode node = node(entity);
            method(node, "updateInWaterState", "()Z", new org.objectweb.asm.tree.VarInsnNode(Opcodes.ALOAD, 0),
                    new MethodInsnNode(Opcodes.INVOKESPECIAL, entity, "updateInWaterState", "()Z", false), new InsnNode(Opcodes.IRETURN));
            migrate(node, source);
            assertTrue(node.methods.stream().anyMatch(m -> m.name.equals(now) && m.desc.equals("()Z")), source);
            assertTrue(node.methods.stream().flatMap(m -> Arrays.stream(m.instructions.toArray())).anyMatch(i -> i instanceof MethodInsnNode mi
                    && mi.getOpcode() == Opcodes.INVOKESPECIAL && mi.owner.equals(entity) && mi.name.equals(now)), source);
            assertEquals(List.of("Members1152.updateInWaterState"), calls(source, virtual("net/minecraft/world/entity/player/Player", "updateInWaterState", "()Z")), source);
        }
    }

    @Test
    void rayCastsAlongTheMotion() {
        String util = "net/minecraft/world/entity/projectile/ProjectileUtil";
        String e = "Lnet/minecraft/world/entity/Entity;";
        assertEquals(List.of("Raycasts1152.forwards"), calls("1.15.2", new MethodInsnNode(Opcodes.INVOKESTATIC, util, "forwardsRaycast",
                "(" + e + "ZZ" + e + "Lnet/minecraft/world/level/ClipContext$Block;)Lnet/minecraft/world/phys/HitResult;", false)));
        assertEquals(List.of("Raycasts1152.hitResult"), calls("1.14.4", new MethodInsnNode(Opcodes.INVOKESTATIC, util, "getHitResult",
                "(" + e + "Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;Lnet/minecraft/world/level/ClipContext$Block;Z)Lnet/minecraft/world/phys/HitResult;", false)));
    }

    @Test
    void theConfigurationOfAConfiguredSurfaceBuilder() {
        String c = "org/kylebeep/legacyconnector/v1_16_5/migrate/ConfiguredSurfaceBuilder1165";
        assertEquals(List.of("ConfiguredSurfaceBuilder1165.config"), calls("1.15.2", virtual(c, "getSurfaceBuilderConfiguration",
                "()Lorg/kylebeep/legacyconnector/v1_16_5/migrate/SurfaceBuilderConfiguration1165;")));
    }

    @Test
    void theEntityOfAPlayerEventInForge28() {
        for (String source : List.of("1.13.2", "1.14.4")) {
            assertEquals("getEntity", Forge1201Transformer.forgeMembers(source).get("net/minecraftforge/event/entity/player/PlayerInteractEvent$RightClickBlock.getEntityPlayer"),
                    source);
        }
    }

    private static final String TAGS = "()Lorg/kylebeep/legacyconnector/v1_17_1/migrate/TagCollection1171;";

    /** A renamed method of the game read as a method reference ({@code FluidTags::getCollection}), like the direct call. */
    @Test
    void aMethodReferenceFollowsTheMemberRows() {
        org.objectweb.asm.Handle factory = new org.objectweb.asm.Handle(Opcodes.H_INVOKESTATIC, "java/lang/invoke/LambdaMetafactory", "metafactory",
                "(Ljava/lang/invoke/MethodHandles$Lookup;Ljava/lang/String;Ljava/lang/invoke/MethodType;Ljava/lang/invoke/MethodType;"
                        + "Ljava/lang/invoke/MethodHandle;Ljava/lang/invoke/MethodType;)Ljava/lang/invoke/CallSite;", false);
        org.objectweb.asm.Type any = org.objectweb.asm.Type.getMethodType("()Ljava/lang/Object;");
        var reference = new org.objectweb.asm.tree.InvokeDynamicInsnNode("get", "()Ljava/util/function/Supplier;", factory, any,
                new org.objectweb.asm.Handle(Opcodes.H_INVOKESTATIC, "net/minecraft/tags/FluidTags", "getCollection", TAGS, false),
                org.objectweb.asm.Type.getMethodType(TAGS));
        ClassNode node = node("java/lang/Object");
        method(node, "f", "()V", reference, new InsnNode(Opcodes.POP), new InsnNode(Opcodes.RETURN));
        migrate(node, "1.14.4");
        assertEquals("fluidAllTags", ((org.objectweb.asm.Handle) reference.bsmArgs[1]).getName());
        assertEquals(List.of("Tags1171.fluidAllTags"), calls("1.14.4",
                new MethodInsnNode(Opcodes.INVOKESTATIC, "net/minecraft/tags/FluidTags", "getCollection", TAGS, false)));
    }

    /** 1.14's evaluators take a LevelReader: the game's prepare reaches a mod's own, and its super call the game's. */
    @Test
    void anEvaluatorIsPreparedWithALevel() {
        String evaluator = "net/minecraft/world/level/pathfinder/NodeEvaluator";
        String old = "(Lnet/minecraft/world/level/LevelReader;Lnet/minecraft/world/entity/Mob;)V";
        String now = "(Lnet/minecraft/world/level/PathNavigationRegion;Lnet/minecraft/world/entity/Mob;)V";
        ClassNode node = node(evaluator);
        MethodNode own = method(node, "prepare", old, new org.objectweb.asm.tree.VarInsnNode(Opcodes.ALOAD, 0),
                new org.objectweb.asm.tree.VarInsnNode(Opcodes.ALOAD, 1), new org.objectweb.asm.tree.VarInsnNode(Opcodes.ALOAD, 2),
                new MethodInsnNode(Opcodes.INVOKESPECIAL, evaluator, "prepare", old, false), new InsnNode(Opcodes.RETURN));
        migrate(node, "1.14.4");
        assertTrue(node.methods.stream().anyMatch(m -> m.name.equals("prepare") && m.desc.equals(now)));
        assertTrue(Arrays.stream(own.instructions.toArray()).anyMatch(i -> i instanceof MethodInsnNode c && c.getOpcode() == Opcodes.INVOKESPECIAL
                && c.name.equals("prepare") && c.desc.equals(now)));
    }

    @Test
    void partsOfAListWidgetDrawInTheFrame() {
        String list = "net/minecraft/client/gui/components/AbstractSelectionList";
        for (String source : List.of("1.13.2", "1.14.4", "1.15.2")) {
            assertEquals(List.of("GuiLists1165.renderList"), calls(source, virtual(list, "renderListItems", "(IIIIF)V")));
            assertTrue(calls(source, virtual(list, "renderDecorations", "(II)V")).contains("Gui1152.graphics"));
        }
    }
}
