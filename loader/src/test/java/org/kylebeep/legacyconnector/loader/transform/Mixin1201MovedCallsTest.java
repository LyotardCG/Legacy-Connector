package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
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
import org.objectweb.asm.tree.VarInsnNode;

/** Hooks whose work 1.21.1 does behind another signature or at another place (rows the survey led to), against the real member index. */
class Mixin1201MovedCallsTest implements Opcodes {
    private static final String INJECT = "Lorg/spongepowered/asm/mixin/injection/Inject;";
    private static final String VARIABLE = "Lorg/spongepowered/asm/mixin/injection/ModifyVariable;";
    private static final String REDIRECT = "Lorg/spongepowered/asm/mixin/injection/Redirect;";
    private static final String ARG = "Lorg/spongepowered/asm/mixin/injection/ModifyArg;";
    private static final String VALUE = "Lcom/llamalad7/mixinextras/injector/ModifyExpressionValue;";
    private static final String CI = "Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfo;";
    private static final String CIR = "Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfoReturnable;";
    private static final String POSE = "Lcom/mojang/blaze3d/vertex/PoseStack;";
    private static final String GRAPHICS = "Lnet/minecraft/client/gui/GuiGraphics;";
    private static final String COMPONENT = "Lnet/minecraft/network/chat/Component;";

    @Test
    void aLayersColoursComeFromThePackedOne() {
        String head = "(Lnet/minecraft/client/model/EntityModel;Lnet/minecraft/resources/ResourceLocation;" + POSE
                + "Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/entity/LivingEntity;";
        ClassNode n = mixin("net/minecraft/client/renderer/entity/layers/RenderLayer");
        hook(n, ACC_STATIC, "hide", head + "FFF" + CI + ")V", INJECT, "renderColoredCutoutModel" + head + "FFF)V", "HEAD", null);
        run(n);
        MethodNode w = n.methods.stream().filter(m -> m.name.startsWith("hide$")).findFirst().orElseThrow();
        assertEquals(head + "I" + CI + ")V", w.desc);
        assertEquals(List.of("colorRed", "colorGreen", "colorBlue", "hide"), calls(w));
    }

    @Test
    void theNetherPortalStepIsLeftOutForEndPortals() {
        ClassNode n = mixin("net/minecraft/world/entity/Entity");
        hook(n, 0, "stay", "(" + CI + ")V", INJECT, "handleNetherPortal", "INVOKE",
                "Lnet/minecraft/world/entity/Entity;changeDimension(Lnet/minecraft/server/level/ServerLevel;)Lnet/minecraft/world/entity/Entity;");
        run(n);
        MethodNode w = n.methods.stream().filter(m -> m.name.startsWith("stay$")).findFirst().orElseThrow();
        assertTrue(selector(w).startsWith("handlePortal"), selector(w));
        assertEquals("Lnet/minecraft/world/entity/Entity;changeDimension(Lnet/minecraft/world/level/portal/DimensionTransition;)Lnet/minecraft/world/entity/Entity;", at(w, "target"));
        assertEquals(List.of("notInEndPortal", "stay"), calls(w));
    }

    @Test
    void aPlayersAttackIsAskedOfTheLevelsDamageSources() {
        String src = "(Lnet/minecraft/world/entity/player/Player;)Lnet/minecraft/world/damagesource/DamageSource;";
        ClassNode n = mixin("net/minecraft/world/entity/player/Player");
        MethodNode h = hook(n, 0, "pierce", "(Lnet/minecraft/world/damagesource/DamageSource;)Lnet/minecraft/world/damagesource/DamageSource;", VALUE, "attack", "INVOKE",
                "Lnet/minecraft/world/damagesource/DamageSource;playerAttack" + src);
        run(n);
        assertEquals("Lnet/minecraft/world/damagesource/DamageSources;playerAttack" + src, at(h, "target"));
    }

