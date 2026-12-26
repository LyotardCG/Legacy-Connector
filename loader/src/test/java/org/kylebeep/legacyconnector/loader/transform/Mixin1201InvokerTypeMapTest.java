package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.Type;

/**
 * ATM8 client run 15: a 1.19.2 mixin invoker of the protected {@code ElementsModel.addQuads(context, builder, ModelBakery, sprites, state, location)}.
 * 1.21.1's method takes a ModelBaker and no location; the invoker is re-declared for it, the old parameters of the same type carried by position, the
 * baker supplied by the layer (the baker of the bake in progress), the bakery and the location dropped.
 */
class Mixin1201InvokerTypeMapTest {
    private static final String OLD = "(Lnet/neoforged/neoforge/client/model/geometry/IGeometryBakingContext;Lnet/neoforged/neoforge/client/model/IModelBuilder;"
            + "Lnet/minecraft/client/resources/model/ModelBakery;Ljava/util/function/Function;Lnet/minecraft/client/resources/model/ModelState;"
            + "Lnet/minecraft/resources/ResourceLocation;)V";
    private static final String NEW = "(Lnet/neoforged/neoforge/client/model/geometry/IGeometryBakingContext;Lnet/neoforged/neoforge/client/model/IModelBuilder;"
            + "Lnet/minecraft/client/resources/model/ModelBaker;Ljava/util/function/Function;Lnet/minecraft/client/resources/model/ModelState;)V";

    @Test
    void addQuadsOfTheForge43ShapeGetsTheBakerSupplied() {
        String[] supply = new String[5];
        int[] from = Mixin1201.typeMap(Type.getArgumentTypes(OLD), Type.getArgumentTypes(NEW), supply);
        assertArrayEquals(new int[] {0, 1, -1, 3, 4}, from);
        assertEquals("org/kylebeep/legacyconnector/v1_19_2/client/model/Bakery1192.baker", supply[2]);
    }

    @Test
    void aNewParameterWithoutSupplierIsNoMatch() {
        String[] supply = new String[2];
        assertNull(Mixin1201.typeMap(Type.getArgumentTypes("(I)V"), Type.getArgumentTypes("(ILnet/minecraft/core/BlockPos;)V"), supply));
    }

    /**
     * An invoker of the protected {@code LivingEntityRenderer.setupRotations(entity, pose, bob, yRot, partialTick)}: 1.21.1 added a scale. The bridge row carries
     * the old parameters; the scale comes from the call table's own row for the method ({@code RoundCompat.defaultScale@4}, from the partial tick).
     */
    @Test
    void setupRotationsGetsItsScaleFromTheCallRow() {
        String target = "net/minecraft/client/renderer/entity/LivingEntityRenderer";
        String old = "(Lnet/minecraft/world/entity/LivingEntity;Lcom/mojang/blaze3d/vertex/PoseStack;FFF)V";
        org.objectweb.asm.tree.MethodNode m = new org.objectweb.asm.tree.MethodNode(org.objectweb.asm.Opcodes.ACC_PUBLIC | org.objectweb.asm.Opcodes.ACC_ABSTRACT,
                "callSetupRotations", old, null, null);
        org.objectweb.asm.tree.AnnotationNode a = new org.objectweb.asm.tree.AnnotationNode("Lorg/spongepowered/asm/mixin/gen/Invoker;");
        a.values = new java.util.ArrayList<>(java.util.List.of("value", "setupRotations"));
        m.visibleAnnotations = new java.util.ArrayList<>(java.util.List.of(a));
        Mixin1201.Stats st = new Mixin1201.Stats();
        org.junit.jupiter.api.Assertions.assertTrue(Mixin1201.reshapeBridgedInvoker(m, target, "m/AccessorLivingEntityRenderer", st, Mc1201Tables.get(), new Mc1201Hierarchy()));
        assertEquals("(Lnet/minecraft/world/entity/LivingEntity;Lcom/mojang/blaze3d/vertex/PoseStack;FFFF)V", m.desc);
        Mixin1201.Reshaped r = st.reshapedInvokers.get("m/AccessorLivingEntityRenderer.callSetupRotations" + old);
        assertArrayEquals(new int[] {0, 1, 2, 3, 4, -1}, r.from());
        assertEquals("org/kylebeep/legacyconnector/v1_20_1/migrate/RoundCompat.defaultScale@4", r.supply()[5]);
    }

    private static org.objectweb.asm.tree.MethodNode invoker(int access, String name, String desc, String target) {
        org.objectweb.asm.tree.MethodNode m = new org.objectweb.asm.tree.MethodNode(access, name, desc, null, null);
        org.objectweb.asm.tree.AnnotationNode a = new org.objectweb.asm.tree.AnnotationNode("Lorg/spongepowered/asm/mixin/gen/Invoker;");
        if (target != null) a.values = new java.util.ArrayList<>(java.util.List.of("value", target));
        m.visibleAnnotations = new java.util.ArrayList<>(java.util.List.of(a));
        if ((access & org.objectweb.asm.Opcodes.ACC_ABSTRACT) == 0) {
            m.instructions.add(new org.objectweb.asm.tree.InsnNode(org.objectweb.asm.Opcodes.ACONST_NULL));
            m.instructions.add(new org.objectweb.asm.tree.InsnNode(org.objectweb.asm.Opcodes.ATHROW));
        }
        return m;
    }

