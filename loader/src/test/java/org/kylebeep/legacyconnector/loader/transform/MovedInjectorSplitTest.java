package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * Injectors of methods 1.21.1 moved to another class, in a mixin whose other injectors stay: the moving ones are split into a copy that moves on its own
 * ({@code Mixin1201.splitMoved}); shadows the copy uses become plain references ({@code ShadowsToSuper}); a body that moved unchanged moves the @At owners.
 */
class MovedInjectorSplitTest implements Opcodes {
    private static final String CI = "Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfo;";
    private static final String CIR = "Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfoReturnable;";
    private static final String PLAYER = "net/minecraft/world/entity/player/Player";
    private static final String SERVER_PLAYER = "net/minecraft/server/level/ServerPlayer";
    private static final String UPDATE_OLD = "(Lcom/mojang/datafixers/DataFixer;Lnet/minecraft/util/datafix/DataFixTypes;Lnet/minecraft/nbt/CompoundTag;II)Lnet/minecraft/nbt/CompoundTag;";

    private static ClassNode mixin(String name, String target, String superName) {
        ClassNode n = new ClassNode();
        n.version = V17;
        n.access = ACC_PUBLIC | ACC_ABSTRACT;
        n.name = name;
        n.superName = superName;
        AnnotationNode a = new AnnotationNode("Lorg/spongepowered/asm/mixin/Mixin;");
        a.values = new ArrayList<>(List.of("value", new ArrayList<Object>(List.of(Type.getObjectType(target)))));
        n.invisibleAnnotations = new ArrayList<>(List.of(a));
        return n;
    }

    private static MethodNode method(ClassNode n, int access, String name, String desc) {
        MethodNode m = new MethodNode(access, name, desc, null, null);
        m.instructions.add(new InsnNode(RETURN));
        m.maxLocals = 20;
        m.maxStack = 6;
        n.methods.add(m);
        return m;
    }

    private static AnnotationNode inject(MethodNode m, String selector, String at, String target) {
        AnnotationNode a = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/Inject;");
        AnnotationNode point = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/At;");
        point.values = new ArrayList<>(target == null ? List.of("value", at) : List.of("value", at, "target", target));
        a.values = new ArrayList<>(List.of("method", new ArrayList<Object>(List.of(selector)), "at", new ArrayList<Object>(List.of(point))));
        if (m.invisibleAnnotations == null) m.invisibleAnnotations = new ArrayList<>();
        m.invisibleAnnotations.add(a);
        return a;
    }

    private static Mixin1201.Stats run(ClassNode n) {
        Mixin1201.Stats st = new Mixin1201.Stats();
        Mixin1201.apply(n, Map.of(), new Mc1201Hierarchy(), Mc1201Tables.get(), st);
        return st;
    }

    private static List<String> targets(ClassNode n) {
        return Mixin1201.targetsOf(n);
    }

    private static List<AnnotationNode> injectors(ClassNode n) {
        List<AnnotationNode> out = new ArrayList<>();
        for (MethodNode m : n.methods) if (m.invisibleAnnotations != null) for (AnnotationNode a : m.invisibleAnnotations) if (a.desc.endsWith("/Inject;")) out.add(a);
        return out;
    }

    private static Object value(AnnotationNode a, String key) {
        for (int i = 0; a.values != null && i + 1 < a.values.size(); i += 2) if (key.equals(a.values.get(i))) return a.values.get(i + 1);
        return null;
    }