    /** Open Parties and Claims' dispenser hook: the captured level and position are the first and third parameter now. */
    @Test
    void aDispensersHookKeepsItsPositionBesideTheNewState() {
        String item = "Lnet/minecraft/core/dispenser/DispenseItemBehavior;", level = "Lnet/minecraft/server/level/ServerLevel;", pos = "Lnet/minecraft/core/BlockPos;";
        ClassNode n = mixin("net/minecraft/world/level/block/DispenserBlock");
        hook(n, 0, "claimed", "(" + item + level + pos + ")" + item, VARIABLE, "dispenseFrom", "INVOKE_ASSIGN",
                "Lnet/minecraft/world/level/block/DispenserBlock;getDispenseMethod(Lnet/minecraft/world/item/ItemStack;)" + item);
        run(n);
        String now = "(" + item + level + "Lnet/minecraft/world/level/block/state/BlockState;" + pos + ")" + item;
        MethodNode w = n.methods.stream().filter(m -> m.desc.equals(now)).findFirst()
                .orElseThrow(() -> new AssertionError(n.methods.stream().map(m -> m.name + m.desc).toList().toString()));
        assertTrue(at(w, "target").contains("getDispenseMethod(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/item/ItemStack;)"), at(w, "target"));
    }

    @Test
    void whatIsDrawnBesideTheGameKeepsItsPlace() {
        ClassNode n = mixin("net/minecraft/client/renderer/GameRenderer");
        MethodNode totem = hook(n, 0, "totem", "(" + CI + ")V", INJECT, "render", "INVOKE", "Lnet/minecraft/client/renderer/GameRenderer;renderItemActivationAnimation(IIF)V");
        run(n);
        assertEquals("Lnet/minecraft/client/renderer/GameRenderer;renderItemActivationAnimation(" + GRAPHICS + "F)V", at(totem, "target"));

        n = mixin("net/minecraft/client/Minecraft");
        MethodNode toasts = hook(n, 0, "toasts", "(" + CI + ")V", INJECT, "runTick(Z)V", "INVOKE", "Lnet/minecraft/client/gui/components/toasts/ToastComponent;render(" + POSE + ")V");
        run(n);
        assertEquals("Lnet/neoforged/neoforge/client/ClientHooks;fireRenderFramePost(Lnet/minecraft/client/DeltaTracker;)V", at(toasts, "target"));
        assertEquals("runTick(Z)V", selector(toasts));
    }

    @Test
    void aSlotsMarkIsDrawnAfterItsContents() {
        String screen = "net/minecraft/client/gui/screens/inventory/AbstractContainerScreen", slot = "Lnet/minecraft/world/inventory/Slot;";
        ClassNode n = mixin(screen);
        hook(n, 0, "mark", "(" + POSE + slot + CI + ")V", INJECT, "renderSlot(" + POSE + slot + ")V", "INVOKE", "Lnet/minecraft/client/renderer/entity/ItemRenderer;"
                + "renderGuiItemDecorations(Lnet/minecraft/client/gui/Font;Lnet/minecraft/world/item/ItemStack;IILjava/lang/String;)V");
        run(n);
        MethodNode w = n.methods.stream().filter(m -> m.name.startsWith("mark$")).findFirst().orElseThrow();
        assertEquals("renderSlot(" + GRAPHICS + slot + ")V", selector(w));
        assertTrue(at(w, "target").startsWith("L" + screen + ";renderSlotContents("), at(w, "target"));
        assertEquals("AFTER", at(w, "shift"));
    }

    @Test
    void theDebugFlagOfTheCrosshairIsTheOverlaysAnswer() {
        for (String old : List.of(GRAPHICS, POSE)) {
            ClassNode n = mixin("net/minecraft/client/gui/Gui");
            MethodNode h = hook(n, 0, "debug", "(Z)Z", VALUE, "renderCrosshair(" + old + ")V", "FIELD", "Lnet/minecraft/client/Options;renderDebug:Z");
            run(n);
            assertEquals("INVOKE", at(h, "value"));
            assertEquals("Lnet/minecraft/client/gui/components/DebugScreenOverlay;showDebugScreen()Z", at(h, "target"));
            assertEquals("renderCrosshair(" + GRAPHICS + "Lnet/minecraft/client/DeltaTracker;)V", selector(h));
        }
    }

