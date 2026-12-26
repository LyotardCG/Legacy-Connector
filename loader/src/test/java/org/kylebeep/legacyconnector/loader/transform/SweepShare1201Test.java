package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.loader.transform.mixin1201.InjectionRepair;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * A weapon mod's hook on the sweep's share of a hit in {@code Player.attack} (1.16 to 1.20.1 {@code EnchantmentHelper.getSweepingDamageRatio}, a static
 * call answering a float) follows 1.21.1's attribute read, the second {@code getAttributeValue} there: the first one is the attack damage.
 */
class SweepShare1201Test {
    private static final String LIVING = "Lnet/minecraft/world/entity/LivingEntity;";
    private static final String NEW = "Lnet/minecraft/world/entity/player/Player;getAttributeValue(Lnet/minecraft/core/Holder;)D";

    private static List<String> repaired(String annotation, String handlerDesc, String wrapperDesc) {
        ClassNode node = new ClassNode();
        node.name = "mod/PlayerMixin";
        MethodNode h = new MethodNode(Opcodes.ACC_PRIVATE, "sweep", handlerDesc, null, null);
        AnnotationNode at = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/At;");
        at.values = new ArrayList<>(List.of("value", "INVOKE", "target",
                "Lnet/minecraft/world/item/enchantment/EnchantmentHelper;getSweepingDamageRatio(" + LIVING + ")F"));
        AnnotationNode hook = new AnnotationNode(annotation);
        hook.values = new ArrayList<>(List.of("method", new ArrayList<>(List.of("attack(Lnet/minecraft/world/entity/Entity;)V")), "at", at));
        h.visibleAnnotations = new ArrayList<>(List.of(hook));
        node.methods.add(h);
        InjectionRepair.Counts counts = new InjectionRepair.Counts();
        InjectionRepair.run(node, List.of("net/minecraft/world/entity/player/Player"), new McHostIndex1201(new Mc1201Hierarchy()), java.util.Map.of(), counts);
        MethodNode w = node.methods.stream().filter(m -> m.name.endsWith("$mcc1201call")).findFirst().orElse(null);
        assertNotNull(w, "a wrapper of the new call: " + counts.notes);
        assertEquals(wrapperDesc, w.desc);
        assertEquals(List.of("value", "INVOKE", "target", NEW, "ordinal", 1), at.values);
        assertEquals(List.of(hook), w.visibleAnnotations);
        List<String> calls = new ArrayList<>();
        for (var in : w.instructions) if (in instanceof MethodInsnNode mi) calls.add(mi.name);
        return calls;
    }

    @Test
    void redirect() {
        assertEquals(List.of("sweeper", "sweep", "sweepValue"), repaired("Lorg/spongepowered/asm/mixin/injection/Redirect;", "(" + LIVING + ")F",
                "(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/core/Holder;)D"));
    }

    @Test
    void wrapOperation() {
        String op = "Lcom/llamalad7/mixinextras/injector/wrapoperation/Operation;";
        assertEquals(List.of("sweeper", "sweepRatio", "sweep", "sweepValue"), repaired("Lcom/llamalad7/mixinextras/injector/wrapoperation/WrapOperation;", "(" + LIVING + op + ")F",
                "(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/core/Holder;" + op + ")D"));
    }

    @Test
    void modifyExpressionValue() {
        assertEquals(List.of("sweepShare", "sweep", "sweepAnswer"), repaired("Lcom/llamalad7/mixinextras/injector/ModifyExpressionValue;", "(F)F", "(D)D"));
    }

    /** 1.16 to 1.19.2's static {@code DamageSource.playerAttack(player)} is a call on the level's {@code DamageSources}. */
    @Test
    void theAttacksDamageSource() {
        String desc = "(Lnet/minecraft/world/entity/player/Player;)Lnet/minecraft/world/damagesource/DamageSource;";
        ClassNode node = new ClassNode();
        node.name = "mod/PlayerMixin";
        MethodNode h = new MethodNode(Opcodes.ACC_PRIVATE, "source", desc, null, null);
        AnnotationNode at = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/At;");
        at.values = new ArrayList<>(List.of("value", "INVOKE", "target", "Lnet/minecraft/world/damagesource/DamageSource;playerAttack" + desc));
        AnnotationNode hook = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/Redirect;");
        hook.values = new ArrayList<>(List.of("method", new ArrayList<>(List.of("attack(Lnet/minecraft/world/entity/Entity;)V")), "at", at));
        h.visibleAnnotations = new ArrayList<>(List.of(hook));
        node.methods.add(h);
        InjectionRepair.Counts counts = new InjectionRepair.Counts();
        InjectionRepair.run(node, List.of("net/minecraft/world/entity/player/Player"), new McHostIndex1201(new Mc1201Hierarchy()), java.util.Map.of(), counts);
        assertEquals("Lnet/minecraft/world/damagesource/DamageSources;playerAttack" + desc, at.values.get(3), counts.notes.toString());
        assertEquals("(Lnet/minecraft/world/damagesource/DamageSources;" + desc.substring(1), node.methods.get(1).desc);
    }
}
