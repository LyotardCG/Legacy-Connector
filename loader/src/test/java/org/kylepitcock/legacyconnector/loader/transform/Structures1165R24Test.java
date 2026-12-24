package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/** Survey r24 structure gaps (stage A1 rows through the whole 1.16.5 chain): a template piece's super.postProcess, createChest's loot table. */
class Structures1165R24Test {
    private static final Mc1201Tables CHAIN = Mc1201Tables.loadChain(ForwardStage.chainFrom("1.16.5"));
    private static final String TEMPLATE = "org/kylepitcock/legacyconnector/v1_16_5/world/TemplateStructurePiece1165";
    private static final String PIECE = "net/minecraft/world/level/levelgen/structure/StructurePiece";
    private static final String POST = "(Lnet/minecraft/world/level/WorldGenLevel;Lnet/minecraft/world/level/StructureManager;"
            + "Lnet/minecraft/world/level/chunk/ChunkGenerator;Ljava/util/Random;Lnet/minecraft/world/level/levelgen/structure/BoundingBox;"
            + "Lnet/minecraft/world/level/ChunkPos;Lnet/minecraft/core/BlockPos;)Z";

    /** A method of {@code owner} that passes its arguments to one call and returns the call's answer. */
    private static MethodNode passing(String name, String desc, int opcode, String owner, String callName, String callDesc) {
        MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC, name, desc, null, null);
        m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        int slot = 1;
        for (Type t : Type.getArgumentTypes(callDesc)) {
            m.instructions.add(new VarInsnNode(t.getOpcode(Opcodes.ILOAD), slot));
            slot += t.getSize();
        }
        m.instructions.add(new MethodInsnNode(opcode, owner, callName, callDesc, false));
        m.instructions.add(new InsnNode(Type.getReturnType(desc).getOpcode(Opcodes.IRETURN)));
        m.maxStack = slot;
        m.maxLocals = slot;
        return m;
    }

    private static List<MethodInsnNode> calls(MethodNode m) {
        return Arrays.stream(m.instructions.toArray()).filter(i -> i instanceof MethodInsnNode).map(i -> (MethodInsnNode) i).toList();
    }

    private static void migrate(ClassNode node) {
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(node);
        Mc1201Migration.apply(node, h, CHAIN);
    }

    private static ClassNode piece(String superName) {
        ClassNode node = new ClassNode();
        node.version = Opcodes.V17;
        node.access = Opcodes.ACC_PUBLIC;
        node.name = "mod/ShrinePiece";
        node.superName = superName;
        return node;
    }

    @Test
    void aTemplatePiecesSuperPostProcessRunsTheStandInsPlacement() {
        ClassNode node = piece(TEMPLATE);
        MethodNode post = passing("postProcess", POST, Opcodes.INVOKESPECIAL, TEMPLATE, "postProcess", POST);
        node.methods.add(post);
        migrate(node);
        MethodInsnNode call = calls(post).stream().filter(c -> c.owner.equals(TEMPLATE)).findFirst().orElse(null);
        assertNotNull(call, calls(post).stream().map(c -> c.owner + "." + c.name + c.desc).toList().toString());
        assertEquals(Opcodes.INVOKESTATIC, call.getOpcode());
        assertEquals("superPostProcess", call.name);
        assertEquals("(L" + TEMPLATE + ";" + POST.substring(1), call.desc);
    }

    @Test
    void createChestGetsTheLootTableKey() {
        ClassNode node = piece(PIECE);
        String old = "(Lnet/minecraft/world/level/ServerLevelAccessor;Lnet/minecraft/world/level/levelgen/structure/BoundingBox;Ljava/util/Random;"
                + "Lnet/minecraft/core/BlockPos;Lnet/minecraft/resources/ResourceLocation;Lnet/minecraft/world/level/block/state/BlockState;)Z";
        MethodNode m = passing("chest", old, Opcodes.INVOKEVIRTUAL, PIECE, "createChest", old);
        node.methods.add(m);
        migrate(node);
        List<String> made = calls(m).stream().map(c -> c.owner + "." + c.name).toList();
        // the Random and the loot table id are converted (1.21.1 takes a RandomSource and a ResourceKey), in one row: a later stage never sees it
        assertEquals("org/kylepitcock/legacyconnector/v1_18_2/migrate/Random1182.source", made.get(0), made.toString());
        assertEquals("org/kylepitcock/legacyconnector/v1_20_1/migrate/Round5Compat.lootKey", made.get(1), made.toString());
        // no call of the ResourceLocation form is left
        assertEquals(List.of(), calls(m).stream().filter(c -> c.desc.contains("ResourceLocation;Lnet/minecraft/world/level/block/state/BlockState;)Z")).toList());
    }
}
