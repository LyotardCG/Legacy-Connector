package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;

/** Calls and constructors that changed between 1.18.2 and 1.21.1, in the versions that still have the old shape. */
class RemovedCallRowsTest implements Opcodes {
    private static final String NBT = "Lnet/minecraft/network/chat/Component;", SCREENS = "net/minecraft/client/gui/screens/";

    /** What a method that makes one call (a constructor on a new object, or a super call when {@code sub}) calls after the migration. */
    private static List<String> migrated(String version, int opcode, String owner, String name, String desc, boolean sub) {
        ClassNode n = new ClassNode();
        n.version = V1_8;
        n.access = ACC_PUBLIC;
        n.name = "test/Caller";
        n.superName = sub ? owner : "java/lang/Object";
        Type[] args = Type.getArgumentTypes(desc);
        StringBuilder own = new StringBuilder("(");
        boolean instance = opcode != INVOKESTATIC && !name.equals("<init>");
        if (instance) own.append('L').append(owner).append(';');
        for (Type a : args) own.append(a.getDescriptor());
        MethodNode m = new MethodNode(sub ? ACC_PUBLIC : ACC_PUBLIC | ACC_STATIC, sub ? "<init>" : "call", own.append(")V").toString(), null, null);
        int slot = 0;
        if (sub) m.instructions.add(new VarInsnNode(ALOAD, slot++));
        else if (name.equals("<init>")) {
            m.instructions.add(new TypeInsnNode(NEW, owner));
            m.instructions.add(new InsnNode(DUP));
        }
        if (instance) m.instructions.add(new VarInsnNode(ALOAD, slot++));
        for (Type a : args) {
            m.instructions.add(new VarInsnNode(a.getOpcode(ILOAD), slot));
            slot += a.getSize();
        }
        m.instructions.add(new MethodInsnNode(opcode, owner, name, desc, false));
        Type ret = Type.getReturnType(desc);
        if (!sub && (name.equals("<init>") || ret.getSort() != Type.VOID)) m.instructions.add(new InsnNode(ret.getSize() == 2 ? POP2 : POP));
        m.instructions.add(new InsnNode(RETURN));
        m.maxStack = m.maxLocals = slot + 3;
        n.methods.add(m);
        Mc1201Migration.apply(n, new Mc1201Hierarchy().add(n), Mc1201Tables.forSource(version));
        List<String> out = new ArrayList<>();
        for (AbstractInsnNode in : m.instructions)
            if (in instanceof MethodInsnNode c) out.add(c.owner.substring(c.owner.lastIndexOf('/') + 1) + "." + c.name);
        return out;
    }

    @Test
    void constructorsGetTheParametersThatWereAdded() {
        String context = "(Lnet/minecraft/client/renderer/entity/EntityRendererProvider$Context;)V";
        for (boolean sub : new boolean[] {false, true}) {
            assertEquals(List.of("BoatRenderer.<init>"), migrated("1.18.2", INVOKESPECIAL, "net/minecraft/client/renderer/entity/BoatRenderer", "<init>", context, sub));
            assertEquals(List.of("AlertScreen.<init>"), migrated("1.17.1", INVOKESPECIAL, SCREENS + "AlertScreen", "<init>", "(Ljava/lang/Runnable;" + NBT + NBT + NBT + ")V", sub));
            for (String version : new String[] {"1.16.5", "1.19.2", "1.20.1"}) {
                assertEquals(List.of("RemovedClientCalls1192.back", "BackupConfirmScreen.<init>"), migrated(version, INVOKESPECIAL, SCREENS + "BackupConfirmScreen", "<init>",
                        "(L" + SCREENS + "Screen;L" + SCREENS + "BackupConfirmScreen$Listener;" + NBT + NBT + "Z)V", sub), version);
            }
        }
        String jump = "(Lnet/minecraft/util/valueproviders/UniformInt;IIFLjava/util/function/Function;Lnet/minecraft/tags/TagKey;FLjava/util/function/Predicate;)V";
        assertEquals(List.of("RemovedCalls1192.landing", "LongJumpToPreferredBlock.<init>"),
                migrated("1.19.2", INVOKESPECIAL, "net/minecraft/world/entity/ai/behavior/LongJumpToPreferredBlock", "<init>", jump, false));
        assertEquals(List.of("RemovedCalls1192.entityDataPacket"), migrated("1.18.2", INVOKESPECIAL, "net/minecraft/network/protocol/game/ClientboundSetEntityDataPacket",
                "<init>", "(ILnet/minecraft/network/syncher/SynchedEntityData;Z)V", false));
    }

    @Test
    void removedMembersGoToTheLayer() {
        for (String version : new String[] {"1.16.5", "1.18.2", "1.20.1"}) {
            assertEquals(List.of("RemovedMembers1201.criterion"), migrated(version, INVOKESTATIC, "net/minecraft/advancements/CriteriaTriggers", "getCriterion",
                    "(Lnet/minecraft/resources/ResourceLocation;)Lnet/minecraft/advancements/CriterionTrigger;", false), version);
            assertEquals(List.of("PlayerList.setAllowCommandsForAllPlayers"),
                    migrated(version, INVOKEVIRTUAL, "net/minecraft/server/players/PlayerList", "setAllowCheatsForAllPlayers", "(Z)V", false), version);
            assertEquals(List.of("RemovedMembers1201.removeBlock"), migrated(version, INVOKEVIRTUAL, "net/minecraft/server/level/ServerPlayerGameMode", "removeBlock",
                    "(Lnet/minecraft/core/BlockPos;Z)Z", false), version);
        }
    }

    @Test
    void theDensityPeakAndSlopeTagsAreNeoForgesFilledOnes() {
        String[][] names = {{"IS_DENSE", "IS_DENSE_VEGETATION"}, {"IS_SPARSE_OVERWORLD", "IS_SPARSE_VEGETATION_OVERWORLD"}, {"IS_PEAK", "IS_MOUNTAIN_PEAK"},
                {"IS_SLOPE", "IS_MOUNTAIN_SLOPE"}};
        for (String[] name : names) {
            ClassNode n = new ClassNode();
            n.version = V1_8;
            n.access = ACC_PUBLIC;
            n.name = "test/Reader";
            n.superName = "java/lang/Object";
            MethodNode m = new MethodNode(ACC_PUBLIC | ACC_STATIC, "read", "()Ljava/lang/Object;", null, null);
            m.visitFieldInsn(GETSTATIC, "net/neoforged/neoforge/common/Tags$Biomes", name[0], "Lnet/minecraft/tags/TagKey;");
            m.visitInsn(ARETURN);
            m.visitMaxs(1, 0);
            n.methods.add(m);
            Mc1201Migration.apply(n, new Mc1201Hierarchy().add(n), Mc1201Tables.forSource("1.18.2"));
            assertEquals(name[1], ((org.objectweb.asm.tree.FieldInsnNode) m.instructions.getFirst()).name);
        }
    }
}
