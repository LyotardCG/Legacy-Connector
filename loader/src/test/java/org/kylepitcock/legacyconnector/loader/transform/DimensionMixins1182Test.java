package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * 7A-1: 1.18.2 mixins of {@code DimensionType.registerBuiltin(Writable)} and {@code defaultDimensions(access, seed[, cached])} (AE2 11's spatial storage
 * dimension, structure_gel's dimension events, BYG's nether and end, shaped as the loader sees them after stage B) move onto the 1.18.2 stand-ins,
 * each selector naming its overload; a 1.16 mixin of the same names still moves onto the 1.16 stand-ins.
 */
class DimensionMixins1182Test {
    private static final String DIMENSION_TYPE = "net/minecraft/world/level/dimension/DimensionType";
    private static final String STAND_IN = "org/kylepitcock/legacyconnector/v1_18_2/world/DimensionTypes1182";
    private static final String WRITABLE = "Lorg/kylepitcock/legacyconnector/v1_18_2/world/WritableAccess1182;";
    private static final String CIR = "Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfoReturnable;";
    private static final String DEFAULTS_CACHED = "(Lnet/minecraft/core/RegistryAccess;JZ)Lnet/minecraft/core/Registry;";
    private static final String DEFAULTS = "(Lnet/minecraft/core/RegistryAccess;J)Lnet/minecraft/core/Registry;";

    private static MethodNode inject(String name, String desc, String selector) {
        MethodNode m = new MethodNode(Opcodes.ACC_PRIVATE | Opcodes.ACC_STATIC, name, desc, null, null);
        m.instructions.add(new InsnNode(Opcodes.RETURN));
        AnnotationNode at = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/At;");
        at.values = new ArrayList<>(List.of("value", "RETURN"));
        AnnotationNode inject = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/Inject;");
        inject.values = new ArrayList<>(List.of("method", new ArrayList<>(List.of(selector)), "at", new ArrayList<>(List.of(at))));
        m.visibleAnnotations = new ArrayList<>(List.of(inject));
        return m;
    }

    private static ClassNode mixin(MethodNode... handlers) {
        ClassNode node = new ClassNode();
        node.name = "test/DimensionTypeMixin";
        node.access = Opcodes.ACC_PUBLIC;
        AnnotationNode mixin = new AnnotationNode("Lorg/spongepowered/asm/mixin/Mixin;");
        mixin.values = new ArrayList<>(List.of("value", new ArrayList<>(List.of(Type.getObjectType(DIMENSION_TYPE)))));
        node.invisibleAnnotations = new ArrayList<>(List.of(mixin));
        node.methods.addAll(List.of(handlers));
        return node;
    }

    private static Object selectors(MethodNode m) {
        return m.visibleAnnotations.get(0).values.get(1);
    }

    @Test
    void aSelectorWithoutDescriptorAndOneWithItMoveOntoTheOverloadsTheyName() {
        // structure_gel / AE2: registerBuiltin without a descriptor (the handler's first parameter names the overload), defaultDimensions with one
        MethodNode builtin = inject("hook", "(" + WRITABLE + CIR + ")V", "registerBuiltin");
        MethodNode stems = inject("stems", "(Lnet/minecraft/core/RegistryAccess;JZ" + CIR + ")V", "defaultDimensions" + DEFAULTS_CACHED);
        ClassNode node = mixin(builtin, stems);
        assertEquals(Mixin1201.RETARGETED, Mixin1201.retargetMovedMethod(node, node.invisibleAnnotations.get(0), DIMENSION_TYPE));
        assertEquals(List.of(STAND_IN), Mixin1201.targetsOf(node));
        assertEquals(List.of("registerBuiltin(" + WRITABLE + ")" + WRITABLE), selectors(builtin));
        assertEquals(List.of("defaultDimensions" + DEFAULTS_CACHED), selectors(stems));
    }

    @Test
    void theTwoArgumentDefaultsKeepTheirOwnOverload() {
        // BYG: defaultDimensions(access, seed), which the stand-in has beside the three-argument one
        MethodNode stems = inject("useOwn", "(Lnet/minecraft/core/RegistryAccess;J" + CIR + ")V", "defaultDimensions" + DEFAULTS);
        ClassNode node = mixin(stems);
        assertEquals(Mixin1201.RETARGETED, Mixin1201.retargetMovedMethod(node, node.invisibleAnnotations.get(0), DIMENSION_TYPE));
        assertEquals(List.of(STAND_IN), Mixin1201.targetsOf(node));
        assertEquals(List.of("defaultDimensions" + DEFAULTS), selectors(stems));
    }

    @Test
    void aSixteenSelectorWithoutDescriptorStaysWithTheSixteenStandIn() {
        // a 1.16 handler of registerBuiltin(RegistryAccess) names no 1.18.2 overload: the row of the name alone takes it
        MethodNode builtin = inject("hook", "(Lnet/minecraft/core/RegistryAccess;" + CIR + ")V", "registerBuiltin");
        ClassNode node = mixin(builtin);
        assertEquals(Mixin1201.RETARGETED, Mixin1201.retargetMovedMethod(node, node.invisibleAnnotations.get(0), DIMENSION_TYPE));
        assertEquals(List.of("org/kylepitcock/legacyconnector/v1_16_5/world/DimensionTypes1165"), Mixin1201.targetsOf(node));
        assertEquals(List.of("registerBuiltin"), selectors(builtin));
    }
}
