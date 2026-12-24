package org.kylepitcock.legacyconnector.loader.transform.mixin1201;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.MethodNode;

/**
 * A name-only {@code @ModifyConstant} selector without a refmap entry, on a class that declares two overloads (a put-back 1.20.1 method beside 1.21.1's):
 * the overload whose parameters begin with those the handler captures is the one the mod meant.
 */
class ConstantOverload1201Test {
    private static final String P = "Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;";
    private static final String FIVE = "(" + P + "I)Ljava/util/List;";
    private static final String FOUR = "(" + P + ")Ljava/util/List;";

    @Test
    void capturedParametersPickTheOverload() {
        MethodNode h = new MethodNode(Opcodes.ACC_PUBLIC, "onSheared", "(I" + P + "I)I", null, null);
        assertEquals(FIVE, InjectionRepair.overloadOfCaptured(h, List.of(FOUR, FIVE)));
    }

    @Test
    void ambiguousOrNoCaptureStaysUnpinned() {
        // the handler captures a prefix both overloads share: no single one
        MethodNode prefix = new MethodNode(Opcodes.ACC_PUBLIC, "onSheared", "(ILnet/minecraft/world/entity/player/Player;)I", null, null);
        assertNull(InjectionRepair.overloadOfCaptured(prefix, List.of(FOUR, FIVE)));
        // the handler takes only the value
        MethodNode bare = new MethodNode(Opcodes.ACC_PUBLIC, "onSheared", "(I)I", null, null);
        assertNull(InjectionRepair.overloadOfCaptured(bare, List.of(FOUR, FIVE)));
    }
}