    /**
     * A 1.19.2 library's invoker of the protected {@code AbstractContainerScreen.renderSlot(PoseStack, Slot)} (1.21.1: GuiGraphics, Slot): the call
     * table's plain in-place row gives the graphics from the pose stack ({@code Gui1192.graphics@0}), so the invoker keeps a target instead of
     * being removed (a caller in another mod failed with NoSuchMethodError while a container screen drew).
     */
    @Test
    void renderSlotInvokerGetsItsGraphicsFromThePlainCallRow() {
        String old = "(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/world/inventory/Slot;)V";
        var m = invoker(org.objectweb.asm.Opcodes.ACC_PUBLIC | org.objectweb.asm.Opcodes.ACC_ABSTRACT, "callRenderSlot", old, null);
        Mixin1201.Stats st = new Mixin1201.Stats();
        org.junit.jupiter.api.Assertions.assertTrue(Mixin1201.reshapeBridgedInvoker(m, "net/minecraft/client/gui/screens/inventory/AbstractContainerScreen",
                "m/AbstractContainerScreenAccessor", st, Mc1201Tables.forSource("1.19.2"), new Mc1201Hierarchy()));
        assertEquals("(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/world/inventory/Slot;)V", m.desc);
        Mixin1201.Reshaped r = st.reshapedInvokers.get("m/AbstractContainerScreenAccessor.callRenderSlot" + old);
        assertArrayEquals(new int[] {-1, 1}, r.from());
        assertEquals("org/kylebeep/legacyconnector/v1_19_2/migrate/Gui1192.graphics@0", r.supply()[0]);
    }

    /**
     * The same invoker in a library's accessor, called from another jar of the set (a 1.19.2 addon calling its library's {@code callRenderSlot}): the
     * peer scan carries the reshape through the library's ClassInfo, so the addon's call goes through the bridge with the 1.21.1 descriptor too.
     */
    @Test
    void aPeerJarsReshapedInvokerReachesTheCallingJar() {
        String screen = "net/minecraft/client/gui/screens/inventory/AbstractContainerScreen";
        String old = "(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/world/inventory/Slot;)V";
        org.objectweb.asm.tree.ClassNode accessor = new org.objectweb.asm.tree.ClassNode();
        accessor.version = org.objectweb.asm.Opcodes.V17;
        accessor.access = org.objectweb.asm.Opcodes.ACC_PUBLIC | org.objectweb.asm.Opcodes.ACC_INTERFACE | org.objectweb.asm.Opcodes.ACC_ABSTRACT;
        accessor.name = "lib/mixin/ScreenAccessor";
        accessor.superName = "java/lang/Object";
        org.objectweb.asm.tree.AnnotationNode mixin = new org.objectweb.asm.tree.AnnotationNode("Lorg/spongepowered/asm/mixin/Mixin;");
        mixin.values = new java.util.ArrayList<>(java.util.List.of("value", java.util.List.of(Type.getObjectType(screen))));
        accessor.invisibleAnnotations = new java.util.ArrayList<>(java.util.List.of(mixin));
        accessor.methods.add(invoker(org.objectweb.asm.Opcodes.ACC_PUBLIC | org.objectweb.asm.Opcodes.ACC_ABSTRACT, "callRenderSlot", old, null));

        var info = new org.kylebeep.legacyconnector.loader.shim.ClassInfo(accessor.name, "java/lang/Object", java.util.List.of(), accessor.access);
        Forge1201Transformer.peerMixinStandIns(accessor, info, Mc1201Tables.forSource("1.19.2"), new Mc1201Hierarchy());
        assertEquals(old, accessor.methods.get(0).desc, "the peer's own class is only read");

        org.objectweb.asm.tree.ClassNode caller = new org.objectweb.asm.tree.ClassNode();
        caller.name = "addon/Handler";
        org.objectweb.asm.tree.MethodNode draw = new org.objectweb.asm.tree.MethodNode(org.objectweb.asm.Opcodes.ACC_PUBLIC, "draw", "()V", null, null);
        draw.instructions.add(new org.objectweb.asm.tree.MethodInsnNode(org.objectweb.asm.Opcodes.INVOKEINTERFACE, accessor.name, "callRenderSlot", old, true));
        caller.methods.add(draw);
        Mixin1201.Stats st = new Mixin1201.Stats();
        Forge1201Transformer.peerStandIns(java.util.List.of(caller), java.util.Set.of(caller.name), java.util.Map.of(accessor.name, info), st);
        Mixin1201.Reshaped r = st.reshapedInvokers.get(accessor.name + ".callRenderSlot" + old);
        org.junit.jupiter.api.Assertions.assertNotNull(r, "the calling jar knows the reshape");
        assertEquals("(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/world/inventory/Slot;)V", r.newDesc());
        assertArrayEquals(new int[] {-1, 1}, r.from());
        assertEquals("org/kylebeep/legacyconnector/v1_19_2/migrate/Gui1192.graphics@0", r.supply()[0]);
        assertNull(r.supply()[1]);
    }

