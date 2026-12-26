package org.kylebeep.legacyconnector.v1_16_5.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InvokeDynamicInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * A chunk's unload and the {@code setRemoved} of a mod of 1.13.2 to 1.16.5: Forge told its block entities only {@code onChunkUnloaded}, so what the mod
 * does when its block is gone (wires taken down, items dropped) must not run.
 */
class ChunkUnload1165Test {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    private static final class Connector extends ChestBlockEntity {
        int unloaded;
        int taken;

        Connector() {
            super(BlockPos.ZERO, Blocks.CHEST.defaultBlockState());
        }

        @Override
        public void onChunkUnloaded() {
            unloaded++;
        }

        @Override
        public void setRemoved() {
            super.setRemoved();
            taken++;
        }
    }

    @Test
    void aModUpTo1165IsOnlyMarkedAsRemoved() {
        Connector be = new Connector();
        BlockEntity1165.leaveWithChunk(be, BlockEntity::setRemoved, true);
        assertEquals(0, be.taken, "the mod's own setRemoved");
        assertTrue(be.isRemoved(), "the game stops ticking it and drops its capabilities");
    }

    /** 1.13.2 is one of them, though its ticks asked no type ({@code askedOnTick}). */
    @Test
    void theVersionsWhoseChunksOnlyToldTheUnload() {
        for (String v : List.of("1.13.2", "1.14.4", "1.15.2", "1.16.5")) assertTrue(BlockEntity1165.upTo1165(v), v);
        for (String v : List.of("1.17.1", "1.18.2", "1.19.2", "1.20.1", "")) assertEquals(false, BlockEntity1165.upTo1165(v), v);
        assertEquals(false, BlockEntity1165.upTo1165(null));
    }

    @Test
    void everyOtherBlockEntityIsRemovedAsTheGameDoes() {
        Connector be = new Connector();
        BlockEntity1165.leaveWithChunk(be, BlockEntity::setRemoved, false);
        assertEquals(1, be.taken);
        assertTrue(be.isRemoved());

        Connector noLegacyJar = new Connector();
        BlockEntity1165.leaveWithChunk(noLegacyJar, BlockEntity::setRemoved);
        assertEquals(1, noLegacyJar.taken, "a class of no translated jar");
    }

    /** 1.16's {@code blockEntitiesToUnload}: an add tells the block entity once that its chunk unloads. */
    @Test
    void theUnloadQueueTellsABlockEntityOnce() {
        Connector be = new Connector();
        assertTrue(Level1165.blockEntitiesToUnload(null).add(be));
        assertTrue(be.isRemoved());
        assertEquals(false, Level1165.blockEntitiesToUnload(null).add(be));
        assertEquals(1, be.unloaded);
    }

    /** The two places LevelChunkUnload1165Mixin wraps; both are optional there, so a changed game must fail here. */
    @Test
    void theGamesUnloadIsShapedAsTheMixinExpects() throws Exception {
        ClassNode chunk = new ClassNode();
        try (InputStream in = BlockEntity.class.getResourceAsStream("/net/minecraft/world/level/chunk/LevelChunk.class")) {
            new ClassReader(in).accept(chunk, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
        }
        List<String> walks = new ArrayList<>();
        String reference = null;
        for (AbstractInsnNode n : method(chunk, "clearAllBlockEntities").instructions) {
            if (n instanceof InvokeDynamicInsnNode d) reference = d.bsmArgs[1].toString();
            if (n instanceof MethodInsnNode m && m.owner.equals("java/util/Collection") && m.name.equals("forEach")) walks.add(reference);
        }
        assertTrue(walks.size() >= 2, walks.toString());
        assertTrue(walks.get(0).contains("onChunkUnloaded"), walks.get(0));
        assertTrue(walks.get(1).contains("BlockEntity.setRemoved"), walks.get(1));

        int cleared = 0;
        for (AbstractInsnNode n : method(chunk, "replaceWithPacketData").instructions) {
            if (n instanceof MethodInsnNode m && m.name.equals("clearAllBlockEntities")
                    && m.owner.equals("net/minecraft/world/level/chunk/LevelChunk")) cleared++;
        }
        assertEquals(1, cleared, "a chunk overwritten by a sent one clears its block entities the same way");
    }

    private static MethodNode method(ClassNode c, String name) {
        return c.methods.stream().filter(m -> m.name.equals(name)).findFirst().orElseThrow();
    }
}
