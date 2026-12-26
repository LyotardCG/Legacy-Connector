package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/** Super calls of methods the layer asks a mod's class for end in the old body, never in the asking helper (that would run the mod's method forever). */
class OwnScreenRows1192Test implements Opcodes {
    private static final String M = "org/kylebeep/legacyconnector/", SCREEN = "net/minecraft/client/gui/screens/Screen", POSE = "Lcom/mojang/blaze3d/vertex/PoseStack;",
            STATE = "(Lnet/minecraft/world/level/block/state/BlockState;)Z";

    /** A class with one method that only calls its super method, translated. */
    private static ClassNode overriding(String version, String sup, String method, String desc) {
        ClassNode c = new ClassNode();
        c.version = V17;
        c.access = ACC_PUBLIC;
        c.name = "test/Own";
        c.superName = sup;
        MethodNode m = new MethodNode(ACC_PROTECTED, method, desc, null, null);
        m.visitVarInsn(ALOAD, 0);
        int slot = 1;
        for (Type t : Type.getArgumentTypes(desc)) {
            m.visitVarInsn(t.getOpcode(ILOAD), slot);
            slot += t.getSize();
        }
        m.visitMethodInsn(INVOKESPECIAL, sup, method, desc, false);
        m.visitInsn(Type.getReturnType(desc).getOpcode(IRETURN));
        m.maxLocals = m.maxStack = slot;
        c.methods.add(m);
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(c);
        Mc1201Migration.apply(c, h, Mc1201Tables.forSource(version));
        return c;
    }

    /** The mark the loader puts around every redirected super call (SuperCalls), with the boxing of its arguments: it is there beside the call looked for. */
    private static boolean guard(MethodInsnNode call) {
        return call.owner.equals(M + "v1_20_1/migrate/SuperCalls") || call.owner.startsWith("java/lang/") && (call.name.equals("valueOf") || call.name.endsWith("Value"));
    }

    private static List<String> calls(ClassNode c, String name, String desc) {
        List<String> out = new ArrayList<>();
        for (MethodNode m : c.methods) {
            if (!m.name.equals(name) || !m.desc.equals(desc)) continue;
            for (AbstractInsnNode i : m.instructions) if (i instanceof MethodInsnNode call && !guard(call)) out.add(call.getOpcode() + " " + call.owner + "." + call.name);
        }
        return out;
    }

    private static void endsIn(String body, String version, String sup, String method, String desc) {
        assertEquals(List.of("184 " + M + body), calls(overriding(version, sup, method, desc), method, desc), version + " " + method + desc);
    }

    @Test
    void aScreensSuperCallsEndInTheOldBodies() {
        String own = "v1_19_2/migrate/OwnTooltips1192.", list = "Ljava/util/List;", image = list + "Ljava/util/Optional;", font = "Lnet/minecraft/client/gui/Font;",
                stack = "Lnet/minecraft/world/item/ItemStack;";
        for (String version : List.of("1.18.2", "1.19.2")) {
            endsIn(own + "textBody", version, SCREEN, "renderTooltip", "(" + POSE + "Lnet/minecraft/network/chat/Component;II)V");
            endsIn(own + "laidOutBody", version, SCREEN, "renderTooltip", "(" + POSE + list + "II)V");
            for (String more : List.of("", font, stack, font + stack)) {
                endsIn(own + "imageBody", version, SCREEN, "renderTooltip", "(" + POSE + image + "II" + more + ")V");
                endsIn(own + "linesBody", version, SCREEN, "renderComponentTooltip", "(" + POSE + list + "II" + more + ")V");
            }
            endsIn("v1_19_2/migrate/GuiGaps1192.tooltipInternalBody", version, SCREEN, "renderTooltipInternal", "(" + POSE + list + "II)V");
            endsIn("v1_19_2/migrate/Gui1192.backgroundBody", version, SCREEN, "renderBackground", "(" + POSE + ")V");
            endsIn("v1_19_2/migrate/Gui1192.backgroundBody", version, SCREEN, "renderBackground", "(" + POSE + "I)V");
            endsIn("v1_19_2/migrate/Focus1192.yImageBody", version, "net/minecraft/client/gui/components/AbstractWidget", "getYImage", "(Z)I");
        }
        endsIn("v1_20_1/migrate/ClientCompat.background", "1.20.1", SCREEN, "renderBackground", "(Lnet/minecraft/client/gui/GuiGraphics;)V");
    }

    @Test
    void aMapsOwnUpdatePacketAnswersTheGame() {
        String map = "net/minecraft/world/level/saveddata/maps/MapItemSavedData", rest = "Lnet/minecraft/world/entity/player/Player;)Lnet/minecraft/network/protocol/Packet;",
                old = "(I" + rest, now = "(Lnet/minecraft/world/level/saveddata/maps/MapId;" + rest;
        ClassNode c = overriding("1.19.2", map, "getUpdatePacket", old);
        assertTrue(calls(c, "getUpdatePacket", now).contains("182 test/Own.getUpdatePacket"), calls(c, "getUpdatePacket", now).toString());
        assertTrue(calls(c, "getUpdatePacket", old).contains("183 " + map + ".getUpdatePacket"), calls(c, "getUpdatePacket", old).toString());
    }

    @Test
    void aCarversOwnRuleIsMarked() {
        ClassNode c = overriding("1.18.2", "net/minecraft/world/level/levelgen/carver/CaveWorldCarver", "canReplaceBlock", STATE);
        assertTrue(c.interfaces.contains(M + "v1_18_2/world/carver/LegacyCarverReplaces1182"), c.interfaces.toString());
        assertTrue(c.methods.stream().anyMatch(m -> m.name.equals("canReplaceBlock") && m.desc.equals(STATE) && (m.access & ACC_PUBLIC) != 0), "public, for the interface");
    }

