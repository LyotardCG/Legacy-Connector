package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/** Rows added for the gaps the offline probe of 2026-12-22 showed: what a mod's call, field read or override becomes. */
class ProbeGapRows1222Test {
    private static final String LAYER = "org/kylebeep/legacyconnector/";
    private static final String STATE = "Lnet/minecraft/world/level/block/state/BlockState;", TYPE = "Lnet/minecraft/world/entity/EntityType;",
            READER = "Lnet/minecraft/world/level/LevelReader;", POS = "Lnet/minecraft/core/BlockPos;", LIVING = "Lnet/minecraft/world/entity/LivingEntity;";

    private static ClassNode modClass(String name, String superName) {
        ClassNode node = new ClassNode();
        node.version = Opcodes.V17;
        node.access = Opcodes.ACC_PUBLIC;
        node.name = name;
        node.superName = superName;
        return node;
    }

    private static void migrate(ClassNode node, String source) {
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(node);
        Mc1201Migration.apply(node, h, Mc1201Tables.forSource(source));
    }

    private static List<String> calls(MethodNode m) {
        return Arrays.stream(m.instructions.toArray()).filter(i -> i instanceof MethodInsnNode).map(i -> (MethodInsnNode) i)
                .map(c -> c.owner + "." + c.name + c.desc).toList();
    }

    /** A block with an override of {@code name} that asks its super method. */
    private static ClassNode bed(String name, String desc) {
        ClassNode node = modClass("mod/Bed", "net/minecraft/world/level/block/Block");
        MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC, name, desc, null, null);
        int slot = 0;
        m.instructions.add(new VarInsnNode(Opcodes.ALOAD, slot++));
        for (Type t : Type.getArgumentTypes(desc)) {
            m.instructions.add(new VarInsnNode(t.getOpcode(Opcodes.ILOAD), slot));
            slot += t.getSize();
        }
        m.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, "net/minecraft/world/level/block/Block", name, desc, false));
        m.instructions.add(new InsnNode(Opcodes.ARETURN));
        m.maxStack = m.maxLocals = slot;
        node.methods.add(m);
        return node;
    }

    private static void answersNeoForge(ClassNode node, String old, String oldDesc, String helper) {
        String now = "(" + STATE + TYPE + READER + POS + "F)Ljava/util/Optional;";
        List<MethodNode> bridges = node.methods.stream().filter(m -> m.name.equals("getRespawnPosition") && m.desc.equals(now)).toList();
        assertEquals(1, bridges.size(), "one method answers NeoForge's question");
        assertTrue(calls(bridges.get(0)).stream().anyMatch(c -> c.endsWith("." + old + oldDesc)), "it asks the mod's: " + calls(bridges.get(0)));
        MethodNode own = node.methods.stream().filter(m -> m.name.equals(old) && m.desc.equals(oldDesc)).findFirst().orElseThrow();
        // a redirected super call sits inside SuperCalls' guard against asking itself again
        assertTrue(calls(own).stream().anyMatch(c -> c.startsWith(LAYER + "v1_20_1/migrate/RespawnBlocks1201." + helper + "(")), "the super call: " + calls(own));
    }

    @Test
    void aBedOfForge47AnswersTheRespawnQuestion() {
        String desc = "(" + STATE + TYPE + READER + POS + "F" + LIVING + ")Ljava/util/Optional;";
        for (String v : List.of("1.18.2", "1.20.1")) {
            ClassNode node = bed("getRespawnPosition", desc);
            migrate(node, v);
            answersNeoForge(node, "getRespawnPosition", desc, "defaultPosition");
        }
    }

    @Test
    void aBedOfForge36AnswersTheRespawnQuestion() {
        String desc = "(" + TYPE + STATE + READER + POS + "F" + LIVING + ")Ljava/util/Optional;";
        ClassNode node = bed("getBedSpawnPosition", desc);
        migrate(node, "1.16.5");
        answersNeoForge(node, "getBedSpawnPosition", desc, "defaultPosition1165");
    }

    @Test
    void aModsGroupDataReadsItsInheritedRabbitType() {
        ClassNode node = modClass("mod/PookaData", "net/minecraft/world/entity/animal/Rabbit$RabbitGroupData");
        MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC, "type", "()I", null, null);
        m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        m.instructions.add(new FieldInsnNode(Opcodes.GETFIELD, "mod/PookaData", "rabbitType", "I"));
        m.instructions.add(new InsnNode(Opcodes.IRETURN));
        m.maxStack = m.maxLocals = 1;
        node.methods.add(m);
        migrate(node, "1.16.5");
        assertEquals(List.of(LAYER + "v1_16_5/migrate/Variants1165.rabbitGroupType(Lnet/minecraft/world/entity/animal/Rabbit$RabbitGroupData;)I"), calls(m));
    }

    @Test
    void theHighlightEventKeepsItsOldAccessorsUnderBothNames() {
        for (String event : List.of("DrawHighlightEvent", "DrawSelectionEvent")) {
            assertEquals("getCamera", Forge1201Transformer.forgeMembers("1.17.1").get("net/minecraftforge/client/event/" + event + "$HighlightBlock.getInfo"), event);
        }
    }

    @Test
    void renamedGoalAndTaskClasses() {
        assertEquals(LAYER + "v1_20_1/migrate/LegacySpiderAttackGoal", Mc1201Tables.load().classes.get("net/minecraft/world/entity/monster/Spider$SpiderAttackGoal"));
        assertEquals(LAYER + "v1_19_2/migrate/RunIf1192", Mc1201Tables.forSource("1.18.2").classes.get("net/minecraft/world/entity/ai/behavior/RunIf"));
    }
}
