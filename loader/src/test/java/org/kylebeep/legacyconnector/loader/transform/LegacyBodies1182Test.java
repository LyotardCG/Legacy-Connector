package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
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
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;

/** Hooks of 1.18.2 to 1.20.1 mods in game code 1.21.1 dropped: the layer keeps the old body (or the old call) for them. Each runs through the whole proof. */
class LegacyBodies1182Test implements Opcodes {
    private static final String CI = "Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfo;";
    private static final String CIR = "Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfoReturnable;";
    private static final String OPERATION = "Lcom/llamalad7/mixinextras/injector/wrapoperation/Operation;";
    private static final String INJECT = "Lorg/spongepowered/asm/mixin/injection/Inject;";
    private static final String MODIFY_VARIABLE = "Lorg/spongepowered/asm/mixin/injection/ModifyVariable;";
    private static final String GRAPHICS = "Lnet/minecraft/client/gui/GuiGraphics;";
    private static final String POSE = "Lcom/mojang/blaze3d/vertex/PoseStack;";
    private static final String STACK = "Lnet/minecraft/world/item/ItemStack;";
    private static final String SCREEN = "net/minecraft/client/gui/screens/inventory/AbstractContainerScreen";

    private static ClassNode mixin(String target) {
        ClassNode n = new ClassNode();
        n.version = V17;
        n.access = ACC_PUBLIC;
        n.name = "mod/HookMixin";
        n.superName = "java/lang/Object";
        AnnotationNode a = new AnnotationNode("Lorg/spongepowered/asm/mixin/Mixin;");
        a.values = new ArrayList<>(List.of("value", new ArrayList<Object>(List.of(Type.getObjectType(target)))));
        n.invisibleAnnotations = new ArrayList<>(List.of(a));
        return n;
    }

    /** A handler that reads all its arguments, so none can be cut. */
    private static MethodNode handler(ClassNode n, String desc, String injector, String selector, AnnotationNode at, Object... extra) {
        MethodNode m = new MethodNode(ACC_PRIVATE, "hook", desc, null, null);
        int slot = 1;
        for (Type t : Type.getArgumentTypes(desc)) {
            m.instructions.add(new VarInsnNode(t.getOpcode(ILOAD), slot));
            m.instructions.add(new InsnNode(t.getSize() == 2 ? POP2 : POP));
            slot += t.getSize();
        }
        Type ret = Type.getReturnType(desc);
        if (ret.getSort() != Type.VOID) m.instructions.add(new VarInsnNode(ret.getOpcode(ILOAD), 1));
        m.instructions.add(new InsnNode(ret.getOpcode(IRETURN)));
        m.maxLocals = slot;
        m.maxStack = 2;
        AnnotationNode a = new AnnotationNode(injector);
        a.values = new ArrayList<>(List.of("method", new ArrayList<Object>(List.of(selector)), "at", injector.equals(INJECT) ? new ArrayList<Object>(List.of(at)) : at));
        a.values.addAll(List.of(extra));
        m.visibleAnnotations = new ArrayList<>(List.of(a));
        n.methods.add(m);
        return m;
    }

    private static AnnotationNode at(String value, String target) {
        AnnotationNode at = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/At;");
        at.values = new ArrayList<>(List.of("value", value));
        if (target != null) at.values.addAll(List.of("target", target));
        return at;
    }

    /** Runs the proof; nothing may be dropped. The method that carries the injector afterwards. */
    private static MethodNode moved(ClassNode n) {
        Mixin1201.Stats st = new Mixin1201.Stats();
        Mixin1201.apply(n, Map.of(), new Mc1201Hierarchy(), Mc1201Tables.get(), st);
        assertEquals(0, st.repair.dropped + st.repair.atDropped, String.valueOf(st.repair.notes));
        assertEquals(List.of(), List.copyOf(st.dropped));
        for (MethodNode m : n.methods) if (injector(m) != null) return m;
        throw new AssertionError("no injector left: " + st.repair.notes);
    }

    private static AnnotationNode injector(MethodNode m) {
        for (List<AnnotationNode> l : java.util.Arrays.asList(m.visibleAnnotations, m.invisibleAnnotations)) {
            if (l != null) for (AnnotationNode a : l) if (a.desc.contains("/injection/") || a.desc.contains("/injector/")) return a;
        }
        return null;
    }

