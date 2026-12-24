package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * The 1.16.5 GUI link gaps of the forge-client lane (session fc-gui, 2026-12-18): calls of a translated 1.16.5 class, already renamed as the remapper
 * leaves them, run through the real 1.16.5 chain (A1 .. D) and come out as calls that link on 1.21.1.
 */
class GuiGaps1165Test implements Opcodes {
    private static final String MIG1192 = "org/kylepitcock/legacyconnector/v1_19_2/migrate/";
    private static final String FONTS = MIG1192 + "Fonts1192";
    private static final String FONT = "net/minecraft/client/gui/Font";
    private static final String M4 = "Lorg/joml/Matrix4f;";
    private static final String MBS = "Lnet/minecraft/client/renderer/MultiBufferSource;";
    private static final String MODE = "Lnet/minecraft/client/gui/Font$DisplayMode;";
    private static final String FCS = "Lnet/minecraft/util/FormattedCharSequence;";

    static final Mc1201Tables CHAIN = Mc1201Tables.loadChain(ForwardStage.chainFrom("1.16.5"));

    static ClassNode cls(String name, String sup) {
        ClassNode n = new ClassNode();
        n.version = V17;
        n.access = ACC_PUBLIC;
        n.name = name;
        n.superName = sup;
        return n;
    }

    /** A method whose body is the given calls (operands are not pushed: the rows only look at the call instructions). */
    static MethodNode body(ClassNode n, MethodInsnNode... callsIn) {
        MethodNode m = new MethodNode(ACC_PUBLIC, "test" + n.methods.size(), "()V", null, null);
        m.maxLocals = 10;
        m.maxStack = 20;
        for (MethodInsnNode c : callsIn) m.instructions.add(c);
        m.instructions.add(new InsnNode(RETURN));
        n.methods.add(m);
        return m;
    }

    static List<MethodInsnNode> calls(MethodNode m) {
        List<MethodInsnNode> out = new ArrayList<>();
        for (AbstractInsnNode in : m.instructions) if (in instanceof MethodInsnNode c) out.add(c);
        return out;
    }

    static MethodInsnNode find(MethodNode m, String owner, String name) {
        for (MethodInsnNode c : calls(m)) if (c.owner.equals(owner) && c.name.equals(name)) return c;
        return null;
    }

    static MethodInsnNode find(MethodNode m, String owner, String name, String desc) {
        for (MethodInsnNode c : calls(m)) if (c.owner.equals(owner) && c.name.equals(name) && c.desc.equals(desc)) return c;
        return null;
    }

    static void apply(ClassNode... nodes) {
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        for (ClassNode n : nodes) h.add(n);
        for (ClassNode n : nodes) Mc1201Migration.apply(n, h, CHAIN);
    }