    /**
     * An invoker of the private {@code ModelPart.compile(pose, consumer, light, overlay, r, g, b, a)}: 1.21.1 takes one packed colour. The colour comes from
     * the four old floats ({@code ClientCompat.packColor@4+5+6+7}), and a call of the invoker with its old descriptor goes through a bridge that packs it.
     */
    @Test
    void modelPartCompileInvokerPacksTheColour() {
        String pose = "(Lcom/mojang/blaze3d/vertex/PoseStack$Pose;Lcom/mojang/blaze3d/vertex/VertexConsumer;";
        String old = pose + "IIFFFF)V";
        var m = invoker(org.objectweb.asm.Opcodes.ACC_PUBLIC | org.objectweb.asm.Opcodes.ACC_ABSTRACT, "invokeCompile", old, "compile");
        Mixin1201.Stats st = new Mixin1201.Stats();
        org.junit.jupiter.api.Assertions.assertTrue(Mixin1201.reshapeBridgedInvoker(m, "net/minecraft/client/model/geom/ModelPart", "m/ModelPartInvoker", st,
                Mc1201Tables.get(), new Mc1201Hierarchy()));
        assertEquals(pose + "III)V", m.desc);
        Mixin1201.Reshaped r = st.reshapedInvokers.get("m/ModelPartInvoker.invokeCompile" + old);
        assertArrayEquals(new int[] {0, 1, 2, 3, -1}, r.from());
        assertEquals("org/kylebeep/legacyconnector/v1_20_1/migrate/ClientCompat.packColor@4+5+6+7", r.supply()[4]);
        assertEquals(r.newDesc(), Mixin1201.Reshaped.decode(r.encode()).newDesc());
        assertArrayEquals(r.supply(), Mixin1201.Reshaped.decode(r.encode()).supply());

        org.objectweb.asm.tree.ClassNode caller = new org.objectweb.asm.tree.ClassNode();
        caller.version = org.objectweb.asm.Opcodes.V17;
        caller.access = org.objectweb.asm.Opcodes.ACC_PUBLIC;
        caller.name = "mod/Layer";
        caller.superName = "java/lang/Object";
        org.objectweb.asm.tree.MethodNode draw = new org.objectweb.asm.tree.MethodNode(org.objectweb.asm.Opcodes.ACC_PUBLIC, "draw", "(Lm/ModelPartInvoker;)V", null, null);
        draw.instructions.add(new org.objectweb.asm.tree.VarInsnNode(org.objectweb.asm.Opcodes.ALOAD, 1));
        draw.instructions.add(new org.objectweb.asm.tree.InsnNode(org.objectweb.asm.Opcodes.ACONST_NULL));
        draw.instructions.add(new org.objectweb.asm.tree.InsnNode(org.objectweb.asm.Opcodes.ACONST_NULL));
        draw.instructions.add(new org.objectweb.asm.tree.InsnNode(org.objectweb.asm.Opcodes.ICONST_0));
        draw.instructions.add(new org.objectweb.asm.tree.InsnNode(org.objectweb.asm.Opcodes.ICONST_0));
        for (int i = 0; i < 4; i++) draw.instructions.add(new org.objectweb.asm.tree.InsnNode(org.objectweb.asm.Opcodes.FCONST_1));
        draw.instructions.add(new org.objectweb.asm.tree.MethodInsnNode(org.objectweb.asm.Opcodes.INVOKEINTERFACE, "m/ModelPartInvoker", "invokeCompile", old, true));
        draw.instructions.add(new org.objectweb.asm.tree.InsnNode(org.objectweb.asm.Opcodes.RETURN));
        caller.methods.add(draw);
        assertEquals(1, Mixin1201.redirectReshapedInvokers(java.util.List.of(caller), st));
        org.objectweb.asm.tree.MethodNode bridge = caller.methods.get(1);
        boolean packs = false;
        for (var in : bridge.instructions) {
            if (in instanceof org.objectweb.asm.tree.MethodInsnNode mi && mi.name.equals("packColor")) {
                packs = mi.desc.equals("(FFFF)I");
            }
        }
        org.junit.jupiter.api.Assertions.assertTrue(packs, "the bridge packs the four floats");
        org.objectweb.asm.ClassWriter w = new org.objectweb.asm.ClassWriter(org.objectweb.asm.ClassWriter.COMPUTE_MAXS);
        caller.accept(w);
        org.objectweb.asm.tree.ClassNode back = new org.objectweb.asm.tree.ClassNode();
        new org.objectweb.asm.ClassReader(w.toByteArray()).accept(back, 0);
        for (var x : back.methods) org.junit.jupiter.api.Assertions.assertDoesNotThrow(() -> new org.objectweb.asm.tree.analysis.Analyzer<>(
                new org.objectweb.asm.tree.analysis.BasicVerifier()).analyze(back.name, x));
    }

