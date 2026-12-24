package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * Loss row 67: a 1.16 mixin of {@code DimensionType.registerBuiltin} and {@code defaultDimensions} (AE2 8.4.7's {@code DimensionTypeMixin}, shaped as the
 * loader sees it after stage A) moves onto the layer's stand-ins of both methods (two C rows of one class), and its constructor invoker of the 1.16
 * dimension type calls the constructor row's factory first, as a private plain method of the mixin.
 */
class DimensionMixins1165Test {
    private static final String DIMENSION_TYPE = "net/minecraft/world/level/dimension/DimensionType";
    private static final String STAND_IN = "org/kylepitcock/legacyconnector/v1_16_5/world/DimensionTypes1165";
    private static final String CIR = "Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfoReturnable;";
    private static final String CTOR = "(Ljava/util/OptionalLong;ZZZZDZZZZILnet/minecraft/resources/ResourceLocation;Lnet/minecraft/resources/ResourceLocation;F)";

    private static MethodNode inject(String name, String desc, String selector) {
        MethodNode m = new MethodNode(Opcodes.ACC_PRIVATE | Opcodes.ACC_STATIC, name, desc, null, null);
        m.instructions.add(new InsnNode(Opcodes.RETURN));
        AnnotationNode at = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/At;");
        at.values = new ArrayList<>(List.of("value", "TAIL"));
        AnnotationNode inject = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/Inject;");
        inject.values = new ArrayList<>(List.of("method", new ArrayList<>(List.of(selector)), "at", new ArrayList<>(List.of(at))));
        m.visibleAnnotations = new ArrayList<>(List.of(inject));
        return m;
    }

    private static ClassNode ae2Shape() {
        ClassNode node = new ClassNode();
        node.name = "test/DimensionTypeMixin";
        node.access = Opcodes.ACC_PUBLIC;
        AnnotationNode mixin = new AnnotationNode("Lorg/spongepowered/asm/mixin/Mixin;");
        mixin.values = new ArrayList<>(List.of("value", new ArrayList<>(List.of(Type.getObjectType(DIMENSION_TYPE)))));
        node.invisibleAnnotations = new ArrayList<>(List.of(mixin));
        MethodNode create = new MethodNode(Opcodes.ACC_STATIC, "create", CTOR + "L" + DIMENSION_TYPE + ";", null, null);
        create.instructions.add(new InsnNode(Opcodes.ACONST_NULL));
        create.instructions.add(new InsnNode(Opcodes.ATHROW));
        AnnotationNode invoker = new AnnotationNode("Lorg/spongepowered/asm/mixin/gen/Invoker;");
        invoker.values = new ArrayList<>(List.of("value", "<init>"));
        create.visibleAnnotations = new ArrayList<>(List.of(invoker));
        node.methods.add(create);
        node.methods.add(inject("addRegistryDefaults", "(Lnet/minecraft/core/RegistryAccess;" + CIR + ")V",
                "registerBuiltin(Lnet/minecraft/core/RegistryAccess;)Lnet/minecraft/core/RegistryAccess;"));
        node.methods.add(inject("buildDimensionRegistry", "(Lnet/minecraft/core/Registry;Lnet/minecraft/core/Registry;Lnet/minecraft/core/Registry;J" + CIR + ")V",
                "defaultDimensions(Lnet/minecraft/core/Registry;Lnet/minecraft/core/Registry;Lnet/minecraft/core/Registry;J)Lnet/minecraft/core/MappedRegistry;"));
        return node;
    }

    @Test
    void bothInjectorsMoveOntoTheLayersStandInsAndTheInvokerBuildsTheType() {
        ClassNode node = ae2Shape();
        // the handler calls the invoker (AE2 builds its type there)
        MethodInsnNode own = new MethodInsnNode(Opcodes.INVOKESTATIC, node.name, "create", node.methods.get(0).desc);
        node.methods.get(1).instructions.insert(own);
        Mixin1201.standInBeforeMove(node, DIMENSION_TYPE, new Mixin1201.Stats(), Mc1201Tables.forSource("1.16.5"));
        MethodNode create = node.methods.get(0);
        assertTrue(create.visibleAnnotations.isEmpty(), "the invoker is plain code");
        assertTrue((create.access & Opcodes.ACC_PRIVATE) != 0, "and private, called only by the handlers");
        // a name of its own: the stand-in has a create of the same descriptor, which Mixin takes for an overwrite (server run: "cannot reduce visibility")
        assertEquals("lc$standIn$create", create.name);
        assertEquals("lc$standIn$create", own.name, "the handler's call of the invoker follows");
        MethodInsnNode call = null;
        for (var in : create.instructions) if (in instanceof MethodInsnNode c) call = c;
        assertEquals(STAND_IN, call.owner);
        assertEquals("create", call.name);

        assertEquals(Mixin1201.RETARGETED, Mixin1201.retargetMovedMethod(node, node.invisibleAnnotations.get(0), DIMENSION_TYPE));
        assertEquals(List.of(STAND_IN), Mixin1201.targetsOf(node));
        assertEquals(List.of("registerBuiltin"), node.methods.get(1).visibleAnnotations.get(0).values.get(1));
        assertEquals(List.of("defaultDimensions"), node.methods.get(2).visibleAnnotations.get(0).values.get(1));
    }

    @Test
    void aMixinOfAnotherDimensionTypeMethodStays() {
        ClassNode node = ae2Shape();
        node.methods.add(inject("other", "(Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfo;)V", "createDragonFight()Z"));
        Mixin1201.standInBeforeMove(node, DIMENSION_TYPE, new Mixin1201.Stats(), Mc1201Tables.forSource("1.16.5"));
        assertNotEquals(Mixin1201.RETARGETED, Mixin1201.retargetMovedMethod(node, node.invisibleAnnotations.get(0), DIMENSION_TYPE));
        assertEquals(List.of(DIMENSION_TYPE), Mixin1201.targetsOf(node));
    }
}
