package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import javax.script.Invocable;
import javax.script.ScriptEngine;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;
import org.openjdk.nashorn.api.scripting.NashornScriptEngineFactory;
import org.openjdk.nashorn.api.scripting.ScriptObjectMirror;

/** A coremod that replaces an instruction of the game by its own: skipped when the new value cannot be what the code after it takes ({@link JsCoremods1201#GUARD}). */
class JsCoremodReplaced1201Test {
    private static final String FEATURE = "net/minecraft/world/level/levelgen/feature/Feature", KEY = "net/minecraft/resources/ResourceKey";

    /** The shape of a 1.14.4 mod's dragon fight patch: the first instruction of an opcode is replaced with {@code instr.set}. */
    private static String script(String type, String... opcodeAndInsn) {
        StringBuilder loops = new StringBuilder();
        for (int i = 0; i < opcodeAndInsn.length; i += 2) {
            loops.append("""
                    for(var i = 0; i < instr.size(); i++) {
                        var currentInstr = instr.get(i);
                        if(currentInstr.getOpcode() == Opcodes.%s) {
                            instr.set(currentInstr, new %s);
                            break;
                        }
                    }
                    """.formatted(opcodeAndInsn[i], opcodeAndInsn[i + 1]));
        }
        return """
                var Opcodes = Java.type('org.objectweb.asm.Opcodes');
                var FieldInsnNode = Java.type('org.objectweb.asm.tree.FieldInsnNode');
                var MethodInsnNode = Java.type('org.objectweb.asm.tree.MethodInsnNode');
                var TypeInsnNode = Java.type('org.objectweb.asm.tree.TypeInsnNode');
                function patch(method) {
                    var instr = method.instructions;
                    %s
                    return method;
                }
                function initializeCoreMod() {
                    return {
                        'patch': {
                            'target': { 'type': '%s', 'class': 'net.minecraft.world.level.dimension.end.EndDragonFight', 'methodName': 'm', 'methodDesc': '()V' },
                            'transformer': function(node) {
                                if (node.methods) { patch(node.methods.get(0)); return node; }
                                return patch(node);
                            }
                        }
                    };
                }
                """.formatted(loops, type);
    }

    private static String field(String desc) {
        return "FieldInsnNode(Opcodes.GETSTATIC, \"mod/Features\", \"MINE\", \"" + desc + "\")";
    }