    /** 1.20.1's clouds were built into a BufferBuilder; 1.21.1's private {@code buildClouds} takes the tesselator: the builder's tesselator is passed. */
    @Test
    void buildCloudsGetsTheBuildersTesselator() {
        String old = "(Lorg/kylebeep/legacyconnector/v1_20_1/migrate/CompatBufferBuilder;DDDLnet/minecraft/world/phys/Vec3;)Lcom/mojang/blaze3d/vertex/MeshData;";
        var m = invoker(org.objectweb.asm.Opcodes.ACC_PUBLIC | org.objectweb.asm.Opcodes.ACC_ABSTRACT, "callBuildClouds", old, null);
        Mixin1201.Stats st = new Mixin1201.Stats();
        org.junit.jupiter.api.Assertions.assertTrue(Mixin1201.reshapeBridgedInvoker(m, "net/minecraft/client/renderer/LevelRenderer", "m/LevelRendererAccessor", st,
                Mc1201Tables.get(), new Mc1201Hierarchy()));
        assertEquals("(Lcom/mojang/blaze3d/vertex/Tesselator;DDDLnet/minecraft/world/phys/Vec3;)Lcom/mojang/blaze3d/vertex/MeshData;", m.desc);
        Mixin1201.Reshaped r = st.reshapedInvokers.get("m/LevelRendererAccessor.callBuildClouds" + old);
        assertArrayEquals(new int[] {-1, 1, 2, 3, 4}, r.from());
        assertEquals("org/kylebeep/legacyconnector/v1_20_1/migrate/CompatBufferBuilder.tesselatorOf@0", r.supply()[0]);
    }

    /** 1.19.2 {@code @Accessor("atlasSet")} of the model bakery: 1.21.1's atlases are the model manager's; the accessor reads them through the helper. */
    @Test
    void bakeryAtlasSetAccessorReadsTheManagersAtlases() {
        String desc = "()Lnet/minecraft/client/resources/model/AtlasSet;";
        var m = new org.objectweb.asm.tree.MethodNode(org.objectweb.asm.Opcodes.ACC_PUBLIC | org.objectweb.asm.Opcodes.ACC_ABSTRACT, "getSpriteAtlasManager", desc, null, null);
        var a = new org.objectweb.asm.tree.AnnotationNode("Lorg/spongepowered/asm/mixin/gen/Accessor;");
        a.values = new java.util.ArrayList<>(java.util.List.of("value", "atlasSet"));
        m.invisibleAnnotations = new java.util.ArrayList<>(java.util.List.of(a));
        Mixin1201.Stats st = new Mixin1201.Stats();
        org.junit.jupiter.api.Assertions.assertTrue(Mixin1201.standInRemovedInstanceAccessor(m, "net/minecraft/client/resources/model/ModelBakery", "m/ModelBakeryAccessor", st,
                Mc1201Tables.forSource("1.19.2")));
        assertEquals("org/kylebeep/legacyconnector/v1_19_2/migrate/ClientGaps1192|getAtlasSet|(Lnet/minecraft/client/resources/model/ModelBakery;)Lnet/minecraft/client/resources/model/AtlasSet;",
                st.instanceStandIns.get("m/ModelBakeryAccessor.getSpriteAtlasManager" + desc));
    }

    /** 1.19.2's {@code EntityLoot} (gone in 1.19.3) is the layer's stand-in class, so run-time subclasses load. */
    @Test
    void entityLootIsTheStandIn() {
        assertEquals("org/kylebeep/legacyconnector/v1_19_2/migrate/EntityLoot1192", Mc1201Tables.forSource("1.19.2").classes.get("net/minecraft/data/loot/EntityLoot"));
    }

    /** Forge 1.20.1's instance {@code AbstractFurnaceBlockEntity.canBurn}: 1.21.1's is static with other parameters; the invoker calls the layer's helper. */
    @Test
    void furnaceCanBurnInvokerCallsTheHelper() {
        String desc = "(Lnet/minecraft/core/RegistryAccess;Lnet/minecraft/world/item/crafting/Recipe;Lnet/minecraft/core/NonNullList;I)Z";
        var m = invoker(org.objectweb.asm.Opcodes.ACC_PUBLIC | org.objectweb.asm.Opcodes.ACC_ABSTRACT, "callCanBurn", desc, null);
        Mixin1201.Stats st = new Mixin1201.Stats();
        org.junit.jupiter.api.Assertions.assertTrue(Mixin1201.standInRemovedInstanceInvoker(m, "net/minecraft/world/level/block/entity/AbstractFurnaceBlockEntity",
                "m/FurnaceAccessor", st, Mc1201Tables.get(), new Mc1201Hierarchy()));
        String stand = st.instanceStandIns.get("m/FurnaceAccessor.callCanBurn" + desc);
        org.junit.jupiter.api.Assertions.assertTrue(stand.startsWith("org/kylebeep/legacyconnector/v1_20_1/migrate/ReshapedInvokers1201|furnaceCanBurn|"), stand);
    }

