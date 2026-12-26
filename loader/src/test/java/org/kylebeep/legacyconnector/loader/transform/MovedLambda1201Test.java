package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.loader.transform.mixin1201.InjectionRepair;
import org.kylebeep.legacyconnector.loader.transform.mixin1201.TargetRemap;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * Hooks into lambdas of 1.20.1 whose work 1.21.1 does in another method: the F3 screen's text (a font scale around both columns) and the random offset of
 * plants (a planter that keeps its plant in the middle). And lambdas 1.21.1 has under another number, or with two parameters the other way round. The real
 * index of 1.21.1's members is asked.
 */
class MovedLambda1201Test {
    private static final String SCREEN = "net/minecraft/client/gui/components/DebugScreenOverlay", GG = "Lnet/minecraft/client/gui/GuiGraphics;";
    private static final String STATE = "net/minecraft/world/level/block/state/BlockBehaviour$BlockStateBase", VEC = "Lnet/minecraft/world/phys/Vec3;";
    private static final String GETTER = "Lnet/minecraft/world/level/BlockGetter;", POS = "Lnet/minecraft/core/BlockPos;";
    private static final String OLD_OFFSET = "(" + GETTER + POS + "Lnet/minecraft/world/level/block/state/BlockBehaviour$OffsetFunction;)" + VEC;
    private static final String CI = "Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfo;";
    private static final String INJECT = "Lorg/spongepowered/asm/mixin/injection/Inject;", MODIFY_RETURN = "Lcom/llamalad7/mixinextras/injector/ModifyReturnValue;";
    private static final String LOCAL = "Lcom/llamalad7/mixinextras/sugar/Local;";

    private static AnnotationNode injector(String kind, String selector, Object... at) {
        AnnotationNode point = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/At;");
        point.values = new ArrayList<>(List.of(at));
        AnnotationNode a = new AnnotationNode(kind);
        a.values = new ArrayList<>(List.of("method", new ArrayList<>(List.of(selector)), "at", new ArrayList<>(List.of(point))));
        return a;
    }

    private static MethodNode hook(String desc, AnnotationNode a, int answer) {
        MethodNode h = new MethodNode(Opcodes.ACC_PUBLIC, "hook", desc, null, null);
        if (answer > 0) h.instructions.add(new VarInsnNode(Opcodes.ALOAD, answer));
        h.instructions.add(new InsnNode(answer > 0 ? Opcodes.ARETURN : Opcodes.RETURN));
        h.maxLocals = 4;
        h.maxStack = 1;
        h.visibleAnnotations = new ArrayList<>(List.of(a));
        return h;
    }

    private static InjectionRepair.Counts run(String host, MethodNode h) {
        return run(host, h, "1.20.1");
    }

    private static InjectionRepair.Counts run(String host, MethodNode h, String source) {
        ClassNode node = new ClassNode();
        node.name = "mod/mixin/LambdaMixin";
        node.methods.add(h);
        InjectionRepair.Counts counts = new InjectionRepair.Counts();
        counts.source = source;
        InjectionRepair.run(node, List.of(host), new McHostIndex1201(new Mc1201Hierarchy()), Map.of(), counts);
        assertEquals(0, counts.dropped, counts.notes.toString());
        assertEquals(0, counts.atDropped, counts.notes.toString());
        assertFalse(counts.notes.stream().anyMatch(n -> n.contains("applies nowhere")), counts.notes.toString());
        return counts;
    }

    private static Object value(AnnotationNode a, String key) {
        int i = a.values.indexOf(key);
        return i < 0 ? null : a.values.get(i + 1);
    }

    private static AnnotationNode point(AnnotationNode a) {
        return (AnnotationNode) ((List<?>) value(a, "at")).get(0);
    }

    @Test
    void theStartOfTheTextIsTheStartOfTheLambda() {
        AnnotationNode a = injector(INJECT, "L" + SCREEN + ";lambda$render$1(" + GG + ")V", "value", "HEAD");
        run(SCREEN, hook("(" + GG + CI + ")V", a, 0));
        assertTrue(String.valueOf(value(a, "method")).contains("lambda$render$2(" + GG + ")V"), String.valueOf(a.values));
        assertEquals("HEAD", value(point(a), "value"));
    }

