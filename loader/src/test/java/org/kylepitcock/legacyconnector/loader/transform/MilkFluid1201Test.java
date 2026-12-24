package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/** A translated jar that names the milk fluid gets the marker the runtime enables NeoForge's milk fluid for; one that does not, none. */
class MilkFluid1201Test {
    private static ClassNode with(org.objectweb.asm.tree.AbstractInsnNode... code) {
        ClassNode c = new ClassNode();
        c.name = "org/example/Mod";
        MethodNode m = new MethodNode(Opcodes.ACC_STATIC, "f", "()V", null, null);
        for (var in : code) m.instructions.add(in);
        m.instructions.add(new InsnNode(Opcodes.RETURN));
        c.methods.add(m);
        return c;
    }

    private static String scan(List<ClassNode> nodes, Map<String, byte[]> res) {
        byte[] out = MilkFluid1201.scan(nodes, res);
        return out == null ? null : new String(out, StandardCharsets.UTF_8);
    }

    @Test
    void codeThatNamesTheFluid() {
        assertNotNull(scan(List.of(with(new FieldInsnNode(Opcodes.GETSTATIC, "net/neoforged/neoforge/common/NeoForgeMod", "MILK",
                "Lnet/neoforged/neoforge/registries/DeferredHolder;"))), Map.of()), "Forge's ForgeMod.MILK");
        assertNotNull(scan(List.of(with(new LdcInsnNode("forge:milk"))), Map.of()), "the tag id in code");
        assertNotNull(scan(List.of(with(new LdcInsnNode("MILK"), new MethodInsnNode(Opcodes.INVOKESTATIC,
                "org/kylepitcock/legacyconnector/v1_17_1/migrate/Tags1171", "forgeFluidField", "(Ljava/lang/String;)Ljava/lang/Object;", false))), Map.of()),
                "Tags.Fluids.MILK read by name");
    }

    @Test
    void dataThatNamesTheFluid() {
        String marker = scan(List.of(), Map.of("data/mod/recipes/cheese.json",
                "{\"type\":\"mod:press\",\"fluid\":{\"tag\":\"forge:milk\",\"amount\":1000}}".getBytes(StandardCharsets.UTF_8)));
        assertTrue(marker != null && marker.contains("data/mod/recipes/cheese.json"), String.valueOf(marker));
        assertNotNull(scan(List.of(), Map.of("data/forge/tags/fluids/milk.json", "{\"values\":[]}".getBytes(StandardCharsets.UTF_8))), "the tag file");
    }

    @Test
    void nothingElse() {
        assertNull(scan(List.of(with(new LdcInsnNode("milk_bucket"), new FieldInsnNode(Opcodes.GETSTATIC, "net/neoforged/neoforge/common/EffectCures", "MILK",
                "Lnet/neoforged/neoforge/common/EffectCure;"))), Map.of("data/mod/recipes/bucket.json",
                "{\"result\":\"minecraft:milk_bucket\"}".getBytes(StandardCharsets.UTF_8), "assets/mod/lang/en_us.json", "\"forge:milk\"".getBytes(StandardCharsets.UTF_8))));
    }
}