    @Test
    void aPlacersOwnReturnOfItemsIsMarked() {
        ClassNode c = overriding("1.16.5", "net/minecraft/recipebook/ServerPlaceRecipe", "moveItemToInventory", "(I)V");
        assertTrue(c.interfaces.contains(M + "v1_16_5/migrate/LegacyGridReturn1165"), c.interfaces.toString());
        assertTrue(calls(c, "moveItemToInventory", "(I)V").contains("184 " + M + "v1_16_5/migrate/RecipePlacement1165.moveItemToInventory"), "the super call");
    }

    @Test
    void aStatesOwnPathRuleAndAFakePlayersDisconnectAreAsked() {
        String type = "Lnet/minecraft/world/level/pathfinder/PathComputationType;", state = "net/minecraft/world/level/block/state/BlockState",
                listener = "net/minecraft/server/network/ServerGamePacketListenerImpl", component = "(Lnet/minecraft/network/chat/Component;)V";
        for (String version : List.of("1.18.2", "1.19.2", "1.20.1")) {
            String old = "(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;" + type + ")Z";
            ClassNode c = overriding(version, state, "isPathfindable", old);
            assertTrue(calls(c, "isPathfindable", "(" + type + ")Z").contains("182 test/Own.isPathfindable"), version);
            assertEquals(List.of("183 " + state + ".isPathfindable"), calls(c, "isPathfindable", old), version + " the super call");
            c = overriding(version, listener, "onDisconnect", component);
            assertTrue(calls(c, "onDisconnect", "(Lnet/minecraft/network/DisconnectionDetails;)V").contains("182 test/Own.onDisconnect"), version);
            assertTrue(calls(c, "onDisconnect", component).contains("184 " + M + "v1_16_5/migrate/Misc1165.onDisconnect"), version + " the super call");
        }
    }

    @Test
    void anEvaluatorsOwnBlockTypesAreMarked() {
        String type = "Lnet/minecraft/world/level/pathfinder/PathType;", desc = "(Lnet/minecraft/world/level/BlockGetter;ZZLnet/minecraft/core/BlockPos;" + type + ")" + type;
        for (String version : List.of("1.16.5", "1.18.2", "1.19.2")) {
            ClassNode c = overriding(version, "net/minecraft/world/level/pathfinder/WalkNodeEvaluator", "evaluateBlockPathType", desc);
            assertTrue(c.interfaces.contains(M + "v1_19_2/migrate/LegacyBlockPathEvaluator1192"), version + c.interfaces);
            assertTrue(calls(c, "evaluateBlockPathType", desc).contains("184 " + M + "v1_16_5/migrate/Pathing1165.evaluateBlockPathType"), version + " the super call");
        }
    }

    @Test
    void aFontsSuperCallsEndInTheOldBodies() {
        String font = "net/minecraft/client/gui/Font", string = "Ljava/lang/String;", laidOut = "Lnet/minecraft/util/FormattedCharSequence;",
                component = "Lnet/minecraft/network/chat/Component;", middle = "FFIZLorg/joml/Matrix4f;Lnet/minecraft/client/renderer/MultiBufferSource;";
        for (String version : List.of("1.18.2", "1.19.2")) {
            for (String text : List.of(string, laidOut, component)) {
                endsIn("v1_19_2/migrate/Gui1192.drawBody", version, font, "draw", "(" + POSE + text + "FFI)I");
                endsIn("v1_19_2/migrate/Gui1192.drawShadowBody", version, font, "drawShadow", "(" + POSE + text + "FFI)I");
            }
            endsIn("v1_19_2/migrate/Gui1192.drawShadowBody", version, font, "drawShadow", "(" + POSE + string + "FFIZ)I");
            endsIn("v1_19_2/migrate/Gui1192.drawWordWrapBody", version, font, "drawWordWrap", "(Lnet/minecraft/network/chat/FormattedText;IIII)V");
            for (String[] shape : new String[][] {{string, ""}, {string, "Z"}, {component, ""}, {laidOut, ""}}) {
                String old = "(" + shape[0] + middle + "ZII" + shape[1] + ")I", now = "(" + shape[0] + middle + "Lnet/minecraft/client/gui/Font$DisplayMode;II" + shape[1] + ")I";
                ClassNode c = overriding(version, font, "drawInBatch", old);
                assertEquals(List.of("184 " + M + "v1_19_2/migrate/OwnFonts1192.seeThrough", "182 test/Own.drawInBatch"), calls(c, "drawInBatch", now), version + now);
                assertEquals(List.of("184 " + M + "v1_19_2/migrate/Fonts1192.displayMode", "183 " + font + ".drawInBatch"), calls(c, "drawInBatch", old), version + old);
            }
        }
    }

    @Test
    void anEffectsOwnModifiersAreMarked() {
        for (String version : List.of("1.18.2", "1.19.2", "1.20.1")) {
            ClassNode c = overriding(version, "net/minecraft/world/effect/MobEffect", "getAttributeModifiers", "()Ljava/util/Map;");
            assertTrue(c.interfaces.contains(M + "v1_20_1/migrate/LegacyEffectModifierMap"), version + c.interfaces);
            assertEquals(List.of("184 " + M + "v1_20_1/migrate/RoundCompat.attributeModifiersBody"), calls(c, "getAttributeModifiers", "()Ljava/util/Map;"), version);
        }
    }
}