    @Test
    void fontInternalsTakeTheDisplayModeAndDrawInternalIsAHelper() {
        ClassNode n = cls("test/FontUser", "java/lang/Object");
        String renderS = "(Ljava/lang/String;FFIZ" + M4 + MBS + "ZII)F";
        String renderF = "(" + FCS + "FFIZ" + M4 + MBS + "ZII)F";
        MethodNode m = body(n,
                new MethodInsnNode(INVOKEVIRTUAL, FONT, "renderText", renderS, false),
                new MethodInsnNode(INVOKEVIRTUAL, FONT, "renderText", renderF, false),
                new MethodInsnNode(INVOKEVIRTUAL, FONT, "drawInternal", "(Ljava/lang/String;FFI" + M4 + "ZZ)I", false),
                new MethodInsnNode(INVOKEVIRTUAL, FONT, "drawInternal", "(" + FCS + "FFI" + M4 + "Z)I", false),
                new MethodInsnNode(INVOKESPECIAL, FONT + "$StringRenderOutput", "<init>",
                        "(Lnet/minecraft/client/gui/Font;" + MBS + "FFIZ" + M4 + "ZI)V", false),
                new MethodInsnNode(INVOKEVIRTUAL, "net/minecraft/client/gui/font/glyphs/BakedGlyph", "renderType",
                        "(Z)Lnet/minecraft/client/renderer/RenderType;", false),
                new MethodInsnNode(INVOKEVIRTUAL, "net/minecraft/client/gui/font/FontSet", "getGlyphInfo", "(I)Lcom/mojang/blaze3d/font/GlyphInfo;", false));
        apply(n);

        assertNotNull(find(m, FONT, "renderText", "(Ljava/lang/String;FFIZ" + M4 + MBS + MODE + "II)F"));
        assertNotNull(find(m, FONT, "renderText", "(" + FCS + "FFIZ" + M4 + MBS + MODE + "II)F"));
        assertNull(find(m, FONT, "drawInternal"));
        assertNotNull(find(m, FONTS, "drawInternal", "(Lnet/minecraft/client/gui/Font;Ljava/lang/String;FFI" + M4 + "ZZ)I"));
        assertNotNull(find(m, FONTS, "drawInternal", "(Lnet/minecraft/client/gui/Font;" + FCS + "FFI" + M4 + "Z)I"));
        assertNotNull(find(m, FONT + "$StringRenderOutput", "<init>", "(Lnet/minecraft/client/gui/Font;" + MBS + "FFIZ" + M4 + MODE + "I)V"));
        assertNotNull(find(m, "net/minecraft/client/gui/font/glyphs/BakedGlyph", "renderType", "(" + MODE + ")Lnet/minecraft/client/renderer/RenderType;"));
        assertNotNull(find(m, "net/minecraft/client/gui/font/FontSet", "getGlyphInfo", "(IZ)Lcom/mojang/blaze3d/font/GlyphInfo;"));
        // the see-through flag goes through the display-mode token (three renderText/constructor calls and the glyph's render type)
        long tokens = calls(m).stream().filter(c -> c.owner.equals(FONTS) && c.name.equals("displayMode")).count();
        assertEquals(4, tokens);
    }

    @Test
    void focusCallsGoToTheHelpersAndSuperCallsToTheBaseAnswer() {
        String gel = "net/minecraft/client/gui/components/events/GuiEventListener";
        String widget = "net/minecraft/client/gui/components/AbstractWidget";
        String focus = MIG1192 + "Focus1192";
        ClassNode n = cls("test/MyList", widget);
        MethodNode m = body(n,
                new MethodInsnNode(INVOKEINTERFACE, gel, "changeFocus", "(Z)Z", true),
                // a container's super.changeFocus (1.16 ContainerEventHandler/GuiEventListener default method)
                new MethodInsnNode(INVOKESPECIAL, gel, "changeFocus", "(Z)Z", true),
                new MethodInsnNode(INVOKEVIRTUAL, widget, "getYImage", "(Z)I", false),
                new MethodInsnNode(INVOKEVIRTUAL, "net/minecraft/client/gui/components/EditBox", "onFocusedChanged", "(Z)V", false));
        apply(n);

        String any = "(L" + gel + ";Z)Z";
        assertNotNull(find(m, focus, "changeFocus", any));
        assertNotNull(find(m, focus, "superChangeFocus", any));
        assertNotNull(find(m, focus, "getYImage", "(L" + widget + ";Z)I"));
        assertNotNull(find(m, focus, "onFocusedChanged", "(Lnet/minecraft/client/gui/components/EditBox;Z)V"));
        assertNull(find(m, gel, "changeFocus"));
        assertNull(find(m, widget, "changeFocus"));
    }