    private static Object value(AnnotationNode a, String key) {
        int i = a.values.indexOf(key);
        return i < 0 ? null : a.values.get(i + 1);
    }

    private static String selector(MethodNode m) {
        return String.valueOf(((List<?>) value(injector(m), "method")).get(0));
    }

    private static List<String> calls(MethodNode m) {
        List<String> out = new ArrayList<>();
        for (AbstractInsnNode i : m.instructions) if (i instanceof MethodInsnNode mi) out.add(mi.name);
        return out;
    }

    private static final String REDIRECT = "Lorg/spongepowered/asm/mixin/injection/Redirect;";
    private static final String MODIFY_ARG = "Lorg/spongepowered/asm/mixin/injection/ModifyArg;";
    private static final String EXPRESSION = "Lcom/llamalad7/mixinextras/injector/ModifyExpressionValue;";
    private static final String WRAP = "Lcom/llamalad7/mixinextras/injector/wrapoperation/WrapOperation;";
    private static final String LIVING = "Lnet/minecraft/world/entity/LivingEntity;";
    private static final String EFFECT = "Lnet/minecraft/world/effect/MobEffect;";
    private static final String INSTANCE = "Lnet/minecraft/world/effect/MobEffectInstance;";

    private static AnnotationNode point(MethodNode m) {
        Object at = value(injector(m), "at");
        return at instanceof List<?> l ? (AnnotationNode) l.get(0) : (AnnotationNode) at;
    }

    private static String target(MethodNode m) {
        return String.valueOf(value(point(m), "target"));
    }

    private static final String PLATE = "(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;)I";

    @Test
    void theEntitiesOnAPressurePlateAreHookedInTheOldBody() {
        for (String call : new String[] {"Lnet/minecraft/world/level/Level;getEntities(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/AABB;)Ljava/util/List;",
                "Lnet/minecraft/world/level/Level;getEntitiesOfClass(Ljava/lang/Class;Lnet/minecraft/world/phys/AABB;)Ljava/util/List;"}) {
            ClassNode n = mixin("net/minecraft/world/level/block/PressurePlateBlock");
            handler(n, "(Ljava/util/List;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;)Ljava/util/List;", MODIFY_VARIABLE,
                    "getSignalStrength" + PLATE, at("INVOKE_ASSIGN", call));
            MethodNode m = moved(n);
            assertEquals("lc$pressed" + PLATE, selector(m));
            assertEquals(call, target(m));
        }
    }

    @Test
    void stepSoundHooksAskTheOldLookUpwards() {
        String step = "(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;)V";
        String call = "Lnet/minecraft/world/level/Level;getBlockState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;";
        ClassNode n = mixin("net/minecraft/world/entity/Entity");
        AnnotationNode at = at("INVOKE", call);
        at.values.addAll(List.of("shift", new String[] {"Lorg/spongepowered/asm/mixin/injection/At$Shift;", "AFTER"}));
        handler(n, "(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;" + CI + ")V", INJECT, "playStepSound" + step, at, "cancellable", true);
        MethodNode m = moved(n);
        assertEquals("lc$stepSound" + step, selector(m));
        assertEquals("AFTER", ((String[]) value(point(m), "shift"))[1]);
        assertEquals(true, value(injector(m), "cancellable"));
        n = mixin("net/minecraft/world/entity/Entity");
        handler(n, "(Lnet/minecraft/world/level/block/state/BlockState;)Lnet/minecraft/world/level/block/state/BlockState;", MODIFY_VARIABLE, "playStepSound" + step,
                at("INVOKE", call), "argsOnly", true);
        m = moved(n);
        assertEquals("lc$stepSound" + step, selector(m));
        assertEquals(true, value(injector(m), "argsOnly"));
    }