    @Test
    void theRightColumnIsTheSecondDrawing() {
        AnnotationNode a = injector(INJECT, "L" + SCREEN + ";lambda$render$1(" + GG + ")V", "value", "INVOKE", "target",
                "L" + SCREEN + ";drawSystemInformation(" + GG + ")V", "shift", new String[] {"Lorg/spongepowered/asm/mixin/injection/At$Shift;", "AFTER"});
        run(SCREEN, hook("(" + GG + CI + ")V", a, 0));
        assertTrue(String.valueOf(value(a, "method")).contains("lambda$render$2(" + GG + ")V"), String.valueOf(a.values));
        AnnotationNode at = point(a);
        assertEquals("L" + SCREEN + ";renderLines(" + GG + "Ljava/util/List;Z)V", value(at, "target"));
        assertEquals(1, value(at, "ordinal"));
        assertEquals("AFTER", ((String[]) value(at, "shift"))[1], "the pose is popped after the column, as before");
    }

    @SuppressWarnings("unchecked")
    private static MethodNode offsetHook(AnnotationNode a, boolean byIndex) {
        MethodNode h = hook("(" + VEC + GETTER + POS + ")" + VEC, a, 1);
        h.invisibleParameterAnnotations = (List<AnnotationNode>[]) new List<?>[3];
        for (int p = 1; p < 3; p++) {
            AnnotationNode local = new AnnotationNode(LOCAL);
            local.values = new ArrayList<>(byIndex ? List.of("argsOnly", true, "index", p) : List.of("argsOnly", true));
            h.invisibleParameterAnnotations[p] = new ArrayList<>(List.of(local));
        }
        return h;
    }

    @Test
    void theOffsetOfAPlantIsTheMethodsOwnResult() {
        AnnotationNode a = injector(MODIFY_RETURN, "L" + STATE + ";lambda$getOffset$0" + OLD_OFFSET, "value", "RETURN");
        MethodNode h = offsetHook(a, false);
        run(STATE, h);
        assertTrue(String.valueOf(value(a, "method")).contains(";getOffset(" + GETTER + POS + ")" + VEC), String.valueOf(a.values));
        assertEquals("(" + VEC + GETTER + POS + ")" + VEC, h.desc, "the level and the position are found by their types");
    }

    /** A parameter named by its slot is not followed: the slot may hold something else in the new method. */
    @Test
    void aParameterNamedByItsSlotIsNotFollowed() {
        AnnotationNode a = injector(MODIFY_RETURN, "L" + STATE + ";lambda$getOffset$0" + OLD_OFFSET, "value", "RETURN");
        ClassNode node = new ClassNode();
        node.name = "mod/mixin/LambdaMixin";
        node.methods.add(offsetHook(a, true));
        InjectionRepair.Counts counts = new InjectionRepair.Counts();
        InjectionRepair.run(node, List.of(STATE), new McHostIndex1201(new Mc1201Hierarchy()), Map.of(), counts);
        assertEquals(1, counts.dropped, counts.notes.toString());
    }

    /** A row that holds under a condition only (1.21.1 calls the method for the victim and for the attacker) does not move a value hook that names a parameter by its type. */
    @Test
    @SuppressWarnings("unchecked")
    void aRowWithAConditionDoesNotMoveAValueHook() {
        String helper = "net/minecraft/world/item/enchantment/EnchantmentHelper", living = "Lnet/minecraft/world/entity/LivingEntity;", entity = "Lnet/minecraft/world/entity/Entity;";
        String old = "(" + living + entity + ")V";
        TargetRemap.Entry row = TargetRemap.method(helper, "doPostDamageEffects", old);
        assertTrue(row != null && row.onlyIf() != null, "the row has its condition: " + row);
        AnnotationNode a = injector("Lcom/llamalad7/mixinextras/injector/ModifyExpressionValue;", "L" + helper + ";doPostDamageEffects" + old, "value", "CONSTANT");
        MethodNode h = hook("(I" + entity + ")I", a, 0);
        h.access = Opcodes.ACC_PRIVATE | Opcodes.ACC_STATIC;
        h.instructions.clear();
        h.instructions.add(new VarInsnNode(Opcodes.ILOAD, 0));
        h.instructions.add(new InsnNode(Opcodes.IRETURN));
        h.invisibleParameterAnnotations = (List<AnnotationNode>[]) new List<?>[2];
        AnnotationNode local = new AnnotationNode(LOCAL);
        local.values = new ArrayList<>(List.of("argsOnly", true));
        h.invisibleParameterAnnotations[1] = new ArrayList<>(List.of(local));
        ClassNode node = new ClassNode();
        node.name = "mod/mixin/LambdaMixin";
        node.methods.add(h);
        InjectionRepair.Counts counts = new InjectionRepair.Counts();
        InjectionRepair.run(node, List.of(helper), new McHostIndex1201(new Mc1201Hierarchy()), Map.of(), counts);
        assertEquals(1, counts.dropped, counts.notes.toString());
    }

