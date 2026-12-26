package org.kylebeep.legacyconnector.v1_7_10.adapter;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.v1_7_10.net.minecraft.block.Block;
import legacyconnector.v1_7_10.net.minecraft.block.material.Material;
import legacyconnector.v1_7_10.net.minecraft.tileentity.TileEntity;
import legacyconnector.v1_7_10.net.minecraft.world.World;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** A 1.4.7 tile entity stays when the metadata changes within its kind (a track that turns, #323) and goes when it changes to another kind (a table that becomes a research table, #721). */
class TileKindOfMeta1710Test {
    @BeforeAll static void start() {
        net.neoforged.fml.loading.LoadingModList.of(java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    private static final class Table extends TileEntity {}

    private static final class Research extends TileEntity {}

    /** Metadata 0 to 5: a table; 6 to 9: a research table; above: nothing. */
    private static final class Tables extends Block {
        Tables() {
            super(Material.wood);
        }

        @Override public boolean hasTileEntity(int metadata) {
            return metadata < 10;
        }

        @Override public TileEntity createTileEntity(World world, int metadata) {
            return metadata < 6 ? new Table() : new Research();
        }
    }

    @Test void onlyAnotherKindReplacesTheTile() {
        var tables = new Tables();
        assertTrue(LegacyBlockEntity.sameKind(new Table(), tables, null, 3));
        assertFalse(LegacyBlockEntity.sameKind(new Table(), tables, null, 7));
        assertTrue(LegacyBlockEntity.sameKind(new Research(), tables, null, 8));
        assertFalse(LegacyBlockEntity.sameKind(new Research(), tables, null, 12));
    }
}
