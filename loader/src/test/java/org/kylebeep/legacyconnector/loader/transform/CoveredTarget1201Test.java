package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.objectweb.asm.Opcodes.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * A covered row: AE2's and BYG's HEAD hook of LevelLightEngine.onBlockEmissionIncrease (cancel for zero emission) has no 1.21.1 target, and 1.21.1's
 * light engine already skips zero emission. The injection is removed but reported as covered by 1.21.1, not counted as dropped.
 */
class CoveredTarget1201Test {
    @Test
    void aCoveredHookIsRemovedButNotCountedAsALoss() {
        ClassNode n = new ClassNode();
        n.version = V17;
        n.access = ACC_PUBLIC | ACC_ABSTRACT;
        n.name = "m/LightMixin";
        n.superName = "java/lang/Object";
        AnnotationNode mx = new AnnotationNode("Lorg/spongepowered/asm/mixin/Mixin;");
        mx.values = new ArrayList<>(List.of("value", new ArrayList<Object>(List.of(Type.getObjectType("net/minecraft/world/level/lighting/LevelLightEngine")))));
        n.invisibleAnnotations = new ArrayList<>(List.of(mx));
        MethodNode m = new MethodNode(ACC_PUBLIC, "onBlockEmissionIncrease",
                "(Lnet/minecraft/core/BlockPos;ILorg/spongepowered/asm/mixin/injection/callback/CallbackInfo;)V", null, null);
        m.instructions.add(new InsnNode(RETURN));
        m.maxLocals = 4;
        m.maxStack = 1;
        AnnotationNode inj = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/Inject;");
        AnnotationNode at = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/At;");
        at.values = new ArrayList<>(List.of("value", "HEAD"));
        inj.values = new ArrayList<>(List.of("method", new ArrayList<Object>(List.of("onBlockEmissionIncrease")), "at", new ArrayList<Object>(List.of(at)),
                "cancellable", true));
        m.invisibleAnnotations = new ArrayList<>(List.of(inj));
        n.methods.add(m);
        Mixin1201.Stats st = new Mixin1201.Stats();
        Mixin1201.apply(n, Map.of(), new Mc1201Hierarchy(), Mc1201Tables.forSource("1.16.5"), st);
        assertEquals(0, st.repair.dropped, st.repair.notes.toString());
        assertEquals(1, st.repair.covered, st.repair.notes.toString());
        assertTrue(st.repair.droppedTargets.isEmpty(), st.repair.droppedTargets.toString());
        String summary = st.droppedSummary();
        assertTrue(summary != null && summary.startsWith("0 mixin injection(s) dropped") && summary.contains("\ncovered ")
                && summary.contains("BlockLightEngine.checkNode"), String.valueOf(summary));
    }

    private static ClassNode mixin(String target) {
        ClassNode n = new ClassNode();
        n.version = V17;
        n.access = ACC_PUBLIC | ACC_ABSTRACT;
        n.name = "m/HookMixin";
        n.superName = "java/lang/Object";
        AnnotationNode mx = new AnnotationNode("Lorg/spongepowered/asm/mixin/Mixin;");
        mx.values = new ArrayList<>(List.of("value", new ArrayList<Object>(List.of(Type.getObjectType(target)))));
        n.invisibleAnnotations = new ArrayList<>(List.of(mx));
        return n;
    }

    private static Mixin1201.Stats translate(ClassNode n) {
        Mixin1201.Stats st = new Mixin1201.Stats();
        Mixin1201.apply(n, Map.of(), new Mc1201Hierarchy(), Mc1201Tables.forSource("1.19.2"), st);
        return st;
    }