    @Test
    void effectQuestionsKeepTheEffectAndTheFallAsksTheJumpBoost() {
        ClassNode n = mixin("net/minecraft/world/entity/LivingEntity");
        handler(n, "(" + LIVING + EFFECT + ")Z", REDIRECT, "updateInvisibilityStatus()V", at("INVOKE", "Lnet/minecraft/world/entity/LivingEntity;hasEffect(" + EFFECT + ")Z"));
        MethodNode m = moved(n);
        assertEquals("(" + LIVING + "Lnet/minecraft/core/Holder;)Z", m.desc);
        assertTrue(calls(m).contains("effectOf"), calls(m).toString());
        n = mixin("net/minecraft/world/entity/LivingEntity");
        handler(n, "(" + LIVING + EFFECT + ")" + INSTANCE, REDIRECT, "calculateFallDamage(FF)I", at("INVOKE", "Lnet/minecraft/world/entity/LivingEntity;getEffect(" + EFFECT + ")" + INSTANCE));
        m = moved(n);
        assertEquals("(" + LIVING + "Lnet/minecraft/core/Holder;)D", m.desc);
        assertTrue(calls(m).containsAll(List.of("jumpEffect", "hook", "safeFallFor")), calls(m).toString());
        assertEquals(0, value(point(m), "ordinal"));
    }

    @Test
    void theEmptyBlockBeforeABookshelfTheMapAndTheSignHaveTheirOldQuestions() {
        String shelf = "(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/BlockPos;)Z";
        ClassNode n = mixin("net/minecraft/world/level/block/EnchantingTableBlock");
        MethodNode h = handler(n, "(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;)Z", REDIRECT, "isValidBookShelf" + shelf,
                at("INVOKE", "Lnet/minecraft/world/level/Level;isEmptyBlock(Lnet/minecraft/core/BlockPos;)Z"));
        h.access |= ACC_STATIC;
        for (AbstractInsnNode i : h.instructions) if (i instanceof VarInsnNode v) v.var = Math.max(0, v.var - 1);
        h.instructions.remove(h.instructions.getLast().getPrevious());
        h.instructions.insertBefore(h.instructions.getLast(), new InsnNode(ICONST_1));
        assertEquals("lc$emptyBetween" + shelf, selector(moved(n)));

        String matches = "(Lnet/minecraft/world/inventory/CraftingContainer;Lnet/minecraft/world/level/Level;)Z";
        n = mixin("net/minecraft/world/item/crafting/MapExtendingRecipe");
        AnnotationNode at = at("INVOKE", "Lnet/minecraft/world/item/ItemStack;isEmpty()Z");
        at.values.addAll(List.of("ordinal", 1));
        MethodNode r = handler(n, "(" + STACK + ")Z", REDIRECT, "matches" + matches, at);
        r.instructions.remove(r.instructions.getLast().getPrevious());
        r.instructions.insertBefore(r.instructions.getLast(), new InsnNode(ICONST_1));
        MethodNode m = moved(n);
        assertEquals("lc$legacyMatches" + matches, selector(m));
        assertEquals(1, value(point(m), "ordinal"));

        String render = "(Lnet/minecraft/world/level/block/entity/SignBlockEntity;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;II)V";
        String material = "Lnet/minecraft/client/resources/model/Material;";
        n = mixin("net/minecraft/client/renderer/blockentity/SignRenderer");
        handler(n, "(" + material + "Lnet/minecraft/world/level/block/entity/SignBlockEntity;)" + material, MODIFY_VARIABLE, "render" + render,
                at("INVOKE_ASSIGN", "Lnet/minecraft/client/renderer/Sheets;getSignMaterial(Lnet/minecraft/world/level/block/state/properties/WoodType;)" + material));
        assertEquals("lc$signMaterial" + render, selector(moved(n)));
    }

    @Test
    void theBooksPageAndArrowsAreAskedForTheirTexture() {
        String render = "(" + GRAPHICS + "IIF)V";
        String blit = GRAPHICS + "blit(Lnet/minecraft/resources/ResourceLocation;IIIIII)V";
        for (String[] c : new String[][] {{"BookViewScreen", "render", "renderBackground"}, {"PageButton", "renderWidget", "lc$drawPage"}}) {
            ClassNode n = mixin("net/minecraft/client/gui/screens/inventory/" + c[0]);
            handler(n, "(Lnet/minecraft/resources/ResourceLocation;)Lnet/minecraft/resources/ResourceLocation;", MODIFY_ARG, c[1] + render, at("INVOKE", blit));
            MethodNode m = moved(n);
            assertEquals(c[2] + render, selector(m));
            assertEquals(blit, target(m));
        }
    }