    /**
     * Botania's (1.18.2) {@code AccessorLivingEntity.callCreateLootContext(boolean, DamageSource)}: 1.20 builds the parameters inside dropFromLootTable. The
     * call row spells out its receiver-first helper descriptor; the invoker takes that row (ATM7 client run 19: a soft link threw in the drop event).
     */
    @Test
    void createLootContextInvokerTakesTheRowWithAnExplicitHelperDescriptor() {
        String desc = "(ZLnet/minecraft/world/damagesource/DamageSource;)Lorg/kylebeep/legacyconnector/v1_19_2/migrate/LegacyLootContextBuilder1192;";
        var m = invoker(org.objectweb.asm.Opcodes.ACC_PUBLIC | org.objectweb.asm.Opcodes.ACC_ABSTRACT, "callCreateLootContext", desc, null);
        Mixin1201.Stats st = new Mixin1201.Stats();
        org.junit.jupiter.api.Assertions.assertTrue(Mixin1201.standInRemovedInstanceInvoker(m, "net/minecraft/world/entity/LivingEntity",
                "m/AccessorLivingEntity", st, Mc1201Tables.forSource("1.18.2"), new Mc1201Hierarchy()));
        assertEquals("org/kylebeep/legacyconnector/v1_19_2/migrate/Loot1192|entityLootContext|(Lnet/minecraft/world/entity/LivingEntity;"
                + desc.substring(1), st.instanceStandIns.get("m/AccessorLivingEntity.callCreateLootContext" + desc));
    }

    /**
     * Ars Nouveau's (1.18.2) {@code ExpInvokerMixin.an_getExperienceReward(Player)} on {@code LivingEntity} (1.18.2 found it by its descriptor; 1.21.1
     * has no such method): the call table has rows only for virtual and super calls; an invoker call is virtual, so it takes the virtual row.
     */
    @Test
    void experienceRewardInvokerTakesTheVirtualRow() {
        String desc = "(Lnet/minecraft/world/entity/player/Player;)I";
        var m = invoker(org.objectweb.asm.Opcodes.ACC_PUBLIC | org.objectweb.asm.Opcodes.ACC_ABSTRACT, "an_getExperienceReward", desc, "getExperienceReward");
        Mixin1201.Stats st = new Mixin1201.Stats();
        org.junit.jupiter.api.Assertions.assertTrue(Mixin1201.standInRemovedInstanceInvoker(m, "net/minecraft/world/entity/LivingEntity", "m/ExpInvokerMixin", st,
                Mc1201Tables.forSource("1.18.2"), new Mc1201Hierarchy()));
        assertEquals("org/kylebeep/legacyconnector/v1_16_5/migrate/EntityAi1165|experienceReward|(Lnet/minecraft/world/entity/LivingEntity;"
                + "Lnet/minecraft/world/entity/player/Player;)I", st.instanceStandIns.get("m/ExpInvokerMixin.an_getExperienceReward" + desc));
    }

    /**
     * Supplementaries' (1.16.5) {@code MineshaftAccessor.callGetPlanksBlock()} on the package-private {@code MineshaftPieces.MineShaftPiece}: 1.18 moved
     * the planks to the mineshaft type. The helper takes the public super class {@code StructurePiece}; the invoker calls it with that descriptor (the
     * world generation of the ATM6 run stopped at the first mineshaft on a soft link).
     */
    @Test
    void mineshaftPlanksInvokerCallsTheHelperWithAWiderReceiver() {
        String desc = "()Lnet/minecraft/world/level/block/state/BlockState;";
        var m = invoker(org.objectweb.asm.Opcodes.ACC_PUBLIC | org.objectweb.asm.Opcodes.ACC_ABSTRACT, "callGetPlanksBlock", desc, "getPlanksBlock");
        Mixin1201.Stats st = new Mixin1201.Stats();
        org.junit.jupiter.api.Assertions.assertTrue(Mixin1201.standInRemovedInstanceInvoker(m,
                "net/minecraft/world/level/levelgen/structure/structures/MineshaftPieces$MineShaftPiece", "m/MineshaftAccessor", st,
                Mc1201Tables.forSource("1.16.5"), new Mc1201Hierarchy()));
        assertEquals("org/kylebeep/legacyconnector/v1_16_5/migrate/Mineshaft1165|getPlanksBlock|(Lnet/minecraft/world/level/levelgen/structure/StructurePiece;)"
                + "Lnet/minecraft/world/level/block/state/BlockState;", st.instanceStandIns.get("m/MineshaftAccessor.callGetPlanksBlock" + desc));
        // an unrelated receiver is not taken
        org.junit.jupiter.api.Assertions.assertFalse(Mixin1201.receiverWidened("(Lnet/minecraft/world/entity/Entity;)V", "(Lnet/minecraft/world/level/block/Block;)V",
                "net/minecraft/world/level/block/Block", new Mc1201Hierarchy()));
    }