    /** A HEAD hook of {@code setRepairCost(int)} whose handler calls {@code called} on the stack. */
    private static Mixin1201.Stats repairCostHook(String called) {
        ClassNode n = mixin("net/minecraft/world/item/ItemStack");
        MethodNode m = new MethodNode(ACC_PUBLIC, "hook", "(ILorg/spongepowered/asm/mixin/injection/callback/CallbackInfo;)V", null, null);
        m.instructions.add(new org.objectweb.asm.tree.InsnNode(org.objectweb.asm.Opcodes.ACONST_NULL));
        m.instructions.add(new org.objectweb.asm.tree.LdcInsnNode("RepairCost"));
        m.instructions.add(new org.objectweb.asm.tree.MethodInsnNode(org.objectweb.asm.Opcodes.INVOKEVIRTUAL, "net/minecraft/world/item/ItemStack", called,
                "(Ljava/lang/String;)V", false));
        m.instructions.add(new InsnNode(RETURN));
        m.maxLocals = 3;
        m.maxStack = 2;
        AnnotationNode at = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/At;");
        at.values = new ArrayList<>(List.of("value", "HEAD"));
        AnnotationNode inj = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/Inject;");
        inj.values = new ArrayList<>(List.of("method", new ArrayList<Object>(List.of("Lnet/minecraft/world/item/ItemStack;setRepairCost(I)V")), "at", new ArrayList<Object>(List.of(at))));
        m.invisibleAnnotations = new ArrayList<>(List.of(inj));
        n.methods.add(m);
        return translate(n);
    }

    @Test
    void aRowWithAConditionSpeaksOnlyForTheHooksItWasReadFor() {
        Mixin1201.Stats same = repairCostHook("removeTagKey");
        assertEquals(1, same.repair.covered, same.repair.notes.toString());
        assertEquals(0, same.repair.dropped, same.repair.notes.toString());
        Mixin1201.Stats other = repairCostHook("somethingElse");
        assertEquals(0, other.repair.covered, other.repair.notes.toString());
        assertEquals(1, other.repair.dropped, other.repair.notes.toString());
    }

    /** A @ModifyExpressionValue at the {@code hasTag} call of an ItemStack method. */
    private static Mixin1201.Stats hasTagPoint(String method) {
        ClassNode n = mixin("net/minecraft/world/item/ItemStack");
        MethodNode m = new MethodNode(ACC_PUBLIC, "hook", "(Z)Z", null, null);
        m.instructions.add(new InsnNode(org.objectweb.asm.Opcodes.ICONST_1));
        m.instructions.add(new InsnNode(org.objectweb.asm.Opcodes.IRETURN));
        m.maxLocals = 2;
        m.maxStack = 1;
        AnnotationNode at = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/At;");
        at.values = new ArrayList<>(List.of("value", "INVOKE", "target", "Lnet/minecraft/world/item/ItemStack;hasTag()Z"));
        AnnotationNode inj = new AnnotationNode("Lcom/llamalad7/mixinextras/injector/ModifyExpressionValue;");
        inj.values = new ArrayList<>(List.of("method", new ArrayList<Object>(List.of(method)), "at", new ArrayList<Object>(List.of(at))));
        m.invisibleAnnotations = new ArrayList<>(List.of(inj));
        n.methods.add(m);
        return translate(n);
    }

    @Test
    void anInjectionPointIsCoveredOnlyInTheMethodTheRowNames() {
        Mixin1201.Stats tooltip = hasTagPoint("getTooltipLines");
        assertEquals(1, tooltip.repair.covered, tooltip.repair.notes.toString());
        assertEquals(0, tooltip.repair.atDropped, tooltip.repair.notes.toString());
        Mixin1201.Stats elsewhere = hasTagPoint("getHoverName");
        assertEquals(0, elsewhere.repair.covered, elsewhere.repair.notes.toString());
        assertEquals(1, elsewhere.repair.atDropped, elsewhere.repair.notes.toString());
    }

    @Test
    void aMixinOfAGoneClassWithARowIsNoDroppedClass() {
        ClassNode n = mixin("net/minecraft/client/resources/PackResourcesAdapterV4");
        Mixin1201.Stats st = translate(n);
        assertEquals(1, st.repair.covered, st.repair.notes.toString());
        assertTrue(st.dropped.isEmpty(), st.dropped.toString());
        assertTrue(st.droppedClasses.contains(n.name), "the class is still no mixin");
    }