    @Test
    void injectorOfAMethodThatMovedToASubclassIsSplitOffWithItsShadow() {
        // Botania's PlayerMixin: the riding statistics injector (it calls the shadow awardStat) moves to ServerPlayer, the attack injector stays on Player
        ClassNode n = mixin("m/PlayerMixin", PLAYER, "net/minecraft/world/entity/LivingEntity");
        MethodNode shadow = new MethodNode(ACC_PUBLIC | ACC_ABSTRACT, "awardStat", "(Lnet/minecraft/resources/ResourceLocation;I)V", null, null);
        shadow.invisibleAnnotations = new ArrayList<>(List.of(new AnnotationNode("Lorg/spongepowered/asm/mixin/Shadow;")));
        n.methods.add(shadow);
        MethodNode ride = method(n, ACC_PRIVATE, "onRide", "(DDD" + CI + ")V");
        ride.instructions.insert(new MethodInsnNode(INVOKEVIRTUAL, "m/PlayerMixin", "awardStat", "(Lnet/minecraft/resources/ResourceLocation;I)V", false));
        ride.instructions.insert(new InsnNode(ICONST_1));
        ride.instructions.insert(new InsnNode(ACONST_NULL));
        ride.instructions.insert(new VarInsnNode(ALOAD, 0));
        inject(ride, "checkRidingStatistics", "INVOKE_ASSIGN", "Lnet/minecraft/world/entity/player/Player;getVehicle()Lnet/minecraft/world/entity/Entity;");
        inject(method(n, ACC_PRIVATE, "onAttack", "(Lnet/minecraft/world/entity/Entity;" + CI + ")V"), "attack", "HEAD", null);
        Mixin1201.Stats st = run(n);
        assertEquals(List.of(PLAYER), targets(n), "the original stays on Player");
        assertEquals(List.of(List.of("attack")), injectors(n).stream().map(a -> value(a, "method")).toList());
        assertEquals(1, st.addedNodes.size());
        ClassNode copy = st.addedNodes.get(0);
        assertEquals("m/PlayerMixin$Moved", copy.name);
        assertEquals(List.of("m/PlayerMixin$Moved"), st.addedClasses.get("m/PlayerMixin"));
        assertEquals(List.of(SERVER_PLAYER), targets(copy));
        AnnotationNode moved = injectors(copy).get(0);
        assertEquals(List.of("checkRidingStatistics"), value(moved, "method"));
        // the body moved unchanged: its call of getVehicle on this names ServerPlayer now
        AnnotationNode at = (AnnotationNode) ((List<?>) value(moved, "at")).get(0);
        assertEquals("Lnet/minecraft/server/level/ServerPlayer;getVehicle()Lnet/minecraft/world/entity/Entity;", value(at, "target"));
        // the shadow is gone; the handler calls Player.awardStat, which ServerPlayer inherits
        assertFalse(copy.methods.stream().anyMatch(m -> m.name.equals("awardStat")));
        MethodNode handler = copy.methods.stream().filter(m -> m.name.equals("onRide")).findFirst().orElseThrow();
        MethodInsnNode call = null;
        for (AbstractInsnNode in : handler.instructions) if (in instanceof MethodInsnNode c && c.name.equals("awardStat")) call = c;
        assertNotNull(call);
        assertEquals(PLAYER, call.owner);
        assertFalse(copy.methods.stream().anyMatch(m -> m.name.equals("onAttack")), "the staying injector is not copied");
    }

    @Test
    void aHandlerThatMovesToASubclassKeepsTheMixinsOwnField() {
        // PortalMod: a private @Unique flag set by a tick hook of Player and read by the movement statistics hook, which is ServerPlayer's now
        ClassNode n = mixin("m/PlayerMixin", PLAYER, "net/minecraft/world/entity/LivingEntity");
        var flag = new org.objectweb.asm.tree.FieldNode(ACC_PRIVATE, "flag", "Z", null, null);
        flag.visibleAnnotations = new ArrayList<>(List.of(new AnnotationNode("Lorg/spongepowered/asm/mixin/Unique;")));
        n.fields.add(flag);
        MethodNode tick = method(n, ACC_PRIVATE, "onTick", "(" + CI + ")V");
        tick.instructions.insert(new org.objectweb.asm.tree.FieldInsnNode(PUTFIELD, "m/PlayerMixin", "flag", "Z"));
        tick.instructions.insert(new InsnNode(ICONST_1));
        tick.instructions.insert(new VarInsnNode(ALOAD, 0));
        inject(tick, "tick", "HEAD", null);
        MethodNode move = method(n, ACC_PRIVATE, "onMove", "(DDD" + CI + ")V");
        move.instructions.insert(new InsnNode(POP));
        move.instructions.insert(new org.objectweb.asm.tree.FieldInsnNode(GETFIELD, "m/PlayerMixin", "flag", "Z"));
        move.instructions.insert(new VarInsnNode(ALOAD, 0));
        inject(move, "checkMovementStatistics", "HEAD", null);
        Mixin1201.Stats st = run(n);
        ClassNode copy = st.addedNodes.get(0);
        assertEquals(List.of(SERVER_PLAYER), targets(copy));
        assertEquals(List.of(), copy.fields, "one field, the original's");
        String shared = "lc$shared$m_PlayerMixin$flag";
        assertEquals(shared, flag.name);
        assertEquals(ACC_PUBLIC, flag.access);
        assertEquals(List.of(), flag.visibleAnnotations, "Mixin must not rename it");
        assertEquals(List.of("m/PlayerMixin." + shared), fields(tick));
        MethodNode moved = copy.methods.stream().filter(m -> m.name.equals("onMove")).findFirst().orElseThrow();
        assertEquals(List.of(PLAYER + "." + shared), fields(moved));
        // the pass that defuses members 1.21.1 lacks knows the field
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(n);
        h.add(copy);
        new SoftLink1201(List.of(n, copy), h).apply(copy);
        assertEquals(List.of(PLAYER + "." + shared), fields(moved));
    }

    private static List<String> fields(MethodNode m) {
        List<String> out = new ArrayList<>();
        for (AbstractInsnNode in : m.instructions) if (in instanceof org.objectweb.asm.tree.FieldInsnNode f) out.add(f.owner + "." + f.name);
        return out;
    }

