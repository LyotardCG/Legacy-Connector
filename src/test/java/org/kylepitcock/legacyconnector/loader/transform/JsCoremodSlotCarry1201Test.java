package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Map;
import javax.script.Invocable;
import javax.script.ScriptEngine;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;
import org.openjdk.nashorn.api.scripting.NashornScriptEngineFactory;

/**
 * A 1.20.1 coremod patch that loads a local by its 1.20.1 slot number, run through both guards in Nashorn: a local of a subclass of the hook's type is
 * that type (Voidscape's light texture hooks take the Level, 1.21.1 keeps a ClientLevel there), and a value that moved to another slot is followed there
 * when exactly one local holds the hook's type and was stored on the straight path before the patch (Voidscape's cape hook: the chest ItemStack moved from
 * slot 11 to 12 when 1.21.1 put the PlayerSkin in 11).
 */
class JsCoremodSlotCarry1201Test {
    private static final String ITEM_STACK = "net/minecraft/world/item/ItemStack";
    private static final String SKIN = "net/minecraft/client/resources/PlayerSkin";
    private static final String PLAYER = "net/minecraft/client/player/AbstractClientPlayer";

    /** After the first call named {@code after}, load {@code slot} and pass it with the boolean on the stack to a static hook taking {@code type}. */
    private static String script(String after, int slot, String type) {
        return """
                var Opcodes = Java.type('org.objectweb.asm.Opcodes');
                var VarInsnNode = Java.type('org.objectweb.asm.tree.VarInsnNode');
                var MethodInsnNode = Java.type('org.objectweb.asm.tree.MethodInsnNode');
                function initializeCoreMod() {
                  return {
                    'patch': {
                      'target': { 'type': 'METHOD', 'class': 'net.minecraft.client.Target', 'methodName': 'render', 'methodDesc': 'x' },
                      'transformer': function (m) {
                        var list = m.instructions.toArray(), at = null;
                        for (var i = 0; i < list.length; i++) if (at == null && list[i].getOpcode() === 182 && list[i].name == 'AFTER') at = list[i];
                        m.instructions.insert(at, new VarInsnNode(Opcodes.ALOAD, SLOT));
                        m.instructions.insert(m.instructions.get(m.instructions.indexOf(at) + 1),
                            new MethodInsnNode(Opcodes.INVOKESTATIC, 'mod/Hooks', 'hook', '(ZLTYPE;)Z', false));
                        return m;
                      }
                    }
                  };
                }
                """.replace("AFTER", after).replace("SLOT", Integer.toString(slot)).replace("TYPE", type);
    }

    @SuppressWarnings("unchecked")
    private static void transform(String script, MethodNode m) throws Exception {
        ScriptEngine engine = new NashornScriptEngineFactory().getScriptEngine("--language=es6");
        engine.eval(JsCoremods1201.guarded(JsCoremods1201.convert(script, s -> s, Map.of())));
        Map<String, Object> map = (Map<String, Object>) ((Invocable) engine).invokeFunction("initializeCoreMod");
        Object fn = ((Map<String, Object>) map.get("patch")).get("transformer");
        ((org.openjdk.nashorn.api.scripting.ScriptObjectMirror) fn).call(null, m);
    }

    /** CapeLayer.render on 1.21.1, cut down: skin in 11, chest stack in 12, then {@code stack.is(item)}; {@code jumpIn} puts a way in between. */
    private static MethodNode cape(boolean jumpIn) {
        MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC, "render", "(L" + PLAYER + ";)V", null, null);
        m.maxLocals = 13;
        m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 1));
        m.instructions.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, PLAYER, "getSkin", "()L" + SKIN + ";", false));
        m.instructions.add(new VarInsnNode(Opcodes.ASTORE, 11));
        m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 1));
        m.instructions.add(new FieldInsnNode(Opcodes.GETSTATIC, "net/minecraft/world/entity/EquipmentSlot", "CHEST", "Lnet/minecraft/world/entity/EquipmentSlot;"));
        m.instructions.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, PLAYER, "getItemBySlot", "(Lnet/minecraft/world/entity/EquipmentSlot;)L" + ITEM_STACK + ";", false));
        m.instructions.add(new VarInsnNode(Opcodes.ASTORE, 12));
        LabelNode in = new LabelNode();
        if (jumpIn) m.instructions.add(in);
        m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 12));
        m.instructions.add(new FieldInsnNode(Opcodes.GETSTATIC, "net/minecraft/world/item/Items", "ELYTRA", "Lnet/minecraft/world/item/Item;"));
        m.instructions.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, ITEM_STACK, "is", "(Lnet/minecraft/world/item/Item;)Z", false));
        m.instructions.add(new InsnNode(Opcodes.POP));
        if (jumpIn) m.instructions.add(new JumpInsnNode(Opcodes.GOTO, in));
        m.instructions.add(new InsnNode(Opcodes.RETURN));
        return m;
    }

    private static VarInsnNode loadBeforeHook(MethodNode m) {
        for (AbstractInsnNode n : m.instructions) {
            if (n instanceof MethodInsnNode c && c.name.equals("hook")) return (VarInsnNode) c.getPrevious();
        }
        return null;
    }

    @Test
    void aValueThatMovedSlotIsFollowed() throws Exception {
        MethodNode m = cape(false);
        transform(script("is", 11, ITEM_STACK), m);
        VarInsnNode load = loadBeforeHook(m);
        assertEquals(12, load == null ? -1 : load.var, "the chest stack is local 12 on 1.21.1; local 11 is the skin");
    }

    @Test
    void aSlotStoredBehindAnotherWayInIsNotGuessed() throws Exception {
        MethodNode m = cape(true);
        transform(script("is", 11, ITEM_STACK), m);
        assertEquals(null, loadBeforeHook(m), "another path reaches the patch: the patch is undone as before");
    }

    @Test
    void aSubclassOfTheHooksTypeIsThatType() throws Exception {
        MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC, "render", "(F)V", null, null);
        m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        m.instructions.add(new FieldInsnNode(Opcodes.GETFIELD, "net/minecraft/client/Minecraft", "level", "Lnet/minecraft/client/multiplayer/ClientLevel;"));
        m.instructions.add(new VarInsnNode(Opcodes.ASTORE, 2));
        m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 2));
        m.instructions.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, "net/minecraft/client/multiplayer/ClientLevel", "isRaining", "()Z", false));
        m.instructions.add(new InsnNode(Opcodes.POP));
        m.instructions.add(new InsnNode(Opcodes.RETURN));
        transform(script("isRaining", 2, "net/minecraft/world/level/Level"), m);
        VarInsnNode load = loadBeforeHook(m);
        assertEquals(2, load == null ? -1 : load.var, "a ClientLevel is a Level: the patch runs as written");
    }
}
