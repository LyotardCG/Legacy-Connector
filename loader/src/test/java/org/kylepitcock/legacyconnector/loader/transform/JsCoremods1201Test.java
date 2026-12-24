package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import java.util.function.UnaryOperator;
import org.junit.jupiter.api.Test;

class JsCoremods1201Test {
    private static String convert(String script) {
        return JsCoremods1201.convert(script, UnaryOperator.identity(), Map.of("m_63993_", "generator"));
    }

    @Test
    void plainMapCallBecomesIdentity() {
        assertEquals("var n = (function (n) { return n; })('generator');", convert("var n = ASMAPI.mapMethod('m_63993_');"));
    }

    @Test
    void qualifiedMapCallKeepsNoDanglingQualifier() {
        // TypeScript output: the module object in front of ASMAPI
        String out = convert("if (m.name == coremods_1.ASMAPI.mapMethod('m_63993_') && m.desc == x) {}");
        assertEquals("if (m.name == (function (n) { return n; })('generator') && m.desc == x) {}", out);
        assertFalse(out.contains("coremods_1."));
    }

    @Test
    void otherCallsAreKept() {
        assertEquals("coremods_1.ASMAPI.log('INFO', 'x');", convert("coremods_1.ASMAPI.log('INFO', 'x');"));
        assertEquals("(function (n) { return n; })('generator')", convert("ASMAPI.mapField('m_63993_')"));
    }

    @Test
    void hookDescriptorsTakeTheMigratedMinecraftClassesButTargetsKeepVanillaOnes() {
        var mc = java.util.Map.of("net/minecraft/world/item/enchantment/Enchantment", "org/kylepitcock/legacyconnector/v1_20_1/migrate/LegacyEnchantment");
        String script = "var t = {'type': 'METHOD', 'class': 'net.minecraft.world.item.enchantment.Enchantment', 'methodName': 'x',"
                + " 'methodDesc': '(Lnet/minecraft/world/item/enchantment/Enchantment;)I'};"
                + " new MethodInsnNode(184, 'mod/Hooks', 'getMaxLevel', '(Lnet/minecraft/world/item/enchantment/Enchantment;)I', false);";
        String out = JsCoremods1201.convert(script, n -> n, java.util.Map.of(), mc);
        assertTrue(out.contains("'methodDesc': '(Lnet/minecraft/world/item/enchantment/Enchantment;)I'"), out);
        assertTrue(out.contains("'getMaxLevel', '(Lorg/kylepitcock/legacyconnector/v1_20_1/migrate/LegacyEnchantment;)I'"), out);
        assertTrue(out.contains("'class': 'net.minecraft.world.item.enchantment.Enchantment'"), out);
    }

    /**
     * NeoForge's coremod engine (coremods 7) lets scripts load only these classes ({@code CoreModScriptingEngine.ALLOWED_PACKAGES/ALLOWED_CLASSES}); a
     * {@code Java.type} of any other class throws while the script loads and the game stops (ClassNode did, in a 1.19.2 pack run).
     */
    @Test
    void theGuardLoadsOnlyClassesTheCoremodSandboxAllows() {
        java.util.Set<String> packages = java.util.Set.of("java.util", "java.util.function", "org.objectweb.asm.util");
        java.util.Set<String> classes = java.util.Set.of("org.objectweb.asm.Attribute", "org.objectweb.asm.Handle", "org.objectweb.asm.Label",
                "org.objectweb.asm.Opcodes", "org.objectweb.asm.Type", "org.objectweb.asm.TypePath", "org.objectweb.asm.TypeReference",
                "org.objectweb.asm.tree.AbstractInsnNode", "org.objectweb.asm.tree.FieldInsnNode", "org.objectweb.asm.tree.FieldNode",
                "org.objectweb.asm.tree.FrameNode", "org.objectweb.asm.tree.IincInsnNode", "org.objectweb.asm.tree.InsnList",
                "org.objectweb.asm.tree.InsnNode", "org.objectweb.asm.tree.IntInsnNode", "org.objectweb.asm.tree.InvokeDynamicInsnNode",
                "org.objectweb.asm.tree.JumpInsnNode", "org.objectweb.asm.tree.LabelNode", "org.objectweb.asm.tree.LdcInsnNode",
                "org.objectweb.asm.tree.LineNumberNode", "org.objectweb.asm.tree.LocalVariableAnnotationNode", "org.objectweb.asm.tree.LocalVariableNode",
                "org.objectweb.asm.tree.LookupSwitchInsnNode", "org.objectweb.asm.tree.MethodInsnNode", "org.objectweb.asm.tree.MethodNode",
                "org.objectweb.asm.tree.MultiANewArrayInsnNode", "org.objectweb.asm.tree.ParameterNode", "org.objectweb.asm.tree.TableSwitchInsnNode",
                "org.objectweb.asm.tree.TryCatchBlockNode", "org.objectweb.asm.tree.TypeAnnotationNode", "org.objectweb.asm.tree.TypeInsnNode",
                "org.objectweb.asm.tree.VarInsnNode", "net.neoforged.coremod.api.ASMAPI");
        var m = java.util.regex.Pattern.compile("Java\\.type\\('([^']+)'\\)").matcher(JsCoremods1201.GUARD);
        int found = 0;
        while (m.find()) {
            String name = m.group(1);
            String pkg = name.substring(0, name.lastIndexOf('.'));
            assertTrue(classes.contains(name) || packages.contains(pkg), name + " is not loadable from a coremod script");
            found++;
        }
        assertTrue(found > 0);
    }

    /** A coremod script that loads a shared file with ASMAPI.loadFile: the file (and what it loads) is found, and converted like the script. */
    @Test
    void filesLoadedByAScriptAreFoundAndConverted() {
        Map<String, byte[]> jar = new java.util.HashMap<>();
        jar.put("coremods/hook.js", ("function initializeCoreMod() {\n    Java.type('net.minecraftforge.coremod.api.ASMAPI').loadFile('coremods/core_functions.js')\n"
                + "    return {};\n}\n").getBytes(java.nio.charset.StandardCharsets.UTF_8));
        jar.put("coremods/core_functions.js", "var ASM = Java.type('net.minecraftforge.coremod.api.ASMAPI');\nASM.loadFile(\"/coremods/more.js\");\n"
                .getBytes(java.nio.charset.StandardCharsets.UTF_8));
        jar.put("coremods/more.js", "var x = 1;\n".getBytes(java.nio.charset.StandardCharsets.UTF_8));
        java.util.Set<String> listed = java.util.Set.of("coremods/hook.js");
        assertEquals(java.util.Set.of("coremods/core_functions.js", "coremods/more.js"), JsCoremods1201.loadedFiles(listed, jar::get));
        // a listed script or a file the jar lacks is not a library
        jar.put("coremods/other.js", "ASMAPI.loadFile('coremods/hook.js'); ASMAPI.loadFile('coremods/missing.js');".getBytes(java.nio.charset.StandardCharsets.UTF_8));
        assertEquals(java.util.Set.of(), JsCoremods1201.loadedFiles(java.util.Set.of("coremods/other.js", "coremods/hook.js"), jar::get)
                .stream().filter(f -> !f.equals("coremods/core_functions.js") && !f.equals("coremods/more.js")).collect(java.util.stream.Collectors.toSet()));
        String converted = convert(new String(jar.get("coremods/core_functions.js"), java.nio.charset.StandardCharsets.UTF_8));
        assertTrue(converted.contains("net.neoforged.coremod.api.ASMAPI"), converted);
        assertFalse(converted.contains("net.minecraftforge.coremod.api.ASMAPI"), converted);
    }
}