    @Test
    void staticMethodThatBecameAnInstanceMethodOfItsArgumentTakesTheInstance() {
        // Railways' NbtUtilsMixin: update(fixer, type, tag, v, nv) moved onto the type (DataFixTypes.update); readBlockState stays on NbtUtils
        ClassNode n = mixin("m/NbtUtilsMixin", "net/minecraft/nbt/NbtUtils", "java/lang/Object");
        inject(method(n, ACC_PRIVATE | ACC_STATIC, "onUpdate", UPDATE_OLD.substring(0, UPDATE_OLD.indexOf(')')) + CIR + ")V"), "update" + UPDATE_OLD, "RETURN", null);
        inject(method(n, ACC_PRIVATE | ACC_STATIC, "onRead", "(Lnet/minecraft/core/HolderGetter;Lnet/minecraft/nbt/CompoundTag;" + CIR + ")V"), "readBlockState", "HEAD", null);
        Mixin1201.Stats st = run(n);
        assertEquals(List.of("net/minecraft/nbt/NbtUtils"), targets(n));
        assertEquals(1, st.addedNodes.size(), String.valueOf(st.dropped));
        ClassNode copy = st.addedNodes.get(0);
        assertEquals(List.of("net/minecraft/util/datafix/DataFixTypes"), targets(copy));
        // an instance wrapper on the 1.21.1 shape hands the instance to the static handler as its old DataFixTypes parameter
        MethodNode wrapper = copy.methods.stream().filter(m -> (m.access & ACC_STATIC) == 0
                && m.desc.equals("(Lcom/mojang/datafixers/DataFixer;Lnet/minecraft/nbt/CompoundTag;II" + CIR + ")V")).findFirst().orElse(null);
        assertNotNull(wrapper, copy.methods.stream().map(m -> m.name + m.desc).toList().toString());
        boolean castThis = false;
        for (AbstractInsnNode in : wrapper.instructions) {
            if (in instanceof TypeInsnNode t && t.getOpcode() == CHECKCAST && t.desc.equals("net/minecraft/util/datafix/DataFixTypes")
                    && t.getPrevious() instanceof VarInsnNode v && v.var == 0) castThis = true;
        }
        assertTrue(castThis, "old parameter 1 is the instance");
        AnnotationNode moved = injectors(copy).stream().filter(a -> ((List<?>) value(a, "method")).get(0).toString().startsWith("update")).findFirst().orElseThrow();
        assertEquals(List.of("update(Lcom/mojang/datafixers/DataFixer;Lnet/minecraft/nbt/CompoundTag;II)Lnet/minecraft/nbt/CompoundTag;"), value(moved, "method"));
    }

    @Test
    void injectorOfSeveralMethodsSplitsOnlyItsMovedSelectors() {
        // one redirect of isInWater in attack, checkMovementStatistics and tryToStartFallFlying: checkMovementStatistics moved to ServerPlayer
        ClassNode n = mixin("m/SwimMixin", PLAYER, "java/lang/Object");
        AnnotationNode a = inject(method(n, ACC_PRIVATE, "onWater", "(" + CI + ")V"), "attack", "HEAD", null);
        for (int i = 0; i + 1 < a.values.size(); i += 2) {
            if ("method".equals(a.values.get(i))) a.values.set(i + 1, new ArrayList<Object>(List.of("attack", "checkMovementStatistics", "tryToStartFallFlying")));
        }
        Mixin1201.Stats st = run(n);
        assertEquals(List.of(PLAYER), targets(n));
        assertEquals(List.of(List.of("attack", "tryToStartFallFlying")), injectors(n).stream().map(x -> value(x, "method")).toList());
        assertEquals(1, st.addedNodes.size());
        ClassNode copy = st.addedNodes.get(0);
        assertEquals(List.of(SERVER_PLAYER), targets(copy));
        assertEquals(List.of(List.of("checkMovementStatistics")), injectors(copy).stream().map(x -> value(x, "method")).toList());
    }

    @Test
    void mixinWhoseInjectorsAllStayIsNotSplit() {
        ClassNode n = mixin("m/OnlyAttackMixin", PLAYER, "java/lang/Object");
        inject(method(n, ACC_PRIVATE, "onAttack", "(Lnet/minecraft/world/entity/Entity;" + CI + ")V"), "attack", "HEAD", null);
        Mixin1201.Stats st = run(n);
        assertTrue(st.addedNodes.isEmpty());
        assertEquals(List.of(PLAYER), targets(n));
    }