    /** An {@code @Inject} (or {@code injector}) of {@code selectors} whose body makes these calls: owner, name, or a field read as owner, name, descriptor. */
    private static Mixin1201.Stats hook(String target, String injector, List<String> selectors, String desc, String[]... body) {
        ClassNode n = mixin(target);
        MethodNode m = new MethodNode(ACC_PUBLIC | org.objectweb.asm.Opcodes.ACC_STATIC, "hook", desc, null, null);
        for (String[] b : body) {
            m.instructions.add(b.length == 3 ? new org.objectweb.asm.tree.FieldInsnNode(org.objectweb.asm.Opcodes.GETSTATIC, b[0], b[1], b[2])
                    : new org.objectweb.asm.tree.MethodInsnNode(org.objectweb.asm.Opcodes.INVOKESTATIC, b[0], b[1], "()V", false));
            if (b.length == 3) m.instructions.add(new InsnNode(org.objectweb.asm.Opcodes.POP));
        }
        if (desc.endsWith("Z")) m.instructions.add(new InsnNode(org.objectweb.asm.Opcodes.ICONST_1));
        m.instructions.add(new InsnNode(desc.endsWith("Z") ? org.objectweb.asm.Opcodes.IRETURN : org.objectweb.asm.Opcodes.RETURN));
        m.maxLocals = 8;
        m.maxStack = 1;
        AnnotationNode at = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/At;");
        at.values = new ArrayList<>(desc.endsWith("Z") ? List.of("value", "INVOKE", "target", "Lnet/minecraft/nbt/CompoundTag;remove(Ljava/lang/String;)V") : List.of("value", "HEAD"));
        AnnotationNode inj = new AnnotationNode(injector);
        inj.values = new ArrayList<>(List.of("method", new ArrayList<Object>(selectors), "at", new ArrayList<Object>(List.of(at))));
        m.invisibleAnnotations = new ArrayList<>(List.of(inj));
        n.methods.add(m);
        return translate(n);
    }

    private static void counts(int covered, int dropped, Mixin1201.Stats st) {
        assertEquals(covered, st.repair.covered, st.repair.notes.toString());
        assertEquals(dropped, st.repair.dropped, st.repair.notes.toString());
    }

    private static final String INJECT = "Lorg/spongepowered/asm/mixin/injection/Inject;";
    private static final String CIR = "Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfoReturnable;";

    /** The bodies are read after migration: the step attribute is the layer's helper by then. Every row missed its real hook for a detail like that. */
    @Test
    void theRowsKnowTheirHooksAsTheTranslationSeesThem() {
        String hooks = "net/neoforged/neoforge/common/CommonHooks";
        String cb = "org/spongepowered/asm/mixin/injection/callback/CallbackInfoReturnable";
        counts(1, 0, hook(hooks, INJECT, List.of("readPoolName"), "(Lcom/google/gson/JsonObject;" + CIR + ")V",
                new String[] {"com/google/gson/JsonObject", "has"}, new String[] {cb, "setReturnValue"}));
        // a line logged with the mod's own logger is no effect; a call of the mod is
        String[] materials = {"net/minecraft/client/renderer/Sheets", "BANNER_MATERIALS", "Ljava/util/Map;"};
        String sheet = "(Ljava/util/function/Consumer;Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfo;)V";
        counts(1, 0, hook("net/minecraft/client/renderer/Sheets", INJECT, List.of("getAllMaterials"), sheet, materials,
                new String[] {"m/Mod", "LOGGER", "Lorg/apache/logging/log4j/Logger;"}, new String[] {"org/apache/logging/log4j/Logger", "error"}));
        counts(0, 1, hook("net/minecraft/client/renderer/Sheets", INJECT, List.of("getAllMaterials"), sheet, materials, new String[] {"m/Mod", "addSigns"}));
    }

    @Test
    void aHiveHookIsCoveredOnlyWhenItAlsoHooksTheMethodThatLivesOn() {
        String hive = "net/minecraft/world/level/block/entity/BeehiveBlockEntity", when = "Lcom/llamalad7/mixinextras/injector/WrapWithCondition;";
        String desc = "(Lnet/minecraft/nbt/CompoundTag;Ljava/lang/String;)Z";
        counts(1, 0, hook(hive, when, List.of("writeBees", "removeIgnoredBeeTags"), desc));
        counts(0, 1, hook(hive, when, List.of("writeBees"), desc));
    }

    @Test
    void aLootTableHookIsCoveredOnlyForItsConditions() {
        String hooks = "net/neoforged/neoforge/common/CommonHooks", cb = "org/spongepowered/asm/mixin/injection/callback/CallbackInfoReturnable";
        counts(1, 0, hook(hooks, INJECT, List.of("loadLootTable"), "(" + CIR + ")V", new String[] {"lib/Conditions", "checkConditions"}, new String[] {cb, "setReturnValue"}));
        counts(0, 1, hook(hooks, INJECT, List.of("loadLootTable"), "(" + CIR + ")V", new String[] {"lib/Tables", "replaceTable"}, new String[] {cb, "setReturnValue"}));
    }
}