    @Test
    void theArmourStandAndThePlayerPreviewMoveByTheHooksNumbers() {
        String old = "Lnet/minecraft/client/gui/screens/inventory/InventoryScreen;renderEntityInInventory(" + GRAPHICS
                + "IIILorg/joml/Quaternionf;Lorg/joml/Quaternionf;" + LIVING + ")V";
        for (int index = 1; index <= 3; index++) {
            ClassNode n = mixin("net/minecraft/client/gui/screens/inventory/SmithingScreen");
            handler(n, "(I)I", MODIFY_ARG, "renderBg(" + GRAPHICS + "FII)V", at("INVOKE", old), "index", index);
            MethodNode m = moved(n);
            assertEquals("(F)F", m.desc);
            assertEquals(index, value(injector(m), "index"));
            assertTrue(target(m).contains("FFFLorg/joml/Vector3f;"), target(m));
        }
        String follows = "Lnet/minecraft/client/gui/screens/inventory/InventoryScreen;renderEntityInInventoryFollowsMouse(" + GRAPHICS + "IIIFF" + LIVING + ")V";
        ClassNode n = mixin("net/minecraft/client/gui/screens/inventory/InventoryScreen");
        handler(n, "(I)I", MODIFY_ARG, "renderBg(" + GRAPHICS + "FII)V", at("INVOKE", follows), "index", 1);
        MethodNode m = moved(n);
        assertEquals("lc$legacyPreview(" + GRAPHICS + "IIIFF" + LIVING + ")V", selector(m));
        assertTrue(target(m).contains("InventoryPreview1201;draw("), target(m));
        assertEquals(1, value(injector(m), "index"));
    }

    @Test
    void theArmourTypesTransparencyIsFoundUnderOneOfItsNames() {
        String state = "Lnet/minecraft/client/renderer/RenderStateShard$TransparencyStateShard;";
        String builder = "Lnet/minecraft/client/renderer/RenderType$CompositeState$CompositeStateBuilder;";
        String type = "(Lnet/minecraft/resources/ResourceLocation;)Lnet/minecraft/client/renderer/RenderType;";
        ClassNode n = mixin("net/minecraft/client/renderer/RenderType");
        MethodNode h = handler(n, "(" + state + ")" + state, MODIFY_ARG, "method_34827", at("INVOKE", builder + "setTransparencyState(" + state + ")" + builder));
        h.access |= ACC_STATIC;
        for (AbstractInsnNode i : h.instructions) if (i instanceof VarInsnNode v) v.var = 0;
        AnnotationNode a = injector(h);
        a.values.set(a.values.indexOf("method") + 1, new ArrayList<Object>(List.of("method_34827", "lambda$static$0" + type, "m_173205_" + type)));
        MethodNode m = moved(n);
        assertTrue(selector(m).startsWith("createArmorCutoutNoCull(Ljava/lang/String;"), selector(m));
        assertEquals(1, ((List<?>) value(injector(m), "method")).size());
    }

