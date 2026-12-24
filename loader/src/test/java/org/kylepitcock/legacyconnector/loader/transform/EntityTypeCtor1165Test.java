package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * Forge 36's public {@code EntityType} constructors (also 1.17-1.19.2's) gained a {@code FeatureFlagSet} in 1.19.3: a mod's subclass calling
 * {@code super(...)} (Ripples of the Past's stand entity type) and a plain {@code new EntityType(...)} reach the 1.21.1 constructor through the real
 * 1.16.5 chain (stage C adds the flags, stage D the spawn dimension scale).
 */
class EntityTypeCtor1165Test implements Opcodes {
    private static final String ET = "net/minecraft/world/entity/EntityType";
    private static final String HEAD = "(Lnet/minecraft/world/entity/EntityType$EntityFactory;Lnet/minecraft/world/entity/MobCategory;ZZZZLcom/google/common/collect/ImmutableSet;"
            + "Lnet/minecraft/world/entity/EntityDimensions;";
    private static final String FORGE = "Ljava/util/function/Predicate;Ljava/util/function/ToIntFunction;Ljava/util/function/ToIntFunction;";
    private static final String FLAGS = "Lnet/minecraft/world/flag/FeatureFlagSet;";

    @Test
    void aSubclassSuperCallReachesThe1211Constructor() {
        ClassNode n = GuiGaps1165Test.cls("test/StandEntityType", ET);
        MethodNode m = GuiGaps1165Test.body(n,
                new MethodInsnNode(INVOKESPECIAL, ET, "<init>", HEAD + "II" + FORGE + "Ljava/util/function/BiFunction;)V", false),
                new MethodInsnNode(INVOKESPECIAL, ET, "<init>", HEAD + "II)V", false));
        GuiGaps1165Test.apply(n);

        assertNotNull(GuiGaps1165Test.find(m, ET, "<init>", HEAD + "FII" + FLAGS + FORGE + ")V"), "Forge form: flags added, client factory dropped");
        long flags = GuiGaps1165Test.calls(m).stream().filter(c -> c.name.equals("entityFlags")).count();
        assertEquals(2, flags);
        long ctors = GuiGaps1165Test.calls(m).stream().filter(c -> c.owner.equals(ET) && c.name.equals("<init>")).count();
        assertEquals(2, ctors, "both stay super calls (in place)");
    }
}