    @Test
    void videoOptionsAreAddedWhereTheListIsFilled() {
        ClassNode n = mixin("net/minecraft/client/gui/screens/options/VideoSettingsScreen");
        MethodNode h = hook(n, 0, "option", "(" + CI + ")V", INJECT, "init()V", "INVOKE", "Lnet/minecraft/client/gui/components/OptionsList;addBig(Lnet/minecraft/client/OptionInstance;)I");
        run(n);
        assertEquals("addOptions()V", selector(h));
        assertEquals("Lnet/minecraft/client/gui/components/OptionsList;addBig(Lnet/minecraft/client/OptionInstance;)V", at(h, "target"));
    }

    @Test
    void aSoundsRangeIsChangedInBothOverloads() {
        String level = "net/minecraft/server/level/ServerLevel", tail = "Lnet/minecraft/sounds/SoundSource;FFJ)V";
        for (String who : List.of("DDD", "Lnet/minecraft/world/entity/Entity;")) {
            String head = "playSeededSound(Lnet/minecraft/world/entity/player/Player;" + who;
            ClassNode n = mixin(level);
            MethodNode h = hook(n, 0, "range", "(D)D", ARG, head + "Lnet/minecraft/sounds/SoundEvent;" + tail, "INVOKE", "Lnet/minecraft/server/players/PlayerList;"
                    + "broadcast(Lnet/minecraft/world/entity/player/Player;DDDDLnet/minecraft/resources/ResourceKey;Lnet/minecraft/network/protocol/Packet;)V");
            h.visibleAnnotations.get(0).values.addAll(List.of("index", 4));
            run(n);
            assertEquals(head + "Lnet/minecraft/core/Holder;" + tail, selector(h));
        }
    }

    /** No row: a value or call hook of a 1.19.2 GUI method that takes no pose stack itself follows the method to its graphics. */
    @Test
    void aGuiMethodsInnerHooksFollowItsGraphics() {
        ClassNode n = mixin("net/minecraft/client/gui/screens/inventory/MerchantScreen");
        MethodNode title = hook(n, 0, "title", "(" + COMPONENT + ")" + COMPONENT, VARIABLE, "renderLabels(" + POSE + "II)V", "INVOKE",
                "Lnet/minecraft/client/gui/Font;width(Lnet/minecraft/network/chat/FormattedText;)I");
        run(n);
        assertEquals("renderLabels(" + GRAPHICS + "II)V", selector(title));

        n = mixin("net/minecraft/client/gui/components/toasts/ToastComponent");
        MethodNode empty = hook(n, 0, "empty", "(Ljava/util/Deque;)Z", REDIRECT, "render(" + POSE + ")V", "INVOKE", "Ljava/util/Deque;isEmpty()Z");
        run(n);
        assertEquals("render(" + GRAPHICS + ")V", selector(empty));
    }

    /** One that does take the pose stack would get the wrong object: it is not moved by that rule. */
    @Test
    void aHookThatTakesThePoseStackIsNotMovedUnchanged() {
        ClassNode n = mixin("net/minecraft/client/gui/components/toasts/ToastComponent");
        hook(n, 0, "empty", "(Ljava/util/Deque;" + POSE + ")Z", REDIRECT, "render(" + POSE + ")V", "INVOKE", "Ljava/util/Deque;isEmpty()Z");
        Mixin1201.Stats st = new Mixin1201.Stats();
        Mixin1201.apply(n, Map.of(), new Mc1201Hierarchy(), Mc1201Tables.get(), st);
        for (MethodNode m : n.methods) {
            if (m.visibleAnnotations != null && selector(m).contains("GuiGraphics")) assertTrue(m.desc.contains("GuiGraphics"), m.name + m.desc);
        }
    }

    /** 1.21.1's ItemStack(Holder) is not 1.20.1's ItemStack(CompoundTag): the hook ran for every stack made from an item, with the item for its tag. */
    @Test
    void aStackReadFromItsTagIsNotOneMadeFromAnItem() {
        String tag = "(Lnet/minecraft/nbt/CompoundTag;)V";
        ClassNode n = mixin("net/minecraft/world/item/ItemStack");
        MethodNode h = hook(n, 0, "loaded", "(Lnet/minecraft/nbt/CompoundTag;" + CI + ")V", INJECT, "<init>" + tag, "RETURN", null);
        run(n);
        assertEquals("lc$loaded" + tag, selector(h));
        assertEquals("(Lnet/minecraft/nbt/CompoundTag;" + CI + ")V", h.desc);
        // a selector its author left in Yarn's names
        n = mixin("net/minecraft/world/item/ItemStack");
        h = hook(n, 0, "loaded", "(Lnet/minecraft/nbt/CompoundTag;" + CI + ")V", INJECT, "<init>(Lnet/minecraft/nbt/NbtCompound;)V", "RETURN", null);
        run(n);
        assertEquals("lc$loaded" + tag, selector(h));
    }