    @Test
    void optionFieldsAreReadWhereTheValueIsUnboxed() {
        String options = "Lnet/minecraft/client/Options;";
        ClassNode n = mixin("net/minecraft/client/renderer/GameRenderer");
        MethodNode h = handler(n, "(" + options + ")Z", REDIRECT, "renderLevel(FJ" + POSE + ")V", at("FIELD", options + "bobView:Z"));
        h.instructions.remove(h.instructions.getLast().getPrevious());
        h.instructions.insertBefore(h.instructions.getLast(), new InsnNode(ICONST_1));
        MethodNode m = moved(n);
        assertEquals("Ljava/lang/Boolean;booleanValue()Z", target(m));
        assertTrue(calls(m).containsAll(List.of("options", "hook")), calls(m).toString());

        n = mixin("net/minecraft/client/MouseHandler");
        h = handler(n, "(" + options + OPERATION + ")D", WRAP, "turnPlayer()V", at("FIELD", options + "sensitivity:D"));
        h.instructions.remove(h.instructions.getLast().getPrevious());
        h.instructions.insertBefore(h.instructions.getLast(), new InsnNode(DCONST_1));
        m = moved(n);
        assertEquals("turnPlayer(D)V", selector(m), "where 1.21.1 reads it, not the renamed turnPlayer()");
        assertEquals("Ljava/lang/Double;doubleValue()D", target(m));
        assertTrue(calls(m).containsAll(List.of("options", "sensitivity", "hook")), calls(m).toString());

        n = mixin("net/minecraft/client/renderer/LightTexture");
        handler(n, "(D)D", EXPRESSION, "updateLightTexture(F)V", at("FIELD", options + "gamma:D"));
        m = moved(n);
        assertEquals("Lnet/minecraft/client/OptionInstance;get()Ljava/lang/Object;", target(m));
        assertEquals(1, value(point(m), "ordinal"));
        assertTrue(calls(m).containsAll(List.of("number", "hook", "boxed")), calls(m).toString());
    }

    /** {@code turnPlayer()} is {@code handleAccumulatedMovement()} to its callers, but turns the player in {@code turnPlayer(double)}. */
    @Test
    void hooksOfTheMousesTurningFollowIt() {
        String turn = "Lnet/minecraft/client/player/LocalPlayer;turn(DD)V";
        ClassNode n = mixin("net/minecraft/client/MouseHandler");
        handler(n, "(Lnet/minecraft/client/player/LocalPlayer;DD)V", REDIRECT, "turnPlayer()V", at("INVOKE", turn));
        MethodNode m = moved(n);
        assertEquals("turnPlayer(D)V", selector(m));
        assertEquals(turn, target(m));
        n = mixin("net/minecraft/client/MouseHandler");
        handler(n, "(D)D", MODIFY_VARIABLE, "turnPlayer()V", at("STORE", null), "ordinal", 3);
        m = moved(n);
        assertEquals("turnPlayer(D)V", selector(m));
        assertEquals(2, value(injector(m), "ordinal"));
        n = mixin("net/minecraft/client/MouseHandler");
        handler(n, "(" + CI + ")V", INJECT, "turnPlayer()V", at("HEAD", null));
        assertEquals("handleAccumulatedMovement()V", selector(moved(n)), "the whole of it");
    }

    @Test
    void theWorldRenderFlagAndTheFireworkColoursFollow() {
        ClassNode n = mixin("net/minecraft/client/Minecraft");
        handler(n, "(Z)Z", MODIFY_ARG, "runTick(Z)V", at("INVOKE", "Lnet/minecraft/client/renderer/GameRenderer;render(FJZ)V"), "index", 2);
        MethodNode m = moved(n);
        assertEquals("(Z)Z", m.desc);
        assertEquals(1, value(injector(m), "index"));
        assertEquals("Lnet/minecraft/client/renderer/GameRenderer;render(Lnet/minecraft/client/DeltaTracker;Z)V", target(m));

        String engine = "Lnet/minecraft/client/particle/ParticleEngine;";
        String create = "Lnet/minecraft/core/particles/ParticleOptions;DDDDDD";
        n = mixin("net/minecraft/client/particle/FireworkParticles$Starter");
        MethodNode h = handler(n, "(" + engine + create + OPERATION + ")Lnet/minecraft/client/particle/Particle;", WRAP, "createParticle(DDDDDD[I[IZZ)V",
                at("INVOKE", engine + "createParticle(" + create + ")Lnet/minecraft/client/particle/Particle;"));
        h.instructions.remove(h.instructions.getLast().getPrevious());
        h.instructions.insertBefore(h.instructions.getLast(), new InsnNode(ACONST_NULL));
        assertTrue(selector(moved(n)).contains("IntList;Lit/unimi/dsi/fastutil/ints/IntList;ZZ)V"));
    }

