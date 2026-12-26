package example.tiles;

import legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState;
import legacyconnector.v1_12_2.net.minecraft.tileentity.TileEntity;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.world.World;

/** Tile entities as a mod has them: outside the layer's packages, whose classes count as the game's own. */
public final class KindTiles {
    private KindTiles() {
    }

    public static class Table extends TileEntity {
    }

    public static final class Research extends TileEntity {
    }

    /** One that wants to stay whatever the state. */
    public static final class Kept extends TileEntity {
        @Override
        public boolean shouldRefresh(World world, BlockPos pos, IBlockState old, IBlockState now) {
            return old.getBlock() != now.getBlock();
        }
    }
}