    @Test
    void copyNeedingAPrivateShadowIsLeftOutAndNamed() {
        // a shadow of something 1.21.1 does not declare on Player or above cannot become a plain call: the moved injector is left out, the rest applies
        ClassNode n = mixin("m/RideMixin", PLAYER, "java/lang/Object");
        MethodNode shadow = new MethodNode(ACC_PUBLIC | ACC_ABSTRACT, "noSuchMethod", "()V", null, null);
        shadow.invisibleAnnotations = new ArrayList<>(List.of(new AnnotationNode("Lorg/spongepowered/asm/mixin/Shadow;")));
        n.methods.add(shadow);
        MethodNode ride = method(n, ACC_PRIVATE, "onRide", "(DDD" + CI + ")V");
        ride.instructions.insert(new MethodInsnNode(INVOKEVIRTUAL, "m/RideMixin", "noSuchMethod", "()V", false));
        ride.instructions.insert(new VarInsnNode(ALOAD, 0));
        inject(ride, "checkRidingStatistics", "HEAD", null);
        inject(method(n, ACC_PRIVATE, "onAttack", "(Lnet/minecraft/world/entity/Entity;" + CI + ")V"), "attack", "HEAD", null);
        Mixin1201.Stats st = run(n);
        assertTrue(st.addedNodes.isEmpty());
        assertTrue(st.dropped.stream().anyMatch(d -> d.startsWith("m/RideMixin") && d.contains("checkRidingStatistics")), String.valueOf(st.dropped));
        assertEquals(List.of(List.of("attack")), injectors(n).stream().map(a -> value(a, "method")).toList());
    }

    private static final String ITEM_RENDERER = "net/minecraft/client/renderer/entity/ItemRenderer";

    @Test
    void handlerTakingTheMixinForTheOldClassGetsTheRowsHelperOfTheNewInstance() {
        // 1.19.2 AE2 shape: ItemRendererHooks.onRenderGuiItemModel((ItemRenderer) (Object) this, stack, x, y) at the HEAD of renderGuiItem(stack, x, y, model)
        ClassNode n = mixin("m/ItemRendererMixin", ITEM_RENDERER, "java/lang/Object");
        MethodNode h = method(n, ACC_PROTECTED, "renderGuiItem",
                "(Lnet/minecraft/world/item/ItemStack;IILnet/minecraft/client/resources/model/BakedModel;" + CI + ")V");
        h.instructions.clear();
        h.instructions.add(new VarInsnNode(ALOAD, 0));
        h.instructions.add(new TypeInsnNode(CHECKCAST, ITEM_RENDERER));
        h.instructions.add(new VarInsnNode(ALOAD, 1));
        h.instructions.add(new MethodInsnNode(INVOKESTATIC, "m/Hooks", "onRender", "(L" + ITEM_RENDERER + ";Lnet/minecraft/world/item/ItemStack;)Z", false));
        h.instructions.add(new InsnNode(POP));
        h.instructions.add(new InsnNode(RETURN));
        inject(h, "renderGuiItem(Lnet/minecraft/world/item/ItemStack;IILnet/minecraft/client/resources/model/BakedModel;)V", "HEAD", null);
        Mixin1201.Stats st = run(n);
        assertTrue(st.dropped.isEmpty(), st.dropped.toString());
        assertEquals(List.of("net/minecraft/client/gui/GuiGraphics"), targets(n));
        boolean cast = false, helper = false;
        for (MethodNode m : n.methods) {
            for (AbstractInsnNode in : m.instructions) {
                if (in instanceof TypeInsnNode t && t.getOpcode() == CHECKCAST && t.desc.equals(ITEM_RENDERER)) cast = true;
                if (in instanceof MethodInsnNode c && c.name.equals("itemRendererOf")) helper = true;
            }
        }
        assertFalse(cast, "the GuiGraphics instance is never cast to ItemRenderer");
        assertTrue(helper);
    }

    @Test
    void classTakingTheMixinForAnOldClassTheNewOwnerDoesNotExtendIsLeftOut() {
        // WorldGenSettings' constructor moved to WorldOptions (C row without this=): (WorldGenSettings) this would fail there
        String wgs = "net/minecraft/world/level/levelgen/WorldGenSettings";
        ClassNode n = mixin("m/WorldGenSettingsMixin", wgs, "java/lang/Object");
        MethodNode h = method(n, ACC_PRIVATE, "onInit", "(" + CI + ")V");
        h.instructions.clear();
        h.instructions.add(new VarInsnNode(ALOAD, 0));
        h.instructions.add(new TypeInsnNode(CHECKCAST, wgs));
        h.instructions.add(new MethodInsnNode(INVOKESTATIC, "m/Hooks", "remember", "(Ljava/lang/Object;)V", false));
        h.instructions.add(new InsnNode(RETURN));
        inject(h, "<init>", "RETURN", null);
        Mixin1201.Stats st = run(n);
        assertEquals(1, st.dropped.size(), st.dropped.toString());
        assertTrue(st.dropped.get(0).contains("which the new target is not"), st.dropped.get(0));
    }