    /** 1.18.2 raised the level's number with a push at the read of the level and a pop at the end of {@code renderExperienceBar}. */
    @Test
    void theExperienceLevelIsDrawnBetweenItsOldPoints() {
        String level = "Lnet/minecraft/client/player/LocalPlayer;experienceLevel:I";
        for (String graphics : new String[] {POSE, GRAPHICS}) {
            String bar = "(" + graphics + "I)V";
            ClassNode n = mixin("net/minecraft/client/gui/Gui");
            handler(n, "(" + graphics + "I" + CI + ")V", INJECT, "renderExperienceBar" + bar, at("FIELD", level));
            MethodNode m = moved(n);
            assertEquals("lc$experienceLevel" + bar, selector(m));
            assertEquals(level, target(m));
            assertEquals("FIELD", value(point(m), "value"));
            n = mixin("net/minecraft/client/gui/Gui");
            handler(n, "(" + graphics + "I" + CI + ")V", INJECT, "renderExperienceBar" + bar, at("TAIL", null));
            m = moved(n);
            assertEquals("lc$experienceLevel" + bar, selector(m));
            assertEquals("TAIL", value(point(m), "value"));
            n = mixin("net/minecraft/client/gui/Gui");
            handler(n, "(" + graphics + "I" + CI + ")V", INJECT, "renderExperienceBar" + bar, at("HEAD", null));
            assertEquals("renderExperienceBar(" + GRAPHICS + "I)V", selector(moved(n)), "before the bar");
        }
    }

    /** A mixin that opens at the head of the bar and closes at its end keeps the pair in one method. */
    @Test
    void theEndStaysWithTheHeadItIsPairedWith() {
        ClassNode n = mixin("net/minecraft/client/gui/Gui");
        handler(n, "(" + POSE + "I" + CI + ")V", INJECT, "renderExperienceBar(" + POSE + "I)V", at("HEAD", null));
        MethodNode end = handler(n, "(" + POSE + "I" + CI + ")V", INJECT, "renderExperienceBar(" + POSE + "I)V", at("TAIL", null));
        end.name = "close";
        Mixin1201.apply(n, Map.of(), new Mc1201Hierarchy(), Mc1201Tables.get(), new Mixin1201.Stats());
        int found = 0;
        for (MethodNode m : n.methods) {
            if (injector(m) == null) continue;
            found++;
            assertEquals("renderExperienceBar(" + GRAPHICS + "I)V", selector(m));
        }
        assertEquals(2, found);
    }

    @Test
    void thePingIconIsAskedWithThePose() {
        String overlay = "Lnet/minecraft/client/gui/components/PlayerTabOverlay;", info = "Lnet/minecraft/client/multiplayer/PlayerInfo;";
        ClassNode n = mixin("net/minecraft/client/gui/components/PlayerTabOverlay");
        handler(n, "(" + overlay + POSE + "III" + info + ")V", REDIRECT, "render",
                at("INVOKE", overlay + "renderPingIcon(" + POSE + "III" + info + ")V"));
        MethodNode m = moved(n);
        assertEquals("(" + overlay + GRAPHICS + "III" + info + ")V", m.desc);
        assertEquals(overlay + "renderPingIcon(" + GRAPHICS + "III" + info + ")V", target(m));
        assertTrue(calls(m).containsAll(List.of("pose", "hook")), calls(m).toString());
    }

    /** A name-only selector of a lambda (remap=false): Forge applied the biome modifiers in lambda 5, NeoForge in another with more parameters. */
    @Test
    void addedBiomeModifiersReachTheLambdaThatAppliesThem() {
        String apply = "Lnet/neoforged/neoforge/common/world/ModifiableBiomeInfo;applyBiomeModifiers(Lnet/minecraft/core/Holder;Ljava/util/List;";
        ClassNode n = mixin("net/neoforged/neoforge/server/ServerLifecycleHooks");
        handler(n, "(Ljava/util/List;)Ljava/util/List;", MODIFY_ARG, "lambda$runModifiers$5", at("INVOKE", apply + ")V"), "index", 1);
        MethodNode m = moved(n);
        assertTrue(selector(m).startsWith("name=/^lambda\\$runModifiers\\$\\d+$/ desc="), selector(m));
        assertTrue(selector(m).contains("Set;"), selector(m));
        assertEquals(apply + "Lnet/minecraft/core/RegistryAccess;)Z", target(m));
        assertEquals(1, value(injector(m), "index"));
    }