    @Test
    void hudChatAndListCallsBecomeHelpers() {
        String gui = "net/minecraft/client/gui/Gui";
        String chat = "net/minecraft/client/gui/components/ChatComponent";
        String list = "net/minecraft/client/gui/components/AbstractSelectionList";
        String dir = "Lnet/minecraft/client/gui/navigation/ScreenDirection;";
        ClassNode n = cls("test/Hud", "java/lang/Object");
        MethodNode m = body(n,
                new MethodInsnNode(INVOKEVIRTUAL, gui, "renderSlot", "(IIFLnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/item/ItemStack;)V", false),
                new MethodInsnNode(INVOKEVIRTUAL, gui, "setTitles", "(Lnet/minecraft/network/chat/Component;Lnet/minecraft/network/chat/Component;III)V", false),
                new MethodInsnNode(INVOKEVIRTUAL, chat, "scrollChat", "(D)V", false),
                new MethodInsnNode(INVOKEVIRTUAL, chat, "render", "(Lcom/mojang/blaze3d/vertex/PoseStack;I)V", false),
                new MethodInsnNode(INVOKEVIRTUAL, "net/minecraft/client/GuiMessage", "getMessage", "()Ljava/lang/Object;", false),
                new MethodInsnNode(INVOKEVIRTUAL, list, "moveSelection", "(" + dir + "Ljava/util/function/Predicate;)V", false),
                new MethodInsnNode(INVOKEVIRTUAL, "net/minecraft/client/gui/components/CommandSuggestions", "getNarrationMessage", "()Ljava/lang/String;", false),
                new MethodInsnNode(INVOKEVIRTUAL, "net/minecraft/client/gui/MapRenderer", "getMapInstanceIfExists",
                        "(Ljava/lang/String;)Lnet/minecraft/client/gui/MapRenderer$MapInstance;", false),
                new MethodInsnNode(INVOKEINTERFACE, "org/kylepitcock/legacyconnector/v1_16_5/client/gui/TooltipAccessor1165", "getTooltip",
                        "()Ljava/util/Optional;", true));
        apply(n);

        String gui1165 = "org/kylepitcock/legacyconnector/v1_16_5/client/gui/GuiCalls1165";
        assertNotNull(find(m, gui1165, "renderSlot"));
        assertNotNull(find(m, gui1165, "setTitles"));
        assertNotNull(find(m, "org/kylepitcock/legacyconnector/v1_18_2/migrate/ChatHud1182", "scrollChat", "(L" + chat + ";D)V"));
        assertNotNull(find(m, "org/kylepitcock/legacyconnector/v1_18_2/migrate/ChatHud1182", "getMessage", "(Ljava/lang/Object;)Ljava/lang/Object;"));
        assertNotNull(find(m, MIG1192 + "GuiCalls1192", "renderChat"));
        assertNotNull(find(m, MIG1192 + "GuiCalls1192", "moveSelection", "(L" + list + ";" + dir + "Ljava/util/function/Predicate;)V"));
        assertNotNull(find(m, MIG1192 + "GuiCalls1192", "getNarrationMessage"));
        assertNotNull(find(m, "org/kylepitcock/legacyconnector/v1_16_5/migrate/ClientWorld1165", "getMapInstanceIfExists"));
        assertNotNull(find(m, "org/kylepitcock/legacyconnector/v1_16_5/client/gui/GuiLists1165", "tooltip"));
    }

    @Test
    void aButtonsTooltipFieldWriteIsKept() {
        String button = "net/minecraft/client/gui/components/Button";
        ClassNode n = cls("test/MyButton", button);
        MethodNode m = new MethodNode(ACC_PUBLIC, "set", "()V", null, null);
        m.maxLocals = 4;
        m.maxStack = 4;
        m.instructions.add(new FieldInsnNode(PUTFIELD, button, "onTooltip", "L" + MIG1192 + "LegacyButtonOnTooltip;"));
        m.instructions.add(new InsnNode(RETURN));
        n.methods.add(m);
        apply(n);

        assertNotNull(find(m, MIG1192 + "Gui1192Widgets", "setOnTooltip"));
    }