    @Test
    void tooltipHandlerCapturingThePreEventMovesToGuiGraphicsWithItsLocals() {
        // 1.19.2 LegendaryTooltips shape: Screen.renderTooltipInternal(poseStack, components, x, y), INVOKE List.size, captures the pre event
        String pre = "Lnet/neoforged/neoforge/client/event/RenderTooltipEvent$Pre;";
        ClassNode n = mixin("m/ScreenMixin", "net/minecraft/client/gui/screens/Screen", "java/lang/Object");
        MethodNode h = method(n, ACC_PRIVATE, "centerTitle", "(Lcom/mojang/blaze3d/vertex/PoseStack;Ljava/util/List;II" + CI + pre + ")V");
        h.instructions.clear(); // it reads the event: a captured value nobody reads is left out
        h.instructions.add(new VarInsnNode(ALOAD, 6));
        h.instructions.add(new InsnNode(POP));
        h.instructions.add(new InsnNode(RETURN));
        AnnotationNode a = inject(h, "renderTooltipInternal", "INVOKE", "Ljava/util/List;size()I");
        a.values.addAll(List.of("locals", new String[] {"Lorg/spongepowered/asm/mixin/injection/callback/LocalCapture;", "CAPTURE_FAILEXCEPTION"}));
        MethodNode width = method(n, ACC_PRIVATE, "setMinimumWidth", "(I)I");
        width.instructions.clear();
        width.instructions.add(new VarInsnNode(ILOAD, 1));
        width.instructions.add(new InsnNode(IRETURN));
        AnnotationNode mv = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/ModifyVariable;");
        AnnotationNode point = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/At;");
        point.values = new ArrayList<>(List.of("value", "INVOKE", "target", "Ljava/util/List;size()I", "ordinal", 0));
        mv.values = new ArrayList<>(List.of("method", new ArrayList<Object>(List.of("renderTooltipInternal")), "ordinal", 2, "at", point));
        width.invisibleAnnotations = new ArrayList<>(List.of(mv));
        Mixin1201.Stats st = run(n);
        assertTrue(st.dropped.isEmpty(), st.dropped.toString());
        assertEquals(List.of("net/minecraft/client/gui/GuiGraphics"), targets(n));
        String wrapped = "(Lnet/minecraft/client/gui/Font;Ljava/util/List;IILnet/minecraft/client/gui/screens/inventory/tooltip/ClientTooltipPositioner;" + CI + pre + ")V";
        MethodNode w = n.methods.stream().filter(m -> m.desc.equals(wrapped)).findFirst().orElse(null);
        assertNotNull(w, () -> "a wrapper of the 1.21.1 shape that passes the captured pre event on: " + st.repair.notes + " " + n.methods.stream().map(m -> m.name + m.desc).toList());
        boolean pose = false;
        for (AbstractInsnNode in : w.instructions) if (in instanceof MethodInsnNode c && c.name.equals("graphicsPose")) pose = true;
        assertTrue(pose);
        assertTrue(injectors(n).stream().noneMatch(i -> h.invisibleAnnotations != null && h.invisibleAnnotations.contains(i)), "the injector moved to the wrapper");
    }

    @Test
    void handlerCapturingLocalsGetsNoWrapperFromARowThatDoesNotKeepThem() {
        // doPostDamageEffects -> doPostAttackEffectsWithItemSource reshaped the body: its locals are not the old ones (row without "locals")
        ClassNode n = mixin("m/EnchantmentHelperMixin", "net/minecraft/world/item/enchantment/EnchantmentHelper", "java/lang/Object");
        MethodNode h = method(n, ACC_PRIVATE | ACC_STATIC, "onDamage",
                "(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/entity/Entity;" + CI + "Ljava/lang/Object;)V");
        AnnotationNode a = inject(h, "doPostDamageEffects", "TAIL", null);
        a.values.addAll(List.of("locals", new String[] {"Lorg/spongepowered/asm/mixin/injection/callback/LocalCapture;", "CAPTURE_FAILHARD"}));
        // the handler reads the captured local (one that never does needs no capture and follows the row)
        h.instructions.insert(new org.objectweb.asm.tree.InsnNode(org.objectweb.asm.Opcodes.POP));
        h.instructions.insert(new org.objectweb.asm.tree.VarInsnNode(org.objectweb.asm.Opcodes.ALOAD, 3));
        run(n);
        assertTrue(n.methods.stream().noneMatch(m -> m.desc.startsWith("(Lnet/minecraft/server/level/ServerLevel;")), "no wrapper passes old locals on");
    }

