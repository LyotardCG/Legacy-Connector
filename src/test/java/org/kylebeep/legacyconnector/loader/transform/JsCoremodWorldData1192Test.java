package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.List;
import java.util.Map;
import javax.script.Invocable;
import javax.script.ScriptEngine;
import net.minecraft.core.LayeredRegistryAccess;
import net.minecraft.core.RegistryAccess;
import net.minecraft.server.RegistryLayer;
import net.minecraft.server.WorldLoader;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.v1_19_2.migrate.WorldData1192;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;
import org.objectweb.asm.tree.analysis.Analyzer;
import org.objectweb.asm.tree.analysis.BasicVerifier;
import org.openjdk.nashorn.api.scripting.NashornScriptEngineFactory;

/**
 * A 1.19.2 coremod patch right after {@code WorldDataSupplier.get} in {@code WorldLoader.load} (SandBox's template pool extensions: DUP and a static hook
 * that takes the pair of world data and registries), run on the game's own 1.21.1 method.
 */
class JsCoremodWorldData1192Test {
    private static final String PAIR = "Lcom/mojang/datafixers/util/Pair;";

    /** The shape of SandBox's script; {@code first} is what it puts before the hook, {@code args} the hook's descriptor. */
    private static String script(String first, String hookDesc) {
        return """
                var Opcodes = Java.type('org.objectweb.asm.Opcodes');
                var InsnNode = Java.type('org.objectweb.asm.tree.InsnNode');
                var InsnList = Java.type('org.objectweb.asm.tree.InsnList');
                var MethodInsnNode = Java.type('org.objectweb.asm.tree.MethodInsnNode');
                function initializeCoreMod() {
                  return {
                    'patch': {
                      'target': { 'type': 'METHOD', 'class': 'net.minecraft.server.WorldLoader', 'methodName': 'load', 'methodDesc': 'x' },
                      'transformer': function (method) {
                        var target = new InsnList();
                        target.add(new InsnNode(Opcodes.FIRST));
                        target.add(new MethodInsnNode(Opcodes.INVOKESTATIC, 'mod/Hooks', 'hook', 'HOOK', false));
                        for (var i = 0; i < method.instructions.size(); i++) {
                          var node = method.instructions.get(i);
                          if (node.getOpcode() == Opcodes.INVOKEINTERFACE && node.owner == 'net/minecraft/server/WorldLoader$WorldDataSupplier'
                              && node.name == 'get' && node.desc == '(Lnet/minecraft/server/packs/resources/ResourceManager;Lnet/minecraft/world/level/DataPackConfig;)Lcom/mojang/datafixers/util/Pair;') {
                            method.instructions.insert(node, target);
                            return method;
                          }
                        }
                        throw new Error('Failed to patch');
                      }
                    }
                  };
                }
                """.replace("FIRST", first).replace("HOOK", hookDesc);
    }

    private static MethodNode load() throws Exception {
        ClassNode loader = new ClassNode();
        try (var in = WorldLoader.class.getResourceAsStream("WorldLoader.class")) {
            new ClassReader(in).accept(loader, ClassReader.SKIP_FRAMES);
        }
        return loader.methods.stream().filter(m -> m.name.equals("load")).findFirst().orElseThrow();
    }

    @SuppressWarnings("unchecked")
    private static MethodNode transform(String script) throws Exception {
        ScriptEngine engine = new NashornScriptEngineFactory().getScriptEngine("--language=es6");
        engine.eval(JsCoremods1201.guarded(JsCoremods1201.convert(script, s -> s, Map.of())));
        Map<String, Object> map = (Map<String, Object>) ((Invocable) engine).invokeFunction("initializeCoreMod");
        Object fn = ((Map<String, Object>) map.get("patch")).get("transformer");
        MethodNode m = load();
        ((org.openjdk.nashorn.api.scripting.ScriptObjectMirror) fn).call(null, m);
        return m;
    }

    private static MethodInsnNode call(MethodNode m, String name) {
        for (AbstractInsnNode n : m.instructions) if (n instanceof MethodInsnNode c && c.name.equals(name)) return c;
        return null;
    }

    private static AbstractInsnNode nextReal(AbstractInsnNode n) {
        do n = n.getNext(); while (n != null && n.getOpcode() < 0);
        return n;
    }

    @Test
    void theHookGetsTheWorldDataAndTheLoadedRegistries() throws Exception {
        MethodNode m = transform(script("DUP", "(" + PAIR + ")V"));
        MethodInsnNode hook = call(m, "hook"), pair = call(m, "loaded");
        assertNotNull(hook, "the patch is applied");
        assertEquals("org/kylebeep/legacyconnector/v1_19_2/migrate/WorldData1192", pair.owner);
        assertSame(pair, hook.getPrevious().getPrevious());
        assertEquals(Opcodes.POP, hook.getNext().getOpcode(), "the pair is not left on the stack");
        VarInsnNode registries = (VarInsnNode) pair.getPrevious(), output = (VarInsnNode) registries.getPrevious();
        assertEquals(output.var, ((VarInsnNode) nextReal(call(m, "get"))).var, "what the supplier answered");
        assertEquals(registries.var, ((VarInsnNode) nextReal(call(m, "replaceFrom"))).var, "the registries with the dimensions in");
        assertEquals("(Lnet/minecraft/server/WorldLoader$DataLoadContext;)Lnet/minecraft/server/WorldLoader$DataLoadOutput;", call(m, "get").desc,
                "the only call of the supplier is the game's own: the anchor is gone");
        int hookAt = m.instructions.indexOf(hook), resourcesAt = m.instructions.indexOf(call(m, "loadResources"));
        assertEquals(true, hookAt < resourcesAt, "before the server's resources are loaded, as in 1.19.2");
        m.maxStack += 4;
        assertDoesNotThrow(() -> new Analyzer<>(new BasicVerifier()).analyze("net/minecraft/server/WorldLoader", m));
    }

    @Test
    void anotherPatchThereIsNotApplied() throws Exception {
        int size = load().instructions.size();
        for (MethodNode m : List.of(transform(script("DUP", "(" + PAIR + ")" + PAIR)), transform(script("NOP", "(" + PAIR + ")V")))) {
            assertNull(call(m, "hook"), "it may change the pair, which 1.21.1 does not read back");
            assertEquals(size, m.instructions.size(), "the method is as it was");
        }
    }

    @Test
    void thePairHoldsBothValues() {
        var registries = new LayeredRegistryAccess<RegistryLayer>(List.of()); // no layers: RegistryLayer itself needs the game's registries
        var pair = WorldData1192.loaded(new WorldLoader.DataLoadOutput<>("world data", RegistryAccess.EMPTY), registries);
        assertEquals("world data", pair.getFirst());
        assertSame(registries.compositeAccess(), pair.getSecond());
    }
}
