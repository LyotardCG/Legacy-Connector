package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;

/** Lookups of Java 8's JavaScript engine reach ScriptEngineCompat on both pipelines (runtime ScriptEngineCompatTest: what they answer). */
class ScriptEngineRows1201Test {
    private static final String MANAGER = "javax/script/ScriptEngineManager", ENGINE = "Ljavax/script/ScriptEngine;";
    private static final String HELPER = "org/kylebeep/legacyconnector/compat/jdk/ScriptEngineCompat";

    /** {@code new ScriptEngineManager(null).<name>("Nashorn")}, the bytecode of a 1.14.4 mod. */
    private static ClassNode lookup(String name, String desc) {
        MethodNode m = new MethodNode(Opcodes.ACC_STATIC, "newEngine", "()Ljava/lang/Object;", null, null);
        m.instructions.add(new TypeInsnNode(Opcodes.NEW, MANAGER));
        m.instructions.add(new InsnNode(Opcodes.DUP));
        m.instructions.add(new InsnNode(Opcodes.ACONST_NULL));
        m.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, MANAGER, "<init>", "(Ljava/lang/ClassLoader;)V", false));
        if (desc.startsWith("(L")) m.instructions.add(new LdcInsnNode("Nashorn"));
        m.instructions.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, MANAGER, name, desc, false));
        m.instructions.add(new InsnNode(Opcodes.ARETURN));
        m.maxStack = 3;
        ClassNode node = new ClassNode();
        node.version = Opcodes.V1_8;
        node.access = Opcodes.ACC_PUBLIC;
        node.name = "liba/Panels";
        node.superName = "java/lang/Object";
        node.methods.add(m);
        return node;
    }

    private static List<String> calls(ClassNode node) {
        return Arrays.stream(node.methods.get(0).instructions.toArray()).filter(i -> i instanceof MethodInsnNode).map(i -> (MethodInsnNode) i)
                .map(c -> (c.getOpcode() == Opcodes.INVOKESTATIC ? "" : "!") + c.owner + "." + c.name + c.desc).toList();
    }

    @Test
    void everyLookupIsAnsweredOnEveryVersion() {
        String byString = "(Ljava/lang/String;)" + ENGINE;
        for (String[] l : new String[][] {{"getEngineByName", byString}, {"getEngineByExtension", byString}, {"getEngineByMimeType", byString},
                {"getEngineFactories", "()Ljava/util/List;"}}) {
            List<String> expected = List.of("!" + MANAGER + ".<init>(Ljava/lang/ClassLoader;)V", HELPER + "." + l[0] + "(L" + MANAGER + ";" + l[1].substring(1));
            for (String source : List.of("1.13.2", "1.14.4", "1.15.2", "1.16.5", "1.17.1", "1.18.2", "1.19.2", "1.20.1")) {
                ClassNode node = lookup(l[0], l[1]);
                Mc1201Hierarchy h = new Mc1201Hierarchy();
                h.add(node);
                Mc1201Migration.apply(node, h, Mc1201Tables.forSource(source));
                assertEquals(expected, calls(node), source + " " + l[0]);
            }
            ClassNode node = lookup(l[0], l[1]);   // Beta to 1.12.2
            JavaCompatRedirects.apply(node);
            assertEquals(expected, calls(node), "shim " + l[0]);
        }
    }

    /** A mod that makes the engine itself names Java 8's classes; the game's copy has another package. */
    @Test
    void nashornsPublicClassesAreTheGamesCopy() {
        for (String source : List.of("1.13.2", "1.14.4", "1.15.2", "1.16.5", "1.17.1", "1.18.2", "1.19.2", "1.20.1")) {
            var classes = Mc1201Tables.forSource(source).classes;
            for (String c : List.of("AbstractJSObject", "ClassFilter", "JSObject", "NashornException", "NashornScriptEngine", "NashornScriptEngineFactory",
                    "ScriptObjectMirror", "ScriptUtils", "URLReader"))
                assertEquals("org/openjdk/nashorn/api/scripting/" + c, classes.get("jdk/nashorn/api/scripting/" + c), source);
        }
    }
}