    /** 1.20.1's {@code RenderChunk.beginLayer(BufferBuilder)}: the section has no such method in 1.21.1; the invoker starts the buffer through the helper. */
    @Test
    void beginLayerInvokerCallsTheHelper() {
        String desc = "(Lorg/kylebeep/legacyconnector/v1_20_1/migrate/CompatBufferBuilder;)V";
        var m = invoker(org.objectweb.asm.Opcodes.ACC_PUBLIC | org.objectweb.asm.Opcodes.ACC_ABSTRACT, "invokeBeginLayer", desc, null);
        Mixin1201.Stats st = new Mixin1201.Stats();
        org.junit.jupiter.api.Assertions.assertTrue(Mixin1201.standInRemovedInstanceInvoker(m, "net/minecraft/client/renderer/chunk/SectionRenderDispatcher$RenderSection",
                "m/RenderChunkAccess", st, Mc1201Tables.get(), new Mc1201Hierarchy()));
        String stand = st.instanceStandIns.get("m/RenderChunkAccess.invokeBeginLayer" + desc);
        org.junit.jupiter.api.Assertions.assertTrue(stand.startsWith("org/kylebeep/legacyconnector/v1_20_1/migrate/ReshapedInvokers1201|beginLayer|"), stand);
    }

    /** The host has {@code GameRules.register} too, but refuses a name the game took since: a mod's invoker asks the helper. */
    @Test
    void gameRuleInvokerAsksTheHelperFirst() {
        String desc = "(Ljava/lang/String;Lnet/minecraft/world/level/GameRules$Category;Lnet/minecraft/world/level/GameRules$Type;)Lnet/minecraft/world/level/GameRules$Key;";
        var m = invoker(org.objectweb.asm.Opcodes.ACC_PUBLIC | org.objectweb.asm.Opcodes.ACC_STATIC, "callRegister", desc, null);
        org.junit.jupiter.api.Assertions.assertTrue(Mixin1201.standInRemovedStaticMember(m, "net/minecraft/world/level/GameRules", "m/GameRulesAccessor", new Mixin1201.Stats(),
                Mc1201Tables.forSource("1.18.2")));
        java.util.List<String> calls = new java.util.ArrayList<>();
        for (var in : m.instructions) if (in instanceof org.objectweb.asm.tree.MethodInsnNode mi) calls.add(mi.owner + "." + mi.name + mi.desc);
        assertEquals(java.util.List.of("org/kylebeep/legacyconnector/v1_20_1/migrate/LaterNames1201.gameRule" + desc), calls);
    }

    /** The codec types' {@code register(name, codec)} (1.20.5: a map codec): a mod's invoker of a private one asks the helper, in every stage. */
    @Test
    void codecTypeRegisterInvokersCallTheHelper() {
        String[][] types = {{"feature/trunkplacers/TrunkPlacerType", "trunkPlacer"}, {"feature/foliageplacers/FoliagePlacerType", "foliagePlacer"},
                {"feature/treedecorators/TreeDecoratorType", "treeDecorator"}, {"placement/PlacementModifierType", "placementModifier"}};
        for (String source : new String[] {"1.16.5", "1.18.2", "1.19.2", "1.20.1"}) for (String[] t : types) {
            String owner = "net/minecraft/world/level/levelgen/" + t[0];
            String desc = "(Ljava/lang/String;Lcom/mojang/serialization/Codec;)L" + owner + ";";
            var m = invoker(org.objectweb.asm.Opcodes.ACC_PUBLIC | org.objectweb.asm.Opcodes.ACC_STATIC, "register", desc, "register");
            org.junit.jupiter.api.Assertions.assertTrue(Mixin1201.standInRemovedStaticMember(m, owner, "m/TypeMixin", new Mixin1201.Stats(),
                    source.equals("1.20.1") ? Mc1201Tables.get() : Mc1201Tables.forSource(source)), source + " " + owner);
            java.util.List<String> calls = new java.util.ArrayList<>();
            for (var in : m.instructions) if (in instanceof org.objectweb.asm.tree.MethodInsnNode mi) calls.add(mi.owner + "." + mi.name + mi.desc);
            assertEquals(java.util.List.of("org/kylebeep/legacyconnector/v1_20_1/migrate/CodecTypes1201." + t[1] + desc), calls);
        }
    }