    /** The dragon fight was made from a tag up to 1.19.4 and from a record since: hooks of that constructor run on the put-back method, with the tag. */
    @Test
    void aDragonFightReadFromItsTagKeepsItsHook() {
        String args = "(Lnet/minecraft/server/level/ServerLevel;JLnet/minecraft/nbt/CompoundTag;";
        for (String selector : List.of("<init>", "<init>" + args + ")V")) {
            ClassNode n = mixin("net/minecraft/world/level/dimension/end/EndDragonFight");
            MethodNode h = hook(n, 0, "loaded", args + CI + ")V", INJECT, selector, "RETURN", null);
            run(n);
            assertEquals("lc$loaded" + args + ")V", selector(h));
        }
    }

    /** DecoratedPotPatterns.getResourceKey(item) is getPatternFromItem(item), by name alone and with a refmap's descriptor. */
    @Test
    void aSherdsPatternIsAskedUnderItsNewName() {
        String desc = "(Lnet/minecraft/world/item/Item;)Lnet/minecraft/resources/ResourceKey;";
        for (String selector : List.of("getResourceKey", "getResourceKey" + desc)) {
            ClassNode n = mixin("net/minecraft/world/level/block/entity/DecoratedPotPatterns");
            MethodNode h = hook(n, ACC_STATIC, "sherd", "(Lnet/minecraft/world/item/Item;" + CIR + ")V", INJECT, selector, "HEAD", null);
            run(n);
            assertTrue(selector(h).startsWith("getPatternFromItem"), selector(h));
        }
    }

    /** WrittenBookItem.getPageCount was the lectern's question; the lectern counts the pages itself. */
    @Test
    void aBooksPageCountIsTheLecterns() {
        String desc = "(Lnet/minecraft/world/item/ItemStack;)I";
        ClassNode n = mixin("net/minecraft/world/item/WrittenBookItem");
        MethodNode h = hook(n, ACC_STATIC, "pages", "(Lnet/minecraft/world/item/ItemStack;" + CIR + ")V", INJECT, "getPageCount" + desc, "HEAD", null);
        run(n);
        assertTrue(selector(h).startsWith("getPageCount"), selector(h));
        AnnotationNode mixin = n.invisibleAnnotations.get(0);
        assertEquals("[Lnet/minecraft/world/level/block/entity/LecternBlockEntity;]", String.valueOf(mixin.values.get(mixin.values.indexOf("value") + 1)));
    }

    @Test
    void aConnectionsEndIsToldWithItsDetails() {
        ClassNode n = mixin("net/minecraft/network/Connection");
        MethodNode h = hook(n, 0, "left", "(" + CI + ")V", INJECT, "handleDisconnection()V", "INVOKE", "Lnet/minecraft/network/PacketListener;onDisconnect(" + COMPONENT + ")V");
        run(n);
        assertEquals("Lnet/minecraft/network/PacketListener;onDisconnect(Lnet/minecraft/network/DisconnectionDetails;)V", at(h, "target"));
    }

    /** ServerPlayer.updateOptions takes the settings; the handler gets the packet it read them from. */
    @Test
    void aPlayersSettingsComeInTheirPacket() {
        String packet = "Lnet/minecraft/network/protocol/common/ServerboundClientInformationPacket;";
        ClassNode n = mixin("net/minecraft/server/level/ServerPlayer");
        hook(n, 0, "options", "(" + packet + CI + ")V", INJECT, "updateOptions(" + packet + ")V", "TAIL", null);
        run(n);
        MethodNode w = n.methods.stream().filter(m -> m.name.startsWith("options$")).findFirst().orElseThrow();
        assertEquals("(Lnet/minecraft/server/level/ClientInformation;" + CI + ")V", w.desc);
        assertEquals(List.of("packet", "options"), calls(w));
    }