    @Test
    void aBossBarSubclassBuildsItsSuperFromThePacketAndTheListBackgroundHookIsEmpty() {
        String boss = "net/minecraft/client/gui/components/LerpingBossEvent";
        ClassNode n = cls("test/MyBossBar", boss);
        MethodNode m = body(n,
                new MethodInsnNode(INVOKESPECIAL, boss, "<init>", "(Lnet/minecraft/network/protocol/game/ClientboundBossEventPacket;)V", false));
        ClassNode list = cls("test/MyList", "net/minecraft/client/gui/components/ObjectSelectionList");
        MethodNode bg = body(list,
                new MethodInsnNode(INVOKESPECIAL, "net/minecraft/client/gui/components/ObjectSelectionList", "renderBackground",
                        "(Lcom/mojang/blaze3d/vertex/PoseStack;)V", false));
        apply(n, list);

        assertNotNull(find(m, boss, "<init>", "(Ljava/util/UUID;Lnet/minecraft/network/chat/Component;FLnet/minecraft/world/BossEvent$BossBarColor;"
                + "Lnet/minecraft/world/BossEvent$BossBarOverlay;ZZZ)V"));
        long reads = calls(m).stream().filter(c -> c.owner.equals("org/kylepitcock/legacyconnector/v1_16_5/client/gui/GuiCalls1165")).count();
        assertEquals(8, reads);
        assertNotNull(find(bg, MIG1192 + "GuiCalls1192", "listBackgroundHook"));
    }

    @Test
    void aReadOfTheChatsTrimmedLinesGetsTheView() {
        String chat = "net/minecraft/client/gui/components/ChatComponent";
        ClassNode n = cls("test/ChatReader", "java/lang/Object");
        MethodNode m = new MethodNode(ACC_PUBLIC, "read", "()V", null, null);
        m.maxLocals = 4;
        m.maxStack = 4;
        m.instructions.add(new FieldInsnNode(GETFIELD, chat, "trimmedMessages", "Ljava/util/List;"));
        m.instructions.add(new InsnNode(RETURN));
        n.methods.add(m);
        apply(n);

        assertNotNull(find(m, "org/kylepitcock/legacyconnector/v1_18_2/migrate/ChatHud1182", "trimmedMessages", "(L" + chat + ";)Ljava/util/List;"));
    }

    /**
     * 1.16.5 Widget.renderBg(MatrixStack, Minecraft, II) is gone in 1.21.1: a super call to it is the empty hook. A jar widget's virtual
     * this.renderBg(...) in a class that does not declare it cannot stay a plain call (the JVM resolves it in that class and its supers before any
     * dispatch): it goes to a helper that calls the receiver's own override, so subclasses' overrides still run (an earlier row sent it to the empty
     * hook and lost JourneyMap's slider knobs). A class that declares renderBg keeps its plain call.
     */
    @Test
    void widgetRenderBgSuperCallIsTheEmptyHookAndVirtualCallsKeepDispatch() {
        String aw = "net/minecraft/client/gui/components/AbstractWidget";
        String desc = "(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/Minecraft;II)V";
        ClassNode button = cls("test/JarButton1165", "net/minecraft/client/gui/components/Button");
        MethodNode draw = body(button, new MethodInsnNode(INVOKEVIRTUAL, "test/JarButton1165", "renderBg", desc, false));
        ClassNode slider = cls("test/JarSlider1165", "test/JarButton1165");
        MethodNode sup = body(slider, new MethodInsnNode(INVOKESPECIAL, aw, "renderBg", desc, false));
        apply(button, slider);
        assertNull(find(draw, "test/JarButton1165", "renderBg"), "no plain call of a method the class does not have");
        MethodInsnNode virtual = find(draw, "org/kylepitcock/legacyconnector/v1_19_2/migrate/ClientGaps1192", "renderBg");
        assertNotNull(virtual, "the virtual renderBg call goes to the dispatching helper");
        assertEquals(INVOKESTATIC, virtual.getOpcode());
        assertNull(find(sup, aw, "renderBg"), "the super call no longer reaches a removed method");
        assertNotNull(find(sup, "org/kylepitcock/legacyconnector/v1_16_5/client/gui/GuiLists1165", "renderBg"), "the super call is the empty hook");
    }
}