    /** 1.20.1's static {@code MapItem.createAndStoreSavedData}: the static invoker's body calls the helper, which stores the map and names it on the stack. */
    @Test
    void createAndStoreSavedDataInvokerCallsTheHelper() {
        String desc = "(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/level/Level;IIIZZLnet/minecraft/resources/ResourceKey;)V";
        var m = invoker(org.objectweb.asm.Opcodes.ACC_PUBLIC | org.objectweb.asm.Opcodes.ACC_STATIC, "callCreateAndStoreSavedData", desc, null);
        Mixin1201.Stats st = new Mixin1201.Stats();
        org.junit.jupiter.api.Assertions.assertTrue(Mixin1201.standInRemovedStaticMember(m, "net/minecraft/world/item/MapItem", "m/MapItemAccessor", st, Mc1201Tables.get()));
        java.util.List<String> calls = new java.util.ArrayList<>();
        for (var in : m.instructions) if (in instanceof org.objectweb.asm.tree.MethodInsnNode mi) calls.add(mi.owner + "." + mi.name + mi.desc);
        assertEquals(java.util.List.of("org/kylebeep/legacyconnector/v1_20_1/migrate/ReshapedInvokers1201.createAndStoreSavedData" + desc), calls);
    }

    /**
     * A 1.16.5 invoker of {@code EditBox.renderHighlight(int, int, int, int)} (drew without a matrix argument); 1.21.1 declares
     * {@code renderHighlight(GuiGraphics, int, int, int, int)}. No row: the invoker is re-declared for it and the call passes the frame's graphics.
     */
    @Test
    void anInvokerOfAMethodThatGainedGraphicsGetsTheFramesGraphics() {
        var m = invoker(org.objectweb.asm.Opcodes.ACC_PUBLIC | org.objectweb.asm.Opcodes.ACC_ABSTRACT, "invokeRenderHighlight", "(IIII)V", "renderHighlight");
        Mixin1201.Stats st = new Mixin1201.Stats();
        org.junit.jupiter.api.Assertions.assertTrue(Mixin1201.reshapeBridgedInvoker(m, "net/minecraft/client/gui/components/EditBox", "m/EditBoxAccessor", st,
                Mc1201Tables.get(), new Mc1201Hierarchy()));
        assertEquals("(Lnet/minecraft/client/gui/GuiGraphics;IIII)V", m.desc);
        Mixin1201.Reshaped r = st.reshapedInvokers.get("m/EditBoxAccessor.invokeRenderHighlight(IIII)V");
        assertArrayEquals(new int[] {-1, 0, 1, 2, 3}, r.from());
        assertEquals("org/kylebeep/legacyconnector/v1_19_2/migrate/Gui1192.frameGraphics", r.supply()[0]);
    }

    /** The PoseStack form: {@code EditBox.renderWidget(PoseStack, int, int, float)} (1.19.4) is {@code renderWidget(GuiGraphics, int, int, float)}. */
    @Test
    void anInvokerOfAPoseStackMethodPassesTheGraphicsOfThatStack() {
        Mixin1201.Reshaped r = Mixin1201.graphicsInvoker("net/minecraft/client/gui/components/EditBox", "renderWidget",
                "(Lcom/mojang/blaze3d/vertex/PoseStack;IIF)V", new Mc1201Hierarchy());
        assertEquals("(Lnet/minecraft/client/gui/GuiGraphics;IIF)V", r.newDesc());
        assertArrayEquals(new int[] {-1, 1, 2, 3}, r.from());
        assertEquals("org/kylebeep/legacyconnector/v1_19_2/migrate/Gui1192.graphics@0", r.supply()[0]);
        // another change as well (a missing float): no match
        assertNull(Mixin1201.graphicsInvoker("net/minecraft/client/gui/components/EditBox", "renderWidget", "(Lcom/mojang/blaze3d/vertex/PoseStack;II)V",
                new Mc1201Hierarchy()));
        // the method is there as it is: nothing to do
        assertNull(Mixin1201.graphicsInvoker("net/minecraft/client/gui/components/EditBox", "renderWidget", "(Lnet/minecraft/client/gui/GuiGraphics;IIF)V",
                new Mc1201Hierarchy()));
    }

    /** Werewolves' (1.16.5) invoker of the protected {@code Screen.addButton}: its plain row renames calls in place, the invoker has its own. */
    @Test
    void addButtonInvokerTakesTheRowForInvokers() {
        String widget = "Lnet/minecraft/client/gui/components/AbstractWidget;", desc = "(" + widget + ")" + widget;
        var m = invoker(org.objectweb.asm.Opcodes.ACC_PUBLIC | org.objectweb.asm.Opcodes.ACC_ABSTRACT, "invokeAddButton_mod", desc, "addButton");
        Mixin1201.Stats st = new Mixin1201.Stats();
        org.junit.jupiter.api.Assertions.assertTrue(Mixin1201.standInRemovedInstanceInvoker(m, "net/minecraft/client/gui/screens/Screen", "m/ScreenAccessor", st,
                Mc1201Tables.forSource("1.16.5"), new Mc1201Hierarchy()));
        assertEquals("org/kylebeep/legacyconnector/v1_16_5/client/gui/Gui1165|addButton|(Lnet/minecraft/client/gui/screens/Screen;" + widget + ")" + widget,
                st.instanceStandIns.get("m/ScreenAccessor.invokeAddButton_mod" + desc));
    }

