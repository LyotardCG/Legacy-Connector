package testmod1710;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import legacyconnector.v1_7_10.net.minecraft.block.Block;
import legacyconnector.v1_7_10.net.minecraft.entity.Entity;
import legacyconnector.v1_7_10.net.minecraft.init.Blocks;
import legacyconnector.v1_7_10.net.minecraft.tileentity.TileEntity;
import legacyconnector.v1_7_10.net.minecraft.util.AxisAlignedBB;
import legacyconnector.v1_7_10.net.minecraft.world.EnumSkyBlock;
import legacyconnector.v1_7_10.net.minecraft.world.World;

/** A 1.7.10 world of a few blocks held in maps, for block code (made without a constructor: call {@link #reset} first). */
public class GridWorld1710 extends World {
    private Map<List<Integer>, Block> blocks;
    private Map<List<Integer>, Integer> metas;
    private Map<List<Integer>, TileEntity> tiles;
    public List<String> log;
    public boolean powered;
    public int blockLight;

    protected GridWorld1710() {
        super((net.minecraft.world.level.LevelAccessor) null);
    }

    public GridWorld1710 reset() {
        blocks = new HashMap<>();
        metas = new HashMap<>();
        tiles = new HashMap<>();
        log = new ArrayList<>();
        return this;
    }

    @Override public Block getBlock(int x, int y, int z) { return blocks.getOrDefault(List.of(x, y, z), Blocks.air); }
    @Override public int getBlockMetadata(int x, int y, int z) { return metas.getOrDefault(List.of(x, y, z), 0); }
    @Override public TileEntity getTileEntity(int x, int y, int z) { return tiles.get(List.of(x, y, z)); }
    @Override public boolean setBlock(int x, int y, int z, Block block) { return setBlock(x, y, z, block, 0, 3); }
    @Override public boolean setBlockToAir(int x, int y, int z) { return setBlock(x, y, z, Blocks.air, 0, 3); }

    @Override public boolean setBlock(int x, int y, int z, Block block, int meta, int flags) {
        var at = List.of(x, y, z);
        blocks.put(at, block);
        metas.put(at, meta);
        tiles.remove(at);
        return true;
    }

    @Override public boolean setBlockMetadataWithNotify(int x, int y, int z, int meta, int flags) {
        metas.put(List.of(x, y, z), meta);
        log.add("meta " + meta + " " + flags);
        return true;
    }

    @Override public void setTileEntity(int x, int y, int z, TileEntity te) {
        te.xCoord = x;
        te.yCoord = y;
        te.zCoord = z;
        te.setWorldObj(this);
        tiles.put(List.of(x, y, z), te);
    }

    @Override public boolean getIndirectPowerOutput(int x, int y, int z, int side) { return powered; }
    @Override public boolean isBlockIndirectlyGettingPowered(int x, int y, int z) { return powered; }
    @Override public void addBlockEvent(int x, int y, int z, Block block, int id, int param) { log.add("event " + id + " " + param); }
    public boolean raining;
    public boolean day;
    public boolean storm;
    @Override public boolean isDaytime() { return day; }
    @Override public boolean isRaining() { return storm; }
    @Override public legacyconnector.v1_7_10.net.minecraft.world.biome.BiomeGenBase getBiomeGenForCoords(int x, int z) {
        return legacyconnector.v1_7_10.net.minecraft.world.biome.BiomeGenBase.plains;
    }
    public long time;
    /** The columns from this x on are roofed. */
    public int roofedFrom = Integer.MAX_VALUE;
    @Override public long getTotalWorldTime() { return time; }
    @Override public boolean canBlockSeeTheSky(int x, int y, int z) { return x < roofedFrom; }
    @Override public void spawnParticle(String name, double x, double y, double z, double vx, double vy, double vz) {
        log.add(String.format(java.util.Locale.ROOT, "%s %.2f %.2f %.2f", name, x, y, z));
    }
    @Override public void playSound(double x, double y, double z, String name, float volume, float pitch, boolean delay) { log.add(name); }
    @Override public boolean isSideSolid(int x, int y, int z, legacyconnector.v1_7_10.net.minecraftforge.common.util.ForgeDirection side, boolean other) {
        return getBlock(x, y, z).isSideSolid(this, x, y, z, side);
    }
    @Override public boolean checkNoEntityCollision(AxisAlignedBB box, Entity except) { return true; }
    @Override public boolean canLightningStrikeAt(int x, int y, int z) { return raining; }
    @Override public void playSoundEffect(double x, double y, double z, String name, float volume, float pitch) { log.add(name + " " + volume); }
    @Override public void notifyBlocksOfNeighborChange(int x, int y, int z, Block block) { }
    @Override public int mcc$buildBottom() { return -64; }
    @Override public int getHeight() { return 320; }
    @Override public int getSavedLightValue(EnumSkyBlock type, int x, int y, int z) { return blockLight; }
    @Override public List getEntitiesWithinAABBExcludingEntity(Entity except, AxisAlignedBB box) { return List.of(); }
    @Override public List getEntitiesWithinAABB(Class type, AxisAlignedBB box) { return List.of(); }
}