    @Test
    void injectAtARemovedFieldWriteMovesToTheCallAtTheSamePlaceAndKeepsItsLocals() {
        // 1.19.2 IPN shape: MerchantScreen.render at FIELD ItemRenderer.blitOffset, capturing the offer loop's locals (S row: the first pushPose)
        String stack = "Lnet/minecraft/world/item/ItemStack;";
        String locals = "Lnet/minecraft/world/item/trading/MerchantOffers;IIIIILjava/util/Iterator;Lnet/minecraft/world/item/trading/MerchantOffer;" + stack + stack + stack + stack;
        ClassNode n = mixin("m/MerchantScreenMixin", "net/minecraft/client/gui/screens/inventory/MerchantScreen", "java/lang/Object");
        MethodNode h = method(n, 0, "render", "(Lcom/mojang/blaze3d/vertex/PoseStack;IIF" + CI + locals + ")V");
        AnnotationNode a = inject(h, "render(Lcom/mojang/blaze3d/vertex/PoseStack;IIF)V", "FIELD", "Lnet/minecraft/client/renderer/entity/ItemRenderer;blitOffset:F");
        a.values.addAll(List.of("locals", new String[] {"Lorg/spongepowered/asm/mixin/injection/callback/LocalCapture;", "CAPTURE_FAILHARD"}));
        Mixin1201.Stats st = run(n);
        assertTrue(st.dropped.isEmpty(), st.dropped.toString());
        MethodNode w = n.methods.stream().filter(m -> m.desc.equals("(Lnet/minecraft/client/gui/GuiGraphics;IIF" + CI + locals + ")V")).findFirst().orElse(null);
        assertNotNull(w, () -> "a render(GuiGraphics, ...) wrapper passing the captured locals on: " + st.repair.notes);
        AnnotationNode moved = injectors(n).get(0);
        AnnotationNode at = (AnnotationNode) ((List<?>) moved.values.get(moved.values.indexOf("at") + 1)).get(0);
        assertEquals("INVOKE", at.values.get(at.values.indexOf("value") + 1));
        assertEquals("Lcom/mojang/blaze3d/vertex/PoseStack;pushPose()V", at.values.get(at.values.indexOf("target") + 1));
    }

    @Test
    void injectAtTheRemovedFixedFunctionPushInRenderLevelMovesToTheDebugRendererCall() {
        // a 1.16 library's renderLevel hook (its world render event): @Inject at RenderSystem.pushMatrix() sliced from BlockHitResult.getBlockPos to
        // RenderSystem.multMatrix, the push before debugRenderer.render; 1.21.1 calls DebugRenderer.render there with no push
        String old = "(Lcom/mojang/blaze3d/vertex/PoseStack;FJZLnet/minecraft/client/Camera;Lnet/minecraft/client/renderer/GameRenderer;"
                + "Lnet/minecraft/client/renderer/LightTexture;Lorg/joml/Matrix4f;)V";
        ClassNode n = mixin("m/LevelRendererMixin", "net/minecraft/client/renderer/LevelRenderer", "java/lang/Object");
        MethodNode h = method(n, ACC_PUBLIC, "renderLevel", "(" + CI + ")V");
        AnnotationNode a = inject(h, "renderLevel" + old, "INVOKE", "Lcom/mojang/blaze3d/systems/RenderSystem;pushMatrix()V");
        AnnotationNode from = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/At;");
        from.values = new ArrayList<>(List.of("value", "INVOKE", "target", "Lnet/minecraft/world/phys/BlockHitResult;getBlockPos()Lnet/minecraft/core/BlockPos;"));
        AnnotationNode to = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/At;");
        to.values = new ArrayList<>(List.of("value", "INVOKE", "target", "Lcom/mojang/blaze3d/systems/RenderSystem;multMatrix(Lorg/joml/Matrix4f;)V"));
        AnnotationNode slice = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/Slice;");
        slice.values = new ArrayList<>(List.of("from", from, "to", to));
        a.values.addAll(List.of("slice", new ArrayList<>(List.of(slice))));
        Mixin1201.Stats st = run(n);
        assertTrue(st.dropped.isEmpty(), st.dropped.toString());
        AnnotationNode moved = injectors(n).get(0);
        AnnotationNode at = (AnnotationNode) ((List<?>) moved.values.get(moved.values.indexOf("at") + 1)).get(0);
        assertEquals("INVOKE", at.values.get(at.values.indexOf("value") + 1));
        assertEquals("Lnet/minecraft/client/renderer/debug/DebugRenderer;render(Lcom/mojang/blaze3d/vertex/PoseStack;"
                + "Lnet/minecraft/client/renderer/MultiBufferSource$BufferSource;DDD)V", at.values.get(at.values.indexOf("target") + 1));
        // Mixin ends a slice whose "to" finds nothing at its start, which would leave the moved point out: the gone bound becomes the point, the
        // bound 1.21.1 still has stays
        assertEquals("Lnet/minecraft/world/phys/BlockHitResult;getBlockPos()Lnet/minecraft/core/BlockPos;", from.values.get(from.values.indexOf("target") + 1));
        assertEquals(at.values.get(at.values.indexOf("target") + 1), to.values.get(to.values.indexOf("target") + 1));
    }