    /** {@code ((Invoker) bakery)::callX} handed on as a function: the reference must reach the same helper as a plain call of the invoker. */
    @Test
    void aMethodReferenceToAStoodInInvokerReachesTheHelper() {
        String bakery = "net/minecraft/client/resources/model/ModelBakery";
        String args = "(Lnet/minecraft/resources/ResourceLocation;Lnet/minecraft/client/resources/model/UnbakedModel;)V";
        org.objectweb.asm.tree.ClassNode itf = new org.objectweb.asm.tree.ClassNode();
        itf.access = org.objectweb.asm.Opcodes.ACC_PUBLIC | org.objectweb.asm.Opcodes.ACC_INTERFACE | org.objectweb.asm.Opcodes.ACC_ABSTRACT;
        itf.name = "test/BakeryAccess";
        org.objectweb.asm.tree.MethodNode m = new org.objectweb.asm.tree.MethodNode(org.objectweb.asm.Opcodes.ACC_PUBLIC | org.objectweb.asm.Opcodes.ACC_ABSTRACT, "mod$callCache", args, null, null);
        org.objectweb.asm.tree.AnnotationNode a = new org.objectweb.asm.tree.AnnotationNode("Lorg/spongepowered/asm/mixin/gen/Invoker;");
        a.values = new java.util.ArrayList<>(java.util.List.of("value", "cacheAndQueueDependencies"));
        m.visibleAnnotations = new java.util.ArrayList<>(java.util.List.of(a));
        itf.methods.add(m);
        Mixin1201.Stats st = new Mixin1201.Stats();
        assertTrue(Mixin1201.standInRemovedInstanceInvoker(m, bakery, itf.name, st, Mc1201Tables.forSource("1.18.2"), new Mc1201Hierarchy()));

        org.objectweb.asm.tree.ClassNode user = new org.objectweb.asm.tree.ClassNode();
        user.name = "test/User";
        org.objectweb.asm.tree.MethodNode run = new org.objectweb.asm.tree.MethodNode(org.objectweb.asm.Opcodes.ACC_PUBLIC, "run", "()V", null, null);
        var indy = new org.objectweb.asm.tree.InvokeDynamicInsnNode("accept", "(Ltest/BakeryAccess;)Ljava/util/function/BiConsumer;",
                new org.objectweb.asm.Handle(org.objectweb.asm.Opcodes.H_INVOKESTATIC, "java/lang/invoke/LambdaMetafactory", "metafactory", "()V", false),
                new org.objectweb.asm.Handle(org.objectweb.asm.Opcodes.H_INVOKEINTERFACE, itf.name, m.name, args, true));
        run.instructions.add(indy);
        user.methods.add(run);
        assertTrue(Mixin1201.redirectStandIns(java.util.List.of(itf, user), st) > 0);
        var now = (org.objectweb.asm.Handle) indy.bsmArgs[0];
        assertEquals("test/User", now.getOwner());
        assertEquals(org.objectweb.asm.Opcodes.H_INVOKESTATIC, now.getTag());
        boolean helper = false;
        for (var each : user.methods) for (var in : each.instructions) if (in instanceof org.objectweb.asm.tree.MethodInsnNode call) {
            assertNotEquals(itf.name, call.owner, "a call of the interface method that is gone");
            helper |= call.owner.endsWith("/ModelBakeryCompat") && call.name.equals("cacheAndQueueDependencies");
        }
        assertTrue(helper);
    }

    /** The packets of a use click in the constructor forms up to 1.18.2 and up to 1.20.1. */
    @Test
    void thePacketsOfAUseClickKeepTheirOldConstructors() {
        String p = "net/minecraft/network/protocol/game/ServerboundUseItem", hand = "Lnet/minecraft/world/InteractionHand;";
        for (String source : java.util.List.of("1.16.5", "1.18.2")) {
            assertEquals("useItemOn", Mc1201Tables.forSource(source).calls.get(p + "OnPacket.<init>(" + hand + "Lnet/minecraft/world/phys/BlockHitResult;)V").helperName());
            assertEquals("useItem", Mc1201Tables.forSource(source).calls.get(p + "Packet.<init>(" + hand + ")V").helperName());
        }
        assertEquals("useItem", Mc1201Tables.get().calls.get(p + "Packet.<init>(" + hand + "I)V").helperName());
    }
}