    /** 1.18.2's static load(tag) answers the map: 1.16's void load(tag) is another method, with a row of its own. */
    @Test
    void aMapsStaticLoadIsNotTakenForTheOldInstanceOne() {
        String tag = "Lnet/minecraft/nbt/CompoundTag;", map = "Lnet/minecraft/world/level/saveddata/maps/MapItemSavedData;";
        for (String selector : List.of("load", "load(" + tag + ")" + map)) {
            ClassNode n = mixin("net/minecraft/world/level/saveddata/maps/MapItemSavedData");
            hook(n, ACC_STATIC, "loaded", "(" + tag + CIR + ")V", INJECT, selector, "RETURN", null);
            run(n);
            for (MethodNode m : n.methods) for (List<AnnotationNode> all : java.util.Arrays.asList(m.visibleAnnotations, m.invisibleAnnotations))
                if (all != null) for (AnnotationNode a : all) assertTrue(!String.valueOf(a.values).contains("lc$load"), selector + " " + m.name + a.values);
        }
        ClassNode n = mixin("net/minecraft/world/level/saveddata/maps/MapItemSavedData");
        hook(n, 0, "loaded", "(" + tag + CI + ")V", INJECT, "load", "RETURN", null);
        run(n);
        MethodNode old = n.methods.stream().filter(m -> m.name.startsWith("loaded$")).findFirst().orElseThrow();
        assertTrue(selector(old).startsWith("lc$load"), selector(old));
    }

    @Test
    void theWanderingTradersSpawnKeepsItsHook() {
        String level = "Lnet/minecraft/server/level/ServerLevel;", pos = "Lnet/minecraft/core/BlockPos;", reason = "Lnet/minecraft/world/entity/MobSpawnType;";
        ClassNode n = mixin("net/minecraft/world/entity/npc/WanderingTraderSpawner");
        MethodNode h = hook(n, 0, "trader", "(" + level + CIR + ")V", INJECT, "spawn", "INVOKE", "Lnet/minecraft/world/entity/EntityType;spawn(" + level
                + "Lnet/minecraft/nbt/CompoundTag;" + COMPONENT + "Lnet/minecraft/world/entity/player/Player;" + pos + reason + "ZZ)Lnet/minecraft/world/entity/Entity;");
        run(n);
        assertEquals("Lnet/minecraft/world/entity/EntityType;spawn(" + level + pos + reason + ")Lnet/minecraft/world/entity/Entity;", at(h, "target"));
    }

    /** 1.19.2 and 1.18.2 (netty's listener) shapes of Connection.doSendPacket. */
    @Test
    void aSentPacketComesWithItsProtocol() {
        String packet = "Lnet/minecraft/network/protocol/Packet;", protocol = "Lnet/minecraft/network/ConnectionProtocol;", now = "Lnet/minecraft/network/PacketSendListener;";
        for (String listener : List.of(now, "Lio/netty/util/concurrent/GenericFutureListener;")) {
            String old = packet + listener + protocol + protocol;
            ClassNode n = mixin("net/minecraft/network/Connection");
            hook(n, 0, "sent", "(" + old + CI + ")V", INJECT, "doSendPacket(" + old + ")V", "HEAD", null);
            run(n);
            MethodNode w = n.methods.stream().filter(m -> m.name.startsWith("sent$")).findFirst().orElseThrow();
            assertEquals("(" + packet + now + "Z" + CI + ")V", w.desc);
            assertEquals(listener.equals(now) ? List.of("protocol", "protocol", "sent") : List.of("futureListener", "protocol", "protocol", "sent"), calls(w));
        }
    }

    @Test
    void aJukeboxsTickRunsOnTheInstance() {
        String args = "(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;";
        for (String selector : List.of("tick", "tick" + args + ")V")) {
            ClassNode n = mixin("net/minecraft/world/level/block/entity/JukeboxBlockEntity");
            MethodNode h = hook(n, 0, "turn", args + CI + ")V", INJECT, selector, "TAIL", null);
            run(n);
            MethodNode at = n.methods.stream().filter(m -> m.name.startsWith("turn$")).findFirst().orElse(h);
            assertEquals("lc$tick" + args + ")V", selector(at));
        }
    }