    @Test
    void shadowFieldOfAMethodThatMovedToAStaticMethodIsReadThroughItsParameter() {
        // a CombatTracker mixin on prepareForDamage (1.21.1: the static FallLocation.getCurrentFallLocation(LivingEntity)) reads this.mob
        String tracker = "net/minecraft/world/damagesource/CombatTracker";
        String living = "Lnet/minecraft/world/entity/LivingEntity;";
        ClassNode n = mixin("m/CombatTrackerMixin", tracker, "java/lang/Object");
        org.objectweb.asm.tree.FieldNode mob = new org.objectweb.asm.tree.FieldNode(ACC_PRIVATE | ACC_FINAL, "mob", living, null, null);
        mob.visibleAnnotations = new ArrayList<>(List.of(new AnnotationNode("Lorg/spongepowered/asm/mixin/Shadow;")));
        n.fields.add(mob);
        MethodNode h = new MethodNode(ACC_PRIVATE, "setInWater", "(Z)Z", null, null);
        h.instructions.add(new VarInsnNode(ALOAD, 0));
        h.instructions.add(new org.objectweb.asm.tree.FieldInsnNode(GETFIELD, "m/CombatTrackerMixin", "mob", living));
        h.instructions.add(new VarInsnNode(ASTORE, 2));
        h.instructions.add(new VarInsnNode(ALOAD, 2));
        h.instructions.add(new TypeInsnNode(INSTANCEOF, PLAYER));
        h.instructions.add(new InsnNode(POP));
        h.instructions.add(new VarInsnNode(ILOAD, 1));
        h.instructions.add(new InsnNode(IRETURN));
        h.maxLocals = 3;
        h.maxStack = 2;
        AnnotationNode mev = new AnnotationNode("Lcom/llamalad7/mixinextras/injector/ModifyExpressionValue;");
        AnnotationNode point = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/At;");
        point.values = new ArrayList<>(List.of("value", "INVOKE", "target", living + "isInWater()Z"));
        mev.values = new ArrayList<>(List.of("method", new ArrayList<Object>(List.of("prepareForDamage")), "at", new ArrayList<Object>(List.of(point))));
        h.visibleAnnotations = new ArrayList<>(List.of(mev));
        n.methods.add(h);
        Mixin1201.Stats st = run(n);
        ClassNode moved = st.addedNodes.isEmpty() ? n : st.addedNodes.get(0);
        assertTrue(st.dropped.isEmpty(), String.valueOf(st.dropped));
        assertEquals(List.of("net/minecraft/world/damagesource/FallLocation"), targets(moved));
        MethodNode handler = moved.methods.stream().filter(m -> m.name.startsWith("setInWater")).findFirst().orElseThrow();
        assertEquals("(Z" + living + ")Z", handler.desc);
        assertTrue((handler.access & ACC_STATIC) != 0, "the handler no longer reads the mixin instance");
        assertNotNull(handler.visibleParameterAnnotations[1]);
        AnnotationNode local = handler.visibleParameterAnnotations[1].get(0);
        assertEquals("Lcom/llamalad7/mixinextras/sugar/Local;", local.desc);
        assertEquals(Boolean.TRUE, value(local, "argsOnly"));
        for (AbstractInsnNode in : handler.instructions) assertFalse(in instanceof org.objectweb.asm.tree.FieldInsnNode, "no field read left");
        assertTrue(moved.fields.isEmpty(), "the shadow is gone");
    }

