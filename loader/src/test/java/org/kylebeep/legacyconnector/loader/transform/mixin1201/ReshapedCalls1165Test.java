package org.kylebeep.legacyconnector.loader.transform.mixin1201;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/** Redirects of 1.16 calls that are a part of a 1.21.1 call, one of several, or a field read ({@code W} rows with {@code combine}, {@code ord}, {@code params}). */
class ReshapedCalls1165Test {
    private static final String STACK = "net/minecraft/world/item/ItemStack";
    private static final String STATE = "net/minecraft/world/level/block/state/BlockState";

    private MethodNode handler;
    private AnnotationNode at;

    /** The wrapper of a redirect, or null when the row does not take it. */
    private MethodNode wrap(String kind, String owner, String name, String desc, String handlerDesc, int ordinal) {
        CallShape1201.Row row = TargetRemap.callShape(owner, name, desc);
        assertNotNull(row, owner + "." + name + desc);
        at = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/At;");
        at.values = new ArrayList<>(List.of("value", kind, "target", "L" + owner + ";" + name + desc));
        if (kind.equals("FIELD")) at.values.addAll(List.of("opcode", Opcodes.GETFIELD));
        if (ordinal >= 0) at.values.addAll(List.of("ordinal", ordinal));
        AnnotationNode r = new AnnotationNode(CallShape1201.REDIRECT);
        r.values = new ArrayList<>(List.of("method", List.of(row.scope()), "at", at));
        ClassNode node = new ClassNode();
        node.name = "mod/TheMixin";
        handler = new MethodNode(Opcodes.ACC_PRIVATE, "hook", handlerDesc, null, null);
        handler.visibleAnnotations = new ArrayList<>(List.of(r));
        node.methods.add(handler);
        if (!CallShape1201.wrap(node, handler, r, owner, desc, row)) {
            assertTrue(handler.visibleAnnotations.contains(r), "a hook the row does not take stays as it is");
            return null;
        }
        assertFalse(handler.visibleAnnotations.contains(r));
        return node.methods.get(1);
    }

    private static List<String> calls(MethodNode m) {
        List<String> out = new ArrayList<>();
        for (var in : m.instructions) if (in instanceof MethodInsnNode c) out.add(c.name + c.desc);
        return out;
    }

    @Test
    void theReachOfAHandlerDecidesWhetherTheBlockIsNear() {
        String attribute = "Lnet/minecraft/world/entity/ai/attributes/AttributeInstance;";
        MethodNode w = wrap("INVOKE", "net/minecraft/world/entity/ai/attributes/AttributeInstance", "getValue", "()D", "(" + attribute + ")D", -1);
        String player = "Lnet/minecraft/server/level/ServerPlayer;", args = player + "Lnet/minecraft/core/BlockPos;D";
        assertEquals("(" + args + ")Z", w.desc);
        assertEquals(List.of("blockReach(" + player + ")" + attribute, "hook(" + attribute + ")D", "withinReach(D" + args + ")Z"), calls(w));
        assertEquals(Opcodes.IRETURN, w.instructions.getLast().getOpcode());
    }

    @Test
    void aFieldReadIsRedirectedAsTheCallThatReplacedIt() {
        String options = "Lnet/minecraft/client/Options;";
        MethodNode w = wrap("FIELD", "net/minecraft/client/Options", "renderDistance", ":I", "(" + options + ")I", -1);
        assertEquals("(" + options + ")I", w.desc);
        assertEquals(List.of("hook(" + options + ")I", "effectiveDistance(I" + options + ")I"), calls(w));
        assertEquals(List.of("value", "INVOKE", "target", options + "getEffectiveRenderDistance()I"), at.values);
    }

    @Test
    void anOperandMayBeAParameterOfTheInjectedMethod() {
        String getter = "Lnet/minecraft/world/level/BlockGetter;", pos = "Lnet/minecraft/core/BlockPos;", desc = "(" + getter + pos + ")Z";
        MethodNode w = wrap("INVOKE", STATE, "isAir", desc, "(L" + STATE + ";" + getter + pos + ")Z", -1);
        assertEquals("(L" + STATE + ";I" + pos + ")Z", w.desc);
        List<Integer> loads = new ArrayList<>();
        for (var in : w.instructions) if (in instanceof VarInsnNode v) loads.add(v.var);
        assertEquals(List.of(0, 1, 3), loads, "this, the state, the position after the event's type");
    }

    @Test
    void modifyArgsSeesTheOldArgumentsOfALayerCall() {
        String renderer = "net/minecraft/client/renderer/LevelRenderer", type = "Lnet/minecraft/client/renderer/RenderType;", pose = "Lcom/mojang/blaze3d/vertex/PoseStack;";
        String args = "Lorg/spongepowered/asm/mixin/injection/invoke/arg/Args;", matrix = "Lorg/joml/Matrix4f;";
        for (String[] c : new String[][] {{"(" + type + pose + "DDD)V", "0,-1,1,2,3"}, {"(" + type + pose + "DDD" + matrix + ")V", "0,-1,1,2,3,5"}}) {
            CallShape1201.Row row = TargetRemap.callShape(renderer, "renderChunkLayer", c[0]);
            at = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/At;");
            at.values = new ArrayList<>(List.of("value", "INVOKE", "target", "L" + renderer + ";renderChunkLayer" + c[0]));
            AnnotationNode a = new AnnotationNode(CallShape1201.MODIFY_ARGS);
            a.values = new ArrayList<>(List.of("method", List.of("renderLevel"), "at", at));
            ClassNode node = new ClassNode();
            node.name = "mod/TheMixin";
            handler = new MethodNode(Opcodes.ACC_PRIVATE, "hook", "(" + args + ")V", null, null);
            handler.visibleAnnotations = new ArrayList<>(List.of(a));
            node.methods.add(handler);
            assertTrue(CallShape1201.wrap(node, handler, a, renderer, c[0], row));
            MethodNode w = node.methods.get(1);
            assertEquals(List.of("get(I)Ljava/lang/Object;", "viewPose(" + matrix + ")" + pose,
                    "of(" + args + "Ljava/lang/String;[Ljava/lang/Object;)" + args, "hook(" + args + ")V"), calls(w), "no helper that binds textures");
            for (var in : w.instructions) if (in instanceof org.objectweb.asm.tree.LdcInsnNode l) assertEquals(c[1], l.cst);
            assertEquals("L" + renderer + ";renderSectionLayer(" + type + "DDD" + matrix + matrix + ")V", at.values.get(3));
        }
    }

    @Test
    void onlyTheCopiesThatBecameCopyWithCountFollow() {
        String desc = "()L" + STACK + ";", hook = "(L" + STACK + ";)L" + STACK + ";";
        MethodNode w = wrap("INVOKE", STACK, "copy", desc, hook, 4);
        assertEquals("(L" + STACK + ";I)L" + STACK + ";", w.desc);
        assertEquals(List.of("value", "INVOKE", "target", "L" + STACK + ";copyWithCount(I)L" + STACK + ";", "ordinal", 1), at.values);
        assertEquals(2, calls(w).size());
        assertNotNull(wrap("INVOKE", STACK, "copy", desc, hook, 1));
        assertEquals(0, at.values.get(5));
        assertEquals(null, wrap("INVOKE", STACK, "copy", desc, hook, 0), "the dragged stack is still copied");
        assertEquals(null, wrap("INVOKE", STACK, "copy", desc, hook, -1));
    }
}