    private static final String RENDERER = "net/minecraft/client/renderer/GameRenderer", PICKED = "(Lnet/minecraft/world/entity/Entity;)Z";
    private static final String PROPERTIES = "net/minecraft/client/renderer/item/ItemProperties", PROPERTY = "(Lnet/minecraft/world/item/ItemStack;"
            + "Lnet/minecraft/client/multiplayer/ClientLevel;Lnet/minecraft/world/entity/LivingEntity;I)F";
    private static final String CIR = "Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfoReturnable;";

    /** The selector an injector at the head of a static lambda ends with, for a jar of {@code source}. */
    private static String followed(String owner, String lambda, String desc, String source) {
        AnnotationNode a = injector(INJECT, "L" + owner + ";" + lambda + desc, "value", "HEAD");
        MethodNode h = hook(desc.substring(0, desc.indexOf(')')) + CIR + ")V", a, 0);
        h.access = Opcodes.ACC_PRIVATE | Opcodes.ACC_STATIC;
        h.maxLocals = 6;
        run(owner, h, source);
        return String.valueOf(value(a, "method"));
    }

    @Test
    void theTestOfWhatTheCrosshairHitsHasAnotherNumber() {
        for (String[] v : new String[][] {{"1.14.4", "0"}, {"1.15.2", "0"}, {"1.16.5", "0"}, {"1.17.1", "56"}, {"1.18.2", "56"}, {"1.19.2", "57"}, {"1.20.1", "61"}, {"fabric-1.20.1", "61"}}) {
            String now = followed(RENDERER, "lambda$pick$" + v[1], PICKED, v[0]);
            assertTrue(now.contains("lambda$pick$57" + PICKED), v[0] + ": " + now);
        }
    }

    /** 1.18.2's fishing rod is number 14, which is the crossbow in 1.21.1; 1.20.1's has 1.21.1's number, and its 14 is the crossbow too. */
    @Test
    void theFishingRodIsNotTheCrossbow() {
        assertTrue(followed(PROPERTIES, "lambda$static$14", PROPERTY, "1.18.2").contains("lambda$static$18" + PROPERTY));
        assertTrue(followed(PROPERTIES, "lambda$static$16", PROPERTY, "1.19.2").contains("lambda$static$18" + PROPERTY));
        assertTrue(followed(PROPERTIES, "lambda$static$14", PROPERTY, "1.20.1").contains("lambda$static$14" + PROPERTY));
        assertTrue(followed(PROPERTIES, "lambda$static$18", PROPERTY, "1.20.1").contains("lambda$static$18" + PROPERTY));
    }

    /** 1.19.2 handed the shoulder parrot's lambda the buffers before the parrot's data, 1.21.1 after it: a wrapper hands them over in the old order. */
    @Test
    void theParrotsDataAndTheBuffersChangedPlaces() {
        String start = "(Lcom/mojang/blaze3d/vertex/PoseStack;ZLnet/minecraft/world/entity/player/Player;", buffers = "Lnet/minecraft/client/renderer/MultiBufferSource;";
        String data = "Lnet/minecraft/nbt/CompoundTag;", end = "IFFFFLnet/minecraft/world/entity/EntityType;";
        String layer = "net/minecraft/client/renderer/entity/layers/ParrotOnShoulderLayer";
        AnnotationNode a = injector(INJECT, "L" + layer + ";lambda$render$1" + start + buffers + data + end + ")V", "value", "HEAD");
        MethodNode h = hook(start + buffers + data + end + CI + ")V", a, 0);
        h.maxLocals = 13;
        ClassNode node = new ClassNode();
        node.name = "mod/mixin/LambdaMixin";
        node.methods.add(h);
        InjectionRepair.Counts counts = new InjectionRepair.Counts();
        counts.source = "1.19.2";
        InjectionRepair.run(node, List.of(layer), new McHostIndex1201(new Mc1201Hierarchy()), Map.of(), counts);
        assertEquals(0, counts.dropped, counts.notes.toString());
        MethodNode wrapper = node.methods.stream().filter(m -> m.desc.equals(start + data + buffers + end + CI + ")V")).findFirst().orElse(null);
        assertTrue(wrapper != null, node.methods.stream().map(m -> m.name + m.desc).toList().toString());
        AnnotationNode moved = wrapper.visibleAnnotations.get(0);
        assertTrue(String.valueOf(value(moved, "method")).contains("lambda$render$1" + start + data + buffers + end + ")V"), String.valueOf(moved.values));
        List<Integer> loads = new ArrayList<>();
        for (var i : wrapper.instructions) if (i instanceof VarInsnNode v) loads.add(v.var);
        assertEquals(List.of(0, 1, 2, 3, 5, 4), loads.subList(0, 6), "the buffers (5) before the data (4)");
    }
}