    private static MethodNode method(String desc, AbstractInsnNode... code) {
        MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC, "m", desc, null, null);
        for (AbstractInsnNode i : code) m.instructions.add(i);
        return m;
    }

    @SuppressWarnings("unchecked")
    private static void run(String script, Object node) throws Exception {
        ScriptEngine engine = new NashornScriptEngineFactory().getScriptEngine("--language=es6");
        engine.eval(JsCoremods1201.guarded(JsCoremods1201.convert(script, n -> n, Map.of())));
        Map<String, Object> map = (Map<String, Object>) ((Invocable) engine).invokeFunction("initializeCoreMod");
        ((ScriptObjectMirror) ((Map<String, Object>) map.get("patch")).get("transformer")).call(null, node);
    }

    private static List<AbstractInsnNode> code(MethodNode m) {
        return new ArrayList<>(List.of(m.instructions.toArray()));
    }

    private static boolean patched(String script, MethodNode m) throws Exception {
        List<AbstractInsnNode> before = code(m);
        run(script, m);
        return !before.equals(code(m));
    }

    /** {@code EndDragonFight.spawnNewGateway} of 1.21.1: {@code registryAccess().registry(Registries.CONFIGURED_FEATURE)}. */
    private static MethodNode gateway() {
        return method("()V", new VarInsnNode(Opcodes.ALOAD, 0),
                new FieldInsnNode(Opcodes.GETFIELD, "net/minecraft/world/level/dimension/end/EndDragonFight", "level", "Lnet/minecraft/server/level/ServerLevel;"),
                new MethodInsnNode(Opcodes.INVOKEVIRTUAL, "net/minecraft/server/level/ServerLevel", "registryAccess", "()Lnet/minecraft/core/RegistryAccess;", false),
                new FieldInsnNode(Opcodes.GETSTATIC, "net/minecraft/core/registries/Registries", "CONFIGURED_FEATURE", "L" + KEY + ";"),
                new MethodInsnNode(Opcodes.INVOKEINTERFACE, "net/minecraft/core/RegistryAccess", "registry", "(L" + KEY + ";)Ljava/util/Optional;", true),
                new InsnNode(Opcodes.POP), new InsnNode(Opcodes.RETURN));
    }

    @Test
    void aFeatureInThePlaceOfAResourceKeyIsSkipped() throws Exception {
        assertFalse(patched(script("METHOD", "GETSTATIC", field("L" + FEATURE + ";")), gateway()));
    }

    @Test
    void aClassTransformerIsCheckedToo() throws Exception {
        ClassNode c = new ClassNode();
        c.version = 65;
        c.access = Opcodes.ACC_PUBLIC;
        c.name = "net/minecraft/world/level/dimension/end/EndDragonFight";
        c.superName = "java/lang/Object";
        c.methods.add(gateway());
        run(script("CLASS", "GETSTATIC", field("L" + FEATURE + ";")), c);
        assertTrue(java.util.Arrays.stream(c.methods.get(0).instructions.toArray()).noneMatch(i -> i instanceof FieldInsnNode f && f.owner.equals("mod/Features")));
    }

    /** The code before 1.18: the field was a feature and its method is called; a subclass and the same type fit as well. */
    @Test
    void aValueThatFitsIsReplaced() throws Exception {
        for (String mine : List.of("L" + FEATURE + ";", "Lnet/minecraft/world/level/levelgen/feature/EndGatewayFeature;")) {
            assertTrue(patched(script("METHOD", "GETSTATIC", field(mine)), method("()V",
                    new FieldInsnNode(Opcodes.GETSTATIC, FEATURE, "END_GATEWAY", "L" + FEATURE + ";"),
                    new MethodInsnNode(Opcodes.INVOKEVIRTUAL, FEATURE, "configuredCodec", "()Lcom/mojang/serialization/MapCodec;", false),
                    new InsnNode(Opcodes.POP), new InsnNode(Opcodes.RETURN))));
        }
    }

    /** Two unrelated types, but the code after them takes either: an argument of a shared super type, or any object. */
    @Test
    void siblingsFitWhereTheirSuperTypeIsTaken() throws Exception {
        String item = "Lnet/minecraft/world/item/Item;", block = "Lnet/minecraft/world/level/block/Block;";
        assertTrue(patched(script("METHOD", "GETSTATIC", field(item)), method("()V", new FieldInsnNode(Opcodes.GETSTATIC, "net/minecraft/world/level/block/Blocks", "FIRE", block),
                new InsnNode(Opcodes.ICONST_1),
                new MethodInsnNode(Opcodes.INVOKESTATIC, "x/Y", "drop", "(Lnet/minecraft/world/level/ItemLike;I)V", false), new InsnNode(Opcodes.RETURN))));
        assertTrue(patched(script("METHOD", "GETSTATIC", field(item)), method("()Ljava/lang/Object;",
                new FieldInsnNode(Opcodes.GETSTATIC, "net/minecraft/world/level/block/Blocks", "FIRE", block), new InsnNode(Opcodes.ARETURN))));
        assertFalse(patched(script("METHOD", "GETSTATIC", field(item)), method("(I)" + block,
                new FieldInsnNode(Opcodes.GETSTATIC, "net/minecraft/world/level/block/Blocks", "FIRE", block), new InsnNode(Opcodes.ARETURN))));
    }

    /** A mod's own class proves nothing against a game class; it is never a String. */
    @Test
    void anUnknownTypeRunsAsBefore() throws Exception {
        assertTrue(patched(script("METHOD", "GETSTATIC", field("Lmod/MyFeature;")), gateway()));
        assertFalse(patched(script("METHOD", "GETSTATIC", field("Lmod/MyFeature;")), method("()Ljava/lang/String;",
                new FieldInsnNode(Opcodes.GETSTATIC, "net/minecraft/x/Y", "NAME", "Ljava/lang/String;"), new InsnNode(Opcodes.ARETURN))));
    }

    private static MethodNode podium(AbstractInsnNode... first) {
        String p = "net/minecraft/world/level/levelgen/feature/EndPodiumFeature";
        List<AbstractInsnNode> l = new ArrayList<>(List.of(first));
        l.addAll(List.of(new TypeInsnNode(Opcodes.NEW, p), new InsnNode(Opcodes.DUP), new VarInsnNode(Opcodes.ILOAD, 1),
                new MethodInsnNode(Opcodes.INVOKESPECIAL, p, "<init>", "(Z)V", false), new VarInsnNode(Opcodes.ASTORE, 2), new InsnNode(Opcodes.RETURN)));
        return method("(Z)V", l.toArray(AbstractInsnNode[]::new));
    }

    private static final String MY_NEW = "TypeInsnNode(Opcodes.NEW, \"mod/MyPodium\")", MY_INIT = "MethodInsnNode(Opcodes.INVOKESPECIAL, \"mod/MyPodium\", \"<init>\", \"(Z)V\")";

    @Test
    void aReplacedNewAndItsConstructorCall() throws Exception {
        assertTrue(patched(script("METHOD", "NEW", MY_NEW, "INVOKESPECIAL", MY_INIT), podium()));
        // the constructor call is left alone, or is that of another object made earlier, or takes other arguments
        assertFalse(patched(script("METHOD", "NEW", MY_NEW), podium()));
        assertFalse(patched(script("METHOD", "INVOKESPECIAL", MY_INIT), podium()));
        assertFalse(patched(script("METHOD", "NEW", MY_NEW, "INVOKESPECIAL", MY_INIT.replace("(Z)V", "(I" + "L" + KEY + ";)V")), podium()));
    }

    @Test
    void theTableListsWhatAValueCanBe() {
        String t = JsCoremods1201.valueTypes(script("METHOD", "GETSTATIC", field("L" + FEATURE + ";")));
        assertTrue(t.contains("'net/minecraft/world/level/levelgen/feature/EndGatewayFeature'"), t);
        assertFalse(t.contains(KEY));
        assertEquals("", JsCoremods1201.valueTypes("function initializeCoreMod() { return {}; }"));
    }
}
