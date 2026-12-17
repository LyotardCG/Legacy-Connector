package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

class CoremodHookBridges1201Test {
    private static final String LEGACY = "Lorg/kylepitcock/legacyconnector/v1_20_1/migrate/LegacyEnchantment;";
    private static final String VANILLA = "Lnet/minecraft/world/item/enchantment/Enchantment;";

    private static byte[] hooks() {
        ClassWriter w = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        w.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, "mod/EnchHooks", null, "java/lang/Object", null);
        for (String[] m : new String[][] {{"getMaxLevel", "(" + LEGACY + "I)I"}, {"pick", "(" + LEGACY + ")" + LEGACY},
                {"many", "([" + LEGACY + ")I"}, {"other", "(Lorg/kylepitcock/legacyconnector/Other;)V"}}) {
            var v = w.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, m[0], m[1], null, null);
            v.visitCode();
            String ret = m[1].substring(m[1].indexOf(')') + 1);
            if (ret.equals("I")) {
                v.visitInsn(Opcodes.ICONST_0);
                v.visitInsn(Opcodes.IRETURN);
            } else if (ret.equals("V")) {
                v.visitInsn(Opcodes.RETURN);
            } else {
                v.visitVarInsn(Opcodes.ALOAD, 0);
                v.visitInsn(Opcodes.ARETURN);
            }
            v.visitMaxs(0, 0);
            v.visitEnd();
        }
        w.visitEnd();
        return w.toByteArray();
    }

    private static MethodNode method(ClassNode n, String name, String desc) {
        for (MethodNode m : n.methods) if (m.name.equals(name) && m.desc.equals(desc)) return m;
        return null;
    }

    @Test
    void hooksTheScriptsNameGetVanillaTypedOverloadsThatConvertBothWays() {
        Map<String, byte[]> classes = new HashMap<>();
        classes.put("mod/EnchHooks.class", hooks());
        classes.put("mod/Unrelated.class", hooks());
        int added = CoremodHookBridges1201.apply(classes, List.of("ASMAPI.buildMethodCall('mod/EnchHooks', 'getMaxLevel', ...)"));
        assertEquals(2, added);
        ClassNode n = new ClassNode();
        new ClassReader(classes.get("mod/EnchHooks.class")).accept(n, 0);
        MethodNode max = method(n, "getMaxLevel", "(" + VANILLA + "I)I");
        assertNotNull(max);
        var calls = java.util.Arrays.stream(max.instructions.toArray()).filter(i -> i instanceof MethodInsnNode).map(i -> ((MethodInsnNode) i).name).toList();
        assertEquals(List.of("legacyOf", "getMaxLevel"), calls);
        MethodNode pick = method(n, "pick", "(" + VANILLA + ")" + VANILLA);
        assertNotNull(pick);
        calls = java.util.Arrays.stream(pick.instructions.toArray()).filter(i -> i instanceof MethodInsnNode).map(i -> ((MethodInsnNode) i).name).toList();
        assertEquals(List.of("legacyOf", "pick", "vanillaOf"), calls);
        // arrays and layer types without a conversion get none
        assertNull(method(n, "many", "([" + VANILLA + ")I"));
        assertEquals(4 + 2, n.methods.size());
        // a class no script names is left alone
        ClassNode u = new ClassNode();
        new ClassReader(classes.get("mod/Unrelated.class")).accept(u, 0);
        assertEquals(4, u.methods.size());
        // the overload verifies
        org.objectweb.asm.util.CheckClassAdapter.verify(new ClassReader(classes.get("mod/EnchHooks.class")), false, new java.io.PrintWriter(java.io.Writer.nullWriter()));
    }

    @Test
    void vanillaDescriptorRefusesArraysAndUnconvertedLayerTypes() {
        assertEquals("(" + VANILLA + ")I", CoremodHookBridges1201.vanillaDescriptor("(" + LEGACY + ")I"));
        assertNull(CoremodHookBridges1201.vanillaDescriptor("([" + LEGACY + ")I"));
        assertNull(CoremodHookBridges1201.vanillaDescriptor("(Lorg/kylepitcock/legacyconnector/Other;)V"));
    }
}