    @Test
    void theSmithingRecipesAreAskedWithARecipeInput() {
        String asked = "getRecipesFor(Lnet/minecraft/world/item/crafting/RecipeType;Lnet/minecraft/world/";
        ClassNode n = mixin("net/minecraft/world/inventory/SmithingMenu");
        handler(n, "(Ljava/util/List;)Ljava/util/List;", MODIFY_VARIABLE, "createResult", at("INVOKE_ASSIGN",
                "Lnet/minecraft/world/item/crafting/RecipeManager;" + asked + "Container;Lnet/minecraft/world/level/Level;)Ljava/util/List;"));
        MethodNode m = moved(n);
        assertEquals("Lnet/minecraft/world/item/crafting/RecipeManager;" + asked + "item/crafting/RecipeInput;Lnet/minecraft/world/level/Level;)Ljava/util/List;", target(m));
        assertTrue(calls(m).containsAll(List.of("localRecipes", "hook", "localHolders")), calls(m).toString());
    }

    private static Mixin1201.Stats attack(String captured, boolean coerce) {
        ClassNode n = mixin("net/minecraft/client/multiplayer/MultiPlayerGameMode");
        MethodNode m = handler(n, "(" + captured + "Lnet/minecraft/world/entity/Entity;" + CI + ")V", INJECT, "attack", at("HEAD", null));
        if (coerce) {
            @SuppressWarnings("unchecked")
            List<AnnotationNode>[] p = new List[3];
            p[0] = new ArrayList<>(List.of(new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/Coerce;")));
            m.invisibleParameterAnnotations = p;
        }
        Mixin1201.Stats st = new Mixin1201.Stats();
        Mixin1201.apply(n, Map.of(), new Mc1201Hierarchy(), Mc1201Tables.get(), st);
        return st;
    }

    /** Mixin takes a supertype where the parameter says {@code @Coerce}: a mod for several versions of the game writes {@code @Coerce Object}. */
    @Test
    void aCoercedParameterMayBeASupertype() {
        assertEquals(0, attack("Ljava/lang/Object;", true).repair.dropped);
        assertEquals(0, attack("Lnet/minecraft/world/entity/Entity;", true).repair.dropped, "Player is an Entity");
        assertEquals(1, attack("Ljava/lang/Object;", false).repair.dropped, "Mixin refuses it without the mark");
        assertEquals(1, attack("Lnet/minecraft/world/item/ItemStack;", true).repair.dropped);
    }

    private static final String WRAP_METHOD = "Lcom/llamalad7/mixinextras/injector/wrapmethod/WrapMethod;";

    /** The dirt was drawn over a world only by the screens that called it themselves; 1.21.1's menu background is drawn over it on every screen. */
    @Test
    void theDirtBackgroundsHooksAskWhereItWasDrawn() {
        String screen = "net/minecraft/client/gui/screens/Screen", now = "renderMenuBackground(" + GRAPHICS + ")V";
        for (String arg : new String[] {"I", GRAPHICS}) {
            ClassNode n = mixin(screen);
            handler(n, "(" + arg + CI + ")V", INJECT, "renderDirtBackground(" + arg + ")V", at("HEAD", null));
            MethodNode m = moved(n);
            assertEquals(now, selector(m));
            assertEquals("dirtDrawn", calls(m).get(0));

            n = mixin(screen);
            AnnotationNode a = new AnnotationNode(WRAP_METHOD);
            a.values = new ArrayList<>(List.of("method", new ArrayList<Object>(List.of("renderDirtBackground"))));
            handler(n, "(" + arg + OPERATION + ")V", INJECT, "renderDirtBackground", at("HEAD", null)).visibleAnnotations = new ArrayList<>(List.of(a));
            m = moved(n);
            assertEquals(now, selector(m));
            assertEquals(List.of("dirtDrawn", "call"), calls(m).subList(0, 2), "elsewhere the game's own method runs alone");
            assertTrue(calls(m).contains("hook"));

            n = mixin(screen);
            MethodNode own = handler(n, "(" + arg + ")V", INJECT, "x", at("HEAD", null));
            own.name = "renderDirtBackground";
            own.access = ACC_PUBLIC;
            own.visibleAnnotations = null;
            own.invisibleAnnotations = new ArrayList<>(List.of(new AnnotationNode("Lorg/spongepowered/asm/mixin/Overwrite;")));
            m = moved(n);
            assertEquals(WRAP_METHOD, injector(m).desc, "an overwrite too");
            assertEquals(now, selector(m));
            assertEquals(List.of("dirtDrawn", "call"), calls(m).subList(0, 2));
            assertTrue(calls(m).stream().anyMatch(c -> c.startsWith("legacyconnector$overwritten$")), calls(m).toString());
        }
    }

    /** A hook that answers another level moves to a read whose value is the number's (GuiExperienceLevelLegacyMixin). */
    @Test
    void aRedirectOfTheLevelMovesWithItsRead() {
        String level = "Lnet/minecraft/client/player/LocalPlayer;experienceLevel:I", player = "Lnet/minecraft/client/player/LocalPlayer;";
        for (String graphics : new String[] {POSE, GRAPHICS}) {
            ClassNode n = mixin("net/minecraft/client/gui/Gui");
            MethodNode h = handler(n, "(" + player + ")I", REDIRECT, "renderExperienceBar(" + graphics + "I)V", at("FIELD", level));
            h.instructions.clear();
            h.instructions.add(new InsnNode(ICONST_0));
            h.instructions.add(new InsnNode(IRETURN));
            MethodNode m = moved(n);
            assertEquals("lc$experienceLevel(" + graphics + "I)V", selector(m));
            assertEquals(level, target(m));
        }
    }

    /** The put-back start of handleBlockEntityData reads the type for the hooks' place only: a changed answer would do nothing, so it is reported as lost. */
    @Test
    void anAnswerTheGameDoesNotReadStaysReportedAsLost() {
        String packet = "Lnet/minecraft/network/protocol/game/ClientboundBlockEntityDataPacket;", type = "Lnet/minecraft/world/level/block/entity/BlockEntityType;";
        String method = "handleBlockEntityData(" + packet + ")V", call = packet + "getType()" + type;
        ClassNode n = mixin("net/minecraft/client/multiplayer/ClientPacketListener");
        handler(n, "(" + packet + CI + ")V", INJECT, method, at("INVOKE", call));
        assertEquals("lc$blockEntityData(" + packet + ")V", selector(moved(n)));
        for (String[] kind : new String[][] {{REDIRECT, "(" + packet + ")" + type}, {EXPRESSION, "(" + type + ")" + type}}) {
            n = mixin("net/minecraft/client/multiplayer/ClientPacketListener");
            handler(n, kind[1], kind[0], method, at("INVOKE", call));
            // left where 1.21.1 has no such call in the method: the runtime names it as not applied
            assertEquals(method, selector(moved(n)), kind[0]);
        }
    }

    /** 1.17.1 split the mouse's 8 s^3 into two locals: the fourth double is the finished factor up to 1.16.5 and s^3 after. */
    @Test
    void theMousesFactorIsTheVersionsOwn() {
        for (Object[] c : new Object[][] {{"1.16.5", 3, 3}, {"1.15.2", 3, 3}, {"1.17.1", 3, 2}, {"1.20.1", 3, 2}, {"1.20.1", 4, 3}, {"1.16.5", 2, 1}}) {
            ClassNode n = mixin("net/minecraft/client/MouseHandler");
            MethodNode h = handler(n, "(D)D", MODIFY_VARIABLE, "turnPlayer()V", at("STORE", null));
            AnnotationNode a = injector(h);
            a.values.add("ordinal");
            a.values.add(c[1]);
            Mixin1201.Stats st = new Mixin1201.Stats();
            st.repair.source = (String) c[0];
            Mixin1201.apply(n, Map.of(), new Mc1201Hierarchy(), Mc1201Tables.forSource((String) c[0]), st);
            assertEquals(c[2], a.values.get(a.values.indexOf("ordinal") + 1), c[0] + " double " + c[1]);
            assertEquals("turnPlayer(D)V", selector(h));
        }
    }
}
