package org.kylebeep.legacyconnector.v1_12_2.adapter;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import legacyconnector.v1_12_2.net.minecraft.block.Block;
import legacyconnector.v1_12_2.net.minecraft.block.BlockFence;
import legacyconnector.v1_12_2.net.minecraft.block.BlockWall;
import legacyconnector.v1_12_2.net.minecraft.block.material.MapColor;
import legacyconnector.v1_12_2.net.minecraft.block.material.Material;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.state.BlockBehaviour;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.core.BeyondCell;

/**
 * Movement asks a block in a cell beside the entity's box only when the block counts as larger than its cell. A mod's fence or wall is 1.5 high, but
 * only in a world: without this a player who jumped against it got in above one block and sank to the ground.
 */
class CollideBeyondCell1122Test {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), java.util.Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
        blockWasFrozen = frozen(BuiltInRegistries.BLOCK);
        itemWasFrozen = frozen(BuiltInRegistries.ITEM);
        effectWasFrozen = frozen(BuiltInRegistries.MOB_EFFECT);
        entityWasFrozen = frozen(BuiltInRegistries.ENTITY_TYPE);
        if (BuiltInRegistries.BLOCK instanceof net.minecraft.core.MappedRegistry<?> r) r.unfreeze();
        if (BuiltInRegistries.ITEM instanceof net.minecraft.core.MappedRegistry<?> r) r.unfreeze();
        if (BuiltInRegistries.MOB_EFFECT instanceof net.minecraft.core.MappedRegistry<?> r) r.unfreeze();
        if (BuiltInRegistries.ENTITY_TYPE instanceof net.minecraft.core.MappedRegistry<?> r) r.unfreeze();
    }

    private static boolean blockWasFrozen;
    private static boolean itemWasFrozen;
    private static boolean effectWasFrozen;
    private static boolean entityWasFrozen;

    /** A frozen MappedRegistry has no map of unregistered intrusive holders (freeze() drops it, unfreeze() makes a new one). */
    private static boolean frozen(net.minecraft.core.Registry<?> registry) {
        return registry instanceof net.minecraft.core.MappedRegistry<?> r && r.unregisteredIntrusiveHolders == null;
    }

    /**
     * As RegistryOverride1122Test: leave the registries as this class found them.
     */
    @org.junit.jupiter.api.AfterAll
    static void freezeAgain() {
        restore(BuiltInRegistries.BLOCK, blockWasFrozen);
        restore(BuiltInRegistries.ITEM, itemWasFrozen);
        restore(BuiltInRegistries.MOB_EFFECT, effectWasFrozen);
        restore(BuiltInRegistries.ENTITY_TYPE, entityWasFrozen);
    }

    private static void restore(net.minecraft.core.Registry<?> registry, boolean wasFrozen) {
        if (!wasFrozen || !(registry instanceof net.minecraft.core.MappedRegistry<?> r)) return;
        if (r.unregisteredIntrusiveHolders != null) r.unregisteredIntrusiveHolders.clear();
        r.freeze();
    }

    static class ModFence extends BlockFence {
        ModFence() {
            super(Material.WOOD, MapColor.WOOD);
        }
    }

    static class ModWall extends BlockWall {
        ModWall() {
            super(new Block(Material.ROCK));
        }
    }

    private static boolean asked(Block legacy) {
        BeyondCell host = new Legacy1122PlainBlock(legacy, BlockBehaviour.Properties.of());
        return host.mayCollideBeyondCell();
    }

    @Test
    void fencesAndWallsReachOutOfTheirCell() {
        assertEquals(true, asked(new ModFence()));
        assertEquals(true, asked(new ModWall()));
        assertEquals(false, asked(new Block(Material.ROCK)), "a plain cube keeps the game's cached answer");
    }
}
