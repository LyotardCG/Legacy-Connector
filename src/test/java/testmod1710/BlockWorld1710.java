package testmod1710;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import legacyconnector.v1_7_10.net.minecraft.block.Block;
import legacyconnector.v1_7_10.net.minecraft.entity.Entity;
import legacyconnector.v1_7_10.net.minecraft.init.Blocks;
import legacyconnector.v1_7_10.net.minecraft.tileentity.TileEntity;
import legacyconnector.v1_7_10.net.minecraft.util.AxisAlignedBB;
import legacyconnector.v1_7_10.net.minecraft.world.World;

/** A mod's world made of nothing but a table of blocks (stone where nothing is set), with the entities it is given. */
public class BlockWorld1710 extends World {
    public final Map<List<Integer>, Block> blocks = new HashMap<>();
    public final Map<List<Integer>, TileEntity> tiles = new HashMap<>();
    public List<Entity> entities = List.of();

    public BlockWorld1710() {
        super((net.minecraft.world.level.LevelAccessor) null);
    }

    @Override
    public Block getBlock(int x, int y, int z) {
        return blocks.getOrDefault(List.of(x, y, z), Blocks.stone);
    }

    @Override
    public boolean isAirBlock(int x, int y, int z) {
        return getBlock(x, y, z) == Blocks.air;
    }

    @Override
    public boolean setBlock(int x, int y, int z, Block block, int meta, int flags) {
        blocks.put(List.of(x, y, z), block);
        return true;
    }

    @Override
    public boolean setBlockToAir(int x, int y, int z) {
        return setBlock(x, y, z, Blocks.air, 0, 3);
    }

    @Override
    public TileEntity getTileEntity(int x, int y, int z) {
        return tiles.get(List.of(x, y, z));
    }

    @Override
    public List getEntitiesWithinAABBExcludingEntity(Entity except, AxisAlignedBB box) {
        return entities.stream().filter(e -> e != except).toList();
    }
}