    @Test
    void modifyArgOfALoadingBarFillFollowsItsFillToTheNewOrderAndIndex() {
        // 1.16 drew the bar's four borders, then its progress fill, with the static fill(PoseStack, x0, y0, x1, y1, colour); 1.21.1 draws the progress
        // fill first with GuiGraphics.fill(x0, y0, x1, y1, colour). A colour hook of the progress fill (ordinal 4, index 5) is ordinal 0, index 4 there.
        String overlay = "net/minecraft/client/gui/screens/LoadingOverlay";
        String oldFill = "Lnet/minecraft/client/gui/screens/LoadingOverlay;fill(Lcom/mojang/blaze3d/vertex/PoseStack;IIIII)V";
        ClassNode n = mixin("m/LoadingOverlayMixin", overlay, "java/lang/Object");
        String[][] cases = {{"drawProgressBar(Lcom/mojang/blaze3d/vertex/PoseStack;IIIIF)V", "4", "0"}, {"drawProgressBar(Lcom/mojang/blaze3d/vertex/PoseStack;IIIIF)V", "0", "1"}};
        List<AnnotationNode> made = new ArrayList<>();
        for (int k = 0; k < cases.length; k++) {
            MethodNode h = new MethodNode(ACC_PRIVATE, "colour" + k, "(I)I", null, null);
            h.instructions.add(new VarInsnNode(ILOAD, 1));
            h.instructions.add(new InsnNode(IRETURN));
            h.maxLocals = 2;
            h.maxStack = 1;
            n.methods.add(h);
            AnnotationNode a = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/ModifyArg;");
            AnnotationNode point = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/At;");
            point.values = new ArrayList<>(List.of("value", "INVOKE", "target", oldFill, "ordinal", Integer.valueOf(cases[k][1])));
            a.values = new ArrayList<>(List.of("method", new ArrayList<Object>(List.of(cases[k][0])), "at", point, "index", 5));
            h.invisibleAnnotations = new ArrayList<>(List.of(a));
            made.add(a);
        }
        Mixin1201.Stats st = run(n);
        assertTrue(st.dropped.isEmpty(), st.dropped.toString());
        for (int k = 0; k < cases.length; k++) {
            AnnotationNode a = made.get(k);
            assertEquals(List.of("drawProgressBar(Lnet/minecraft/client/gui/GuiGraphics;IIIIF)V"), value(a, "method"));
            assertEquals(4, value(a, "index"));
            AnnotationNode at = (AnnotationNode) value(a, "at");
            assertEquals("Lnet/minecraft/client/gui/GuiGraphics;fill(IIIII)V", value(at, "target"));
            assertEquals(Integer.valueOf(cases[k][2]), value(at, "ordinal"));
        }
    }

    @Test
    void shadowOfTheOldFluidOnEyesTagGoesThroughTheHelpersAndItsAssignmentPointMovesToTheFluidType() {
        // a 1.16 mixin of Entity reads its shadow of fluidOnEyes (one Tag<Fluid>; 1.21.1 holds a Set<TagKey<Fluid>> and NeoForge a fluid type) after
        // updateFluidOnEyes assigned it (FIELD ordinal 1, shift AFTER)
        String entity = "net/minecraft/world/entity/Entity";
        String tag = "Lorg/kylebeep/legacyconnector/v1_17_1/migrate/Tag1171;";
        ClassNode n = mixin("m/EntityMixin", entity, "java/lang/Object");
        org.objectweb.asm.tree.FieldNode shadow = new org.objectweb.asm.tree.FieldNode(ACC_PROTECTED, "fluidOnEyes", tag, null, null);
        shadow.invisibleAnnotations = new ArrayList<>(List.of(new AnnotationNode("Lorg/spongepowered/asm/mixin/Shadow;")));
        n.fields.add(shadow);
        MethodNode h = new MethodNode(ACC_PUBLIC, "onAssign", "(" + CI + ")V", null, null);
        h.instructions.add(new VarInsnNode(ALOAD, 0));
        h.instructions.add(new org.objectweb.asm.tree.FieldInsnNode(GETFIELD, "m/EntityMixin", "fluidOnEyes", tag));
        h.instructions.add(new InsnNode(POP));
        h.instructions.add(new InsnNode(RETURN));
        h.maxLocals = 2;
        h.maxStack = 2;
        n.methods.add(h);
        AnnotationNode a = inject(h, "updateFluidOnEyes()V", "FIELD", "Lnet/minecraft/world/entity/Entity;fluidOnEyes:" + tag);
        AnnotationNode point = (AnnotationNode) ((List<?>) value(a, "at")).get(0);
        point.values.addAll(List.of("ordinal", 1, "shift", new String[] {"Lorg/spongepowered/asm/mixin/injection/At$Shift;", "AFTER"}));
        // a 1.16.5 jar goes through every forward stage (the $get$/$set$ rows are in 1.17.1's)
        Mixin1201.Stats st = new Mixin1201.Stats();
        Mixin1201.apply(n, Map.of(), new Mc1201Hierarchy(), Mc1201Tables.forSource("1.16.5"), st);
        assertTrue(st.dropped.isEmpty(), st.dropped.toString());
        assertEquals(1, injectors(n).size(), () -> "the injection stays: " + st.repair.notes);
        assertEquals("Lnet/minecraft/world/entity/Entity;forgeFluidTypeOnEyes:Lnet/neoforged/neoforge/fluids/FluidType;", value(point, "target"));
        assertEquals(1, value(point, "ordinal"));
        boolean helper = false;
        for (AbstractInsnNode in : h.instructions) {
            assertFalse(in instanceof org.objectweb.asm.tree.FieldInsnNode, "no read of the old field left");
            helper |= in instanceof MethodInsnNode mi && mi.name.equals("fluidOnEyes") && mi.owner.endsWith("/Tags1171");
        }
        assertTrue(helper, "the read goes to Tags1171.fluidOnEyes");
    }
}