    /** Only a registry's entry class comes out of a holder; no overload takes another type, so the hook is left out and not run with the wrong value. */
    @Test
    void aHolderIsNotConvertedToATypeWithoutARegistry() {
        ClassNode n = mixin("net/minecraft/world/item/ItemStack");
        hook(n, 0, "sound", "(Lnet/minecraft/world/phys/Vec3;" + CI + ")V", INJECT, "<init>(Lnet/minecraft/world/phys/Vec3;)V", "RETURN", null);
        Mixin1201.Stats st = new Mixin1201.Stats();
        Mixin1201.apply(n, Map.of(), new Mc1201Hierarchy(), Mc1201Tables.get(), st);
        assertEquals(1, st.repair.dropped, String.valueOf(st.repair.notes));
    }

    private static void run(ClassNode n) {
        Mixin1201.Stats st = new Mixin1201.Stats();
        Mixin1201.apply(n, Map.of(), new Mc1201Hierarchy(), Mc1201Tables.get(), st);
        assertEquals(0, st.repair.dropped, String.valueOf(st.repair.notes));
        assertTrue(st.droppedClasses.isEmpty(), String.valueOf(st.dropped));
    }

    private static ClassNode mixin(String target) {
        ClassNode n = new ClassNode();
        n.version = V17;
        n.access = ACC_PUBLIC;
        n.name = "m/HookMixin";
        n.superName = "java/lang/Object";
        AnnotationNode a = new AnnotationNode("Lorg/spongepowered/asm/mixin/Mixin;");
        a.values = new ArrayList<>(List.of("value", new ArrayList<Object>(List.of(Type.getObjectType(target)))));
        n.invisibleAnnotations = new ArrayList<>(List.of(a));
        return n;
    }

    /** A handler that answers its first argument (0 for another type), or nothing. */
    private static MethodNode hook(ClassNode n, int access, String name, String desc, String injector, String selector, String point, String target) {
        MethodNode m = new MethodNode(ACC_PRIVATE | access, name, desc, null, null);
        Type ret = Type.getReturnType(desc);
        if (ret.getSort() != Type.VOID) {
            if (Type.getArgumentTypes(desc)[0].equals(ret)) m.instructions.add(new VarInsnNode(ret.getOpcode(ILOAD), access == ACC_STATIC ? 0 : 1));
            else m.instructions.add(new InsnNode(ICONST_0));
        }
        m.instructions.add(new InsnNode(ret.getOpcode(IRETURN)));
        m.maxLocals = 14;
        m.maxStack = 2;
        AnnotationNode at = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/At;");
        at.values = new ArrayList<>(List.of("value", point));
        if (target != null) at.values.addAll(List.of("target", target));
        AnnotationNode a = new AnnotationNode(injector);
        boolean list = injector.equals(INJECT) || injector.equals(VALUE);
        a.values = new ArrayList<>(List.of("method", new ArrayList<Object>(List.of(selector)), "at", list ? new ArrayList<Object>(List.of(at)) : at));
        m.visibleAnnotations = new ArrayList<>(List.of(a));
        n.methods.add(m);
        return m;
    }

    private static List<String> calls(MethodNode m) {
        List<String> out = new ArrayList<>();
        for (AbstractInsnNode i : m.instructions) if (i instanceof MethodInsnNode c) out.add(c.name);
        return out;
    }

    private static AnnotationNode injector(MethodNode m) {
        return (m.visibleAnnotations != null && !m.visibleAnnotations.isEmpty() ? m.visibleAnnotations : m.invisibleAnnotations).get(0);
    }

    @SuppressWarnings("unchecked")
    private static String selector(MethodNode m) {
        AnnotationNode a = injector(m);
        return (String) ((List<Object>) a.values.get(a.values.indexOf("method") + 1)).get(0);
    }

    private static String at(MethodNode m, String key) {
        AnnotationNode a = injector(m);
        Object v = a.values.get(a.values.indexOf("at") + 1);
        AnnotationNode at = (AnnotationNode) (v instanceof List<?> l ? l.get(0) : v);
        int i = at.values == null ? -1 : at.values.indexOf(key);
        Object found = i < 0 ? null : at.values.get(i + 1);
        return found instanceof String[] e ? e[1] : (String) found;
    }
}
