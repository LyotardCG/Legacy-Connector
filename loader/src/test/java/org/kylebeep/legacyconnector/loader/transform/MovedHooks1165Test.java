package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.loader.transform.mixin1201.HostIndex;
import org.kylebeep.legacyconnector.loader.transform.mixin1201.InjectionRepair;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/** Hooks of 1.13.2 to 1.16.5 mods into methods 1.17 to 1.21.1 renamed or asks in another shape, each run through the whole proof against the 1.21.1 member index. */
class MovedHooks1165Test implements Opcodes {
    private static final String CI = "Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfo;";
    private static final String CIR = "Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfoReturnable;";
    private static final String INJECT = "Lorg/spongepowered/asm/mixin/injection/Inject;";
    private static final String GRAPHICS = "Lnet/minecraft/client/gui/GuiGraphics;";
    private static final String POSE = "Lcom/mojang/blaze3d/vertex/PoseStack;";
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
        return moved(n, "1.20.1");
    }

    /** {@link #moved(ClassNode)} for a jar built for {@code source}: some rows hold for one version alone. */
    private static MethodNode moved(ClassNode n, String source) {
        Mixin1201.Stats st = new Mixin1201.Stats();
        st.repair.source = source;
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

    private static final String BLOCK = "Lnet/minecraft/world/level/block/Block;";
    private static final String STATE = "Lnet/minecraft/world/level/block/state/BlockState;";
    private static final String POS = "Lnet/minecraft/core/BlockPos;";

    /** An {@code @Inject} at the head follows to {@code selector}; {@code calls}: what the wrapper calls around the mod's handler (none: no wrapper needed). */
    private static void follows(String owner, String name, String oldArgs, String ret, boolean isStatic, String selector, String... calls) {
        ClassNode n = mixin(owner);
        MethodNode h = handler(n, "(" + oldArgs + (ret.equals("V") ? CI : CIR) + ")V", INJECT, name + "(" + oldArgs + ")" + ret, at("HEAD", null));
        if (isStatic) {
            h.access |= ACC_STATIC;
            for (AbstractInsnNode i : h.instructions) if (i instanceof VarInsnNode v) v.var--;
        }
        MethodNode w = moved(n);
        assertEquals(selector, selector(w));
        assertEquals(isStatic, (w.access & ACC_STATIC) != 0);
        assertEquals(List.of(calls), calls(w));
    }

    @Test
    void renamedQuestionsAndPacketsKeepTheHandler() {
        follows("net/minecraft/client/Minecraft", "isEntityGlowing", "Lnet/minecraft/world/entity/Entity;", "Z", false,
                "shouldEntityAppearGlowing(Lnet/minecraft/world/entity/Entity;)Z");
        follows("net/minecraft/server/level/ServerLevel", "findLightingTargetAround", POS, POS, false, "findLightningTargetAround(" + POS + ")" + POS);
        String packet = "Lnet/minecraft/network/protocol/game/ClientboundLevelChunkWithLightPacket;";
        follows("net/minecraft/client/multiplayer/ClientPacketListener", "handleLevelChunk", packet, "V", false, "handleLevelChunkWithLight(" + packet + ")V");
    }

    @Test
    void questionsAboutABlockGetItFromTheState() {
        follows("net/minecraft/world/level/block/Block", "isExceptionForConnection", BLOCK, "Z", true, "isExceptionForConnection(" + STATE + ")Z", "blockOf", "hook");
        follows("net/minecraft/world/level/block/entity/BlockEntityType", "isValid", BLOCK, "Z", false, "isValid(" + STATE + ")Z", "blockOf", "hook");
        follows("net/minecraft/world/level/levelgen/feature/Feature", "isDirt", BLOCK, "Z", true, "isDirt(" + STATE + ")Z", "blockOf", "hook");
        follows("net/minecraft/world/entity/LivingEntity", "canStandOnFluid", "Lnet/minecraft/world/level/material/Fluid;", "Z", false,
                "canStandOnFluid(Lnet/minecraft/world/level/material/FluidState;)Z", "fluidOf", "hook");
    }

    @Test
    void movedMethodsRebuildTheOldArguments() {
        follows("net/minecraft/client/multiplayer/ClientLevel", "setKnownState", POS + STATE, "V", false, "setServerVerifiedBlockState(" + POS + STATE + "I)V", "hook");
        String kill = "Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/LivingEntity;";
        follows("net/minecraft/world/entity/monster/Zombie", "killed", kill, "V", false, "killedEntity(" + kill + ")Z", "hook", "diesAsUsual");
        String grid = "Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/inventory/CraftingContainer;"
                + "Lnet/minecraft/world/inventory/ResultContainer;";
        follows("net/minecraft/world/inventory/CraftingMenu", "slotChangedCraftingGrid", "I" + grid, "V", true,
                "slotChangedCraftingGrid(Lnet/minecraft/world/inventory/AbstractContainerMenu;" + grid + "Lnet/minecraft/world/item/crafting/RecipeHolder;)V", "menuId", "hook");
        follows("net/minecraft/world/item/crafting/SmithingTransformRecipe", "assemble", "Lnet/minecraft/world/Container;", "Lnet/minecraft/world/item/ItemStack;", false,
                "assemble(Lnet/minecraft/world/item/crafting/SmithingRecipeInput;Lnet/minecraft/core/HolderLookup$Provider;)Lnet/minecraft/world/item/ItemStack;", "smithingSlots", "hook");
        follows("net/minecraft/client/Minecraft", "startAttack", "", "V", false, "startAttack()Z", "hook", "unchanged");
        follows("net/minecraft/client/resources/language/LanguageManager", "setSelected", "Lnet/minecraft/client/resources/language/LanguageInfo;", "V", false,
                "setSelected(Ljava/lang/String;)V", "languageOf", "hook");
        follows("net/minecraft/world/level/levelgen/feature/trunkplacers/TrunkPlacer", "setDirtAt", "Lnet/minecraft/world/level/LevelSimulatedRW;" + POS, "V", true,
                "setDirtAt(Lnet/minecraft/world/level/LevelSimulatedReader;Ljava/util/function/BiConsumer;Lnet/minecraft/util/RandomSource;" + POS
                        + "Lnet/minecraft/world/level/levelgen/feature/configurations/TreeConfiguration;)V", "treeLevel", "hook");
    }

    @Test
    void screenHooksFollow() {
        String sprite = "Lnet/minecraft/client/renderer/texture/TextureAtlasSprite;", slot = "Lnet/minecraft/world/inventory/Slot;";
        follows("net/minecraft/client/renderer/ScreenEffectRenderer", "renderTex", "Lnet/minecraft/client/Minecraft;" + sprite + POSE, "V", true,
                "renderTex(" + sprite + POSE + ")V", "client", "hook");
        follows("net/minecraft/client/gui/screens/inventory/EffectRenderingInventoryScreen", "renderEffects", POSE, "V", false, "renderEffects(" + GRAPHICS + "II)V", "poseOf", "hook");
        follows(SCREEN, "moveItems", POSE + slot, "V", false, "renderSlot(" + GRAPHICS + slot + ")V", "poseOf", "hook");
        follows("net/minecraft/client/gui/components/EditBox", "onFocusedChanged", "Z", "V", false, "setFocused(Z)V", "hook");
        follows("net/minecraft/client/gui/screens/Screen", "renderDirtBackground", "I", "V", false, "renderMenuBackground(" + GRAPHICS + ")V", "dirtDrawn", "noOffset", "hook");
        follows("net/minecraft/client/Camera", "getFluidInCamera", "", "Lnet/minecraft/world/level/material/FluidState;", false,
                "getFluidInCamera()Lnet/minecraft/world/level/material/FogType;", "getId", "isCancellable", "getReturnValue", "fluidOfFog", "<init>",
                "hook", "getReturnValue", "getReturnValue", "fogOfFluid", "propagateValue");
    }

    @Test
    void putBackMethodsKeepTheirHooks() {
        follows("net/minecraft/client/player/LocalPlayer", "chat", "Ljava/lang/String;", "V", false, "chat(Ljava/lang/String;)V");
        String drag = "Lnet/minecraft/world/level/BlockGetter;" + POS;
        follows("net/minecraft/world/level/block/BubbleColumnBlock", "getDrag", drag, "Z", true, "getDrag(" + drag + ")Z");
        String tooltip = POSE + "Lnet/minecraft/world/item/ItemStack;II";
        follows("net/minecraft/client/gui/screens/Screen", "renderTooltip", tooltip, "V", false, "renderTooltip(" + tooltip + ")V");
        follows("net/minecraft/world/level/chunk/ChunkGenerator", "generateStrongholds", "", "V", false, "generateStrongholds()V");
    }

    /** The old shape with the player is handed on; the one 1.21.1 has stays (the numbers are LevelEventHooks1201's). */
    @Test
    void theRenderersEventHooksFollow() {
        String player = "Lnet/minecraft/world/entity/player/Player;", now = "levelEvent(I" + POS + "I)V";
        follows("net/minecraft/client/renderer/LevelRenderer", "levelEvent", player + "I" + POS + "I", "V", false, now, "noPlayer", "hook");
    }

    private static AnnotationNode pointAt(String value, String target, Object... more) {
        AnnotationNode at = at(value, target);
        at.values.addAll(List.of(more));
        return at;
    }

    /** Abnormals Core and Valhelsia Core: a button after the main hand's, by the count (1.16) or the first variable (1.18.2). */
    @Test
    void aButtonOfTheSkinScreenIsAddedInTheOldInit() {
        String modify = "Lorg/spongepowered/asm/mixin/injection/ModifyVariable;", widget = "Lnet/minecraft/client/gui/components/AbstractWidget;";
        String screen = "net/minecraft/client/gui/screens/options/SkinCustomizationScreen", add = "L" + screen + ";addButton(" + widget + ")" + widget;
        ClassNode n = mixin(screen);
        handler(n, "(I)I", modify, "init()V", pointAt("INVOKE", add, "ordinal", 1), "ordinal", 0);
        MethodNode w = moved(n);
        assertEquals("lc$legacyInit()V", selector(w));
        assertEquals(add, value((AnnotationNode) value(injector(w), "at"), "target"));
        assertEquals(1, value((AnnotationNode) value(injector(w), "at"), "ordinal"));
        String create = "Lorg/kylebeep/legacyconnector/v1_16_5/client/CycleOption1165;createButton(Lnet/minecraft/client/Options;III)" + widget;
        n = mixin(screen);
        handler(n, "(I)I", modify, "init()V", pointAt("INVOKE", create), "index", 1);
        w = moved(n);
        assertEquals("lc$legacyInit()V", selector(w));
        assertEquals(create, value((AnnotationNode) value(injector(w), "at"), "target"));
        assertEquals(1, value(injector(w), "index"));
    }

    /** Endergetic: the block below by the ninth call of the method, and the end stone it is compared with by the first jump. */
    @Test
    void theGroundOfAChorusFlowerIsComparedAsBefore() {
        String redirect = "Lorg/spongepowered/asm/mixin/injection/Redirect;", flower = "net/minecraft/world/level/block/ChorusFlowerBlock";
        String args = STATE + "Lnet/minecraft/server/level/ServerLevel;" + POS, tick = "randomTick(" + args + "Lnet/minecraft/util/RandomSource;)V";
        String ground = "lc$legacyGround(" + args + "Ljava/util/Random;)V";
        ClassNode n = mixin(flower);
        handler(n, "(" + STATE + ")" + BLOCK, redirect, tick, pointAt("INVOKE", null, "ordinal", 8));
        MethodNode w = moved(n, "1.16.5");
        AnnotationNode at = (AnnotationNode) value(injector(w), "at");
        assertEquals(ground, selector(w));
        assertEquals(STATE + "getBlock()" + BLOCK, value(at, "target"));
        assertEquals(0, value(at, "ordinal"));
        n = mixin(flower);
        handler(n, "(" + args + "Ljava/util/Random;)" + BLOCK, redirect, tick, pointAt("JUMP", null, "opcode", IF_ACMPNE, "ordinal", 0));
        w = moved(n, "1.16.5");
        assertEquals(ground, selector(w));
        assertEquals("(" + args + "Ljava/util/Random;)" + BLOCK, w.desc);
        assertEquals("JUMP", value((AnnotationNode) value(injector(w), "at"), "value"));
    }

    /** Integrated Dynamics, Ars Nouveau (at the returns) and UtilitiX (the call inside): 1.21.1's Level only inherits the methods. */
    @Test
    void hooksOfALevelsSignalsStay() {
        String level = "net/minecraft/world/level/Level", side = "Lnet/minecraft/core/Direction;", redirect = "Lorg/spongepowered/asm/mixin/injection/Redirect;";
        ClassNode n = mixin(level);
        handler(n, "(" + POS + side + CIR + ")V", INJECT, "getSignal(" + POS + side + ")I", at("RETURN", null));
        assertEquals("getSignal(" + POS + side + ")I", selector(moved(n, "1.19.2")));
        n = mixin(level);
        handler(n, "(" + POS + CIR + ")V", INJECT, "L" + level + ";getDirectSignalTo(" + POS + ")I", at("RETURN", null));
        assertEquals("L" + level + ";getDirectSignalTo(" + POS + ")I", selector(moved(n, "1.19.2")));
        String call = "L" + level + ";getSignal(" + POS + side + ")I";
        n = mixin(level);
        MethodNode h = handler(n, "(L" + level + ";" + POS + side + ")I", redirect, "getBestNeighborSignal", at("INVOKE", call));
        h.instructions.clear();
        h.instructions.add(new InsnNode(ICONST_0));
        h.instructions.add(new InsnNode(IRETURN));
        MethodNode w = moved(n, "1.19.2");
        assertEquals("getBestNeighborSignal", selector(w));
        assertEquals(call, value((AnnotationNode) value(injector(w), "at"), "target"));
    }

    /** One annotation for the event and another method: it follows on the handler when that takes nothing; one that takes the old arguments keeps the other method. */
    @Test
    void anEventHookOfSeveralMethodsIsNotLostWhole() {
        String renderer = "net/minecraft/client/renderer/LevelRenderer", player = "Lnet/minecraft/world/entity/player/Player;";
        String old = "levelEvent(" + player + "I" + POS + "I)V", now = "levelEvent(I" + POS + "I)V", other = "allChanged()V";
        ClassNode n = mixin(renderer);
        MethodNode h = handler(n, "(" + CI + ")V", INJECT, old, at("HEAD", null));
        h.visibleAnnotations.get(0).values.set(1, new ArrayList<Object>(List.of(old, other)));
        InjectionRepair.Counts counts = new InjectionRepair.Counts();
        InjectionRepair.run(n, List.of(renderer), new McHostIndex1201(new Mc1201Hierarchy()), Map.of(), counts);
        assertEquals(List.of(h), n.methods);
        assertEquals(List.of(now, other), h.visibleAnnotations.get(0).values.get(1));
        assertEquals(0, counts.dropped, counts.notes.toString());

        n = mixin(renderer);
        h = handler(n, "(" + player + "I" + POS + "I" + CI + ")V", INJECT, old, at("HEAD", null));
        h.visibleAnnotations.get(0).values.set(1, new ArrayList<Object>(List.of(old, "kept")));
        counts = new InjectionRepair.Counts();
        // the 1.21.1 index, with one more method that still has the old arguments
        HostIndex real = new McHostIndex1201(new Mc1201Hierarchy());
        String d = "(" + player + "I" + POS + "I)V";
        HostIndex idx = (HostIndex) java.lang.reflect.Proxy.newProxyInstance(HostIndex.class.getClassLoader(), new Class<?>[] {HostIndex.class}, (p, m, args) ->
                m.getName().equals("methods") && args[1].equals("kept") ? new HostIndex.Lookup(List.of(d), List.of(d), true) : m.invoke(real, args));
        InjectionRepair.run(n, List.of(renderer), idx, Map.of(), counts);
        assertEquals(List.of("kept"), h.visibleAnnotations.get(0).values.get(1), counts.notes.toString());
        assertEquals(1, counts.dropped);
        assertEquals(1, counts.droppedTargets.size());
    }
}
