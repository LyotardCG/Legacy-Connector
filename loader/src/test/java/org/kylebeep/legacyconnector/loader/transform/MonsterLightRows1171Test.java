package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.Handle;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.InvokeDynamicInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/** The light rule a mod names for its monsters is its version's: by call, through its own monster class, and as the reference it registers. */
class MonsterLightRows1171Test {
    private static final String MONSTER = "net/minecraft/world/entity/monster/Monster", W = "org/kylebeep/legacyconnector/";
    private static final String END = "Lnet/minecraft/core/BlockPos;Ljava/util/Random;)Z", SERVER = "Lnet/minecraft/world/level/ServerLevelAccessor;";
    private static final String DARK = "(" + SERVER + END, RULES = "(Lnet/minecraft/world/entity/EntityType;" + SERVER + "Lnet/minecraft/world/entity/MobSpawnType;" + END;

    private static ClassNode migrated(String version, MethodNode m) {
        ClassNode node = new ClassNode();
        node.version = Opcodes.V17;
        node.access = Opcodes.ACC_PUBLIC;
        node.name = "test/Ghoul";
        node.superName = MONSTER;
        node.methods.add(m);
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(node);
        // the order of Forge1201Transformer: Random is RandomSource by the time the rows are read
        Mc1201Tables tables = Mc1201Tables.forSource(version);
        Random1182Pass.apply(node, h, tables.calls.keySet(), tables);
        Mc1201Migration.apply(node, h, tables);
        return node;
    }

    private static String called(String version, String owner, String name, String desc) {
        MethodNode m = new MethodNode(Opcodes.ACC_STATIC, "ask", desc, null, null);
        int args = Type.getArgumentTypes(desc).length;
        for (int i = 0; i < args; i++) m.instructions.add(new org.objectweb.asm.tree.VarInsnNode(Opcodes.ALOAD, i));
        m.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, owner, name, desc, false));
        m.instructions.add(new InsnNode(Opcodes.IRETURN));
        m.maxStack = m.maxLocals = 5;
        migrated(version, m);
        MethodInsnNode call = (MethodInsnNode) m.instructions.getLast().getPrevious();
        return call.owner.replace(W, "") + "." + call.name;
    }

    private static String referred(String version) {
        MethodNode m = new MethodNode(Opcodes.ACC_STATIC, "init", "()V", null, null);
        Handle factory = new Handle(Opcodes.H_INVOKESTATIC, "java/lang/invoke/LambdaMetafactory", "metafactory", "(Ljava/lang/invoke/MethodHandles$Lookup;Ljava/lang/String;"
                + "Ljava/lang/invoke/MethodType;Ljava/lang/invoke/MethodType;Ljava/lang/invoke/MethodHandle;Ljava/lang/invoke/MethodType;)Ljava/lang/invoke/CallSite;", false);
        InvokeDynamicInsnNode indy = new InvokeDynamicInsnNode("test", "()Lnet/minecraft/world/entity/SpawnPlacements$SpawnPredicate;", factory, Type.getMethodType(RULES),
                new Handle(Opcodes.H_INVOKESTATIC, MONSTER, "checkMonsterSpawnRules", RULES, false), Type.getMethodType(RULES));
        m.instructions.add(indy);
        m.instructions.add(new InsnNode(Opcodes.POP));
        m.instructions.add(new InsnNode(Opcodes.RETURN));
        m.maxStack = 1;
        migrated(version, m);
        Handle to = (Handle) indy.bsmArgs[1];
        return to.getOwner().replace(W, "") + "." + to.getName();
    }

    @Test
    void upTo1171() {
        for (String v : new String[] {"1.16.5", "1.17.1"}) {
            assertEquals("v1_17_1/migrate/MonsterLight1171.isDarkEnoughToSpawn", called(v, MONSTER, "isDarkEnoughToSpawn", DARK), v);
            assertEquals("v1_17_1/migrate/MonsterLight1171.checkMonsterSpawnRules", called(v, "test/Ghoul", "checkMonsterSpawnRules", RULES), v);
            assertEquals("v1_17_1/migrate/MonsterLight1171.checkMonsterSpawnRules", referred(v), v);
        }
    }

    @Test
    void in1182() {
        assertEquals("v1_18_2/migrate/MonsterLight1182.isDarkEnoughToSpawn", called("1.18.2", "test/Ghoul", "isDarkEnoughToSpawn", DARK));
        assertEquals("v1_18_2/migrate/MonsterLight1182.checkMonsterSpawnRules", referred("1.18.2"));
    }

    @Test
    void laterVersionsAskTheGame() {
        for (String v : new String[] {"1.19.2", "1.20.1"}) assertNull(Mc1201Tables.forSource(v).calls.get(MONSTER + ".checkMonsterSpawnRules" + RULES.replace(Random1182Pass.RANDOM, Random1182Pass.SOURCE)), v);
    }
}
