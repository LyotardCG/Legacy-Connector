package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * A 1.20.1 recipe condition gets the {@code codec()} 1.21.1's {@code ICondition} asks for. A condition declaring {@code getID()} calls it by name; an abstract
 * condition base that leaves {@code getID()} to its subclasses (1.20.1's interface declared it, 1.21.1's has none) asks the condition's own class at run time,
 * as the name could not link from the base.
 */
class ConditionCodec1201Test implements Opcodes {
    private static final String CONDITION = "net/neoforged/neoforge/common/conditions/ICondition";
    private static final String ID = "()Lnet/minecraft/resources/ResourceLocation;";
    private static final String CODEC = "()Lcom/mojang/serialization/MapCodec;";

    private static ClassNode condition(String name, int access, boolean declaresId) {
        ClassNode c = new ClassNode();
        c.version = V17;
        c.access = ACC_PUBLIC | access;
        c.name = name;
        c.superName = "java/lang/Object";
        c.interfaces = new ArrayList<>(List.of(CONDITION));
        if (declaresId) {
            MethodNode m = new MethodNode(ACC_PUBLIC, "getID", ID, null, null);
            m.instructions.add(new InsnNode(ACONST_NULL));
            m.instructions.add(new InsnNode(ARETURN));
            c.methods.add(m);
        }
        return c;
    }

    private static List<String> calls(ClassNode c) {
        MethodNode codec = c.methods.stream().filter(m -> m.name.equals("codec") && m.desc.equals(CODEC)).findFirst().orElse(null);
        assertNotNull(codec, "codec() added to " + c.name);
        List<String> out = new ArrayList<>();
        for (AbstractInsnNode in : codec.instructions) if (in instanceof MethodInsnNode call) out.add(call.owner + "." + call.name);
        return out;
    }

    @Test
    void aConditionWithItsOwnIdCallsItByName() {
        ClassNode c = condition("mod/ModLoadedCondition", 0, true);
        Mc1201Migration.apply(c, new Mc1201Hierarchy());
        assertEquals(List.of("mod/ModLoadedCondition.getID", "legacyconnector/v1_20_1/net/minecraftforge/common/crafting/CraftingHelper.conditionCodecOf"), calls(c));
    }

    @Test
    void anAbstractBaseWithoutGetIdAsksTheConditionsClass() {
        ClassNode c = condition("mod/TagCondition", ACC_ABSTRACT, false);
        Mc1201Migration.apply(c, new Mc1201Hierarchy());
        assertEquals(List.of("legacyconnector/v1_20_1/net/minecraftforge/common/crafting/CraftingHelper.conditionCodecOfCondition"), calls(c));
    }
}
