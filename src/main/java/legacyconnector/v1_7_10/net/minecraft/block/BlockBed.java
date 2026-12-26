package legacyconnector.v1_7_10.net.minecraft.block;

import java.util.Random;
import legacyconnector.v1_7_10.net.minecraft.world.biome.BiomeGenBase;
import legacyconnector.v1_7_10.net.minecraft.util.ChatComponentTranslation;
import legacyconnector.v1_7_10.net.minecraft.init.Items;
import legacyconnector.v1_7_10.net.minecraft.item.Item;
import legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_7_10.net.minecraft.util.ChunkCoordinates;
import legacyconnector.v1_7_10.net.minecraft.world.World;

/**
 * The bed: metadata bits 0-1 are the facing, bit 2 occupied, bit 3 the head half. The game's own bed is the modern one (its view here
 * passes everything on); a mod's bed class gets 1.7.10's rules: sleeping on a click, two halves that go together, one item for both.
 */
public class BlockBed extends BlockDirectional {
    /** x/z offset from the foot to the head for each facing. */
    public static final int[][] bedDirections = {{0, 1}, {-1, 0}, {0, -1}, {1, 0}};

    public BlockBed(org.kylebeep.legacyconnector.v1_7_10.bridge.VanillaInfo info) {
        super(info);
    }

    public BlockBed() {
        super(legacyconnector.v1_7_10.net.minecraft.block.material.Material.cloth);
        setBlockBounds(0.0F, 0.0F, 0.0F, 1.0F, 0.5625F, 1.0F);
    }

    public static boolean isBlockHeadOfBed(int meta) {
        return (meta & 8) != 0;
    }

    public static boolean isBedOccupied(int meta) {
        return (meta & 4) != 0;
    }

    public static void setBedOccupied(World world, int x, int y, int z, boolean occupied) {
        int meta = world.getBlockMetadata(x, y, z);
        meta = occupied ? meta | 4 : meta & ~4;
        world.setBlockMetadataWithNotify(x, y, z, meta, 4);
    }

    /** A free spot next to the bed to stand on after waking ({@code skip} skips that many free spots), or null. */
    public static ChunkCoordinates getSafeExitLocation(World world, int x, int y, int z, int skip) {
        int facing = BlockDirectional.getDirection(world.getBlockMetadata(x, y, z));
        for (int half = 0; half <= 1; ++half) {
            int minX = x - bedDirections[facing][0] * half - 1;
            int minZ = z - bedDirections[facing][1] * half - 1;
            for (int px = minX; px <= minX + 2; ++px) {
                for (int pz = minZ; pz <= minZ + 2; ++pz) {
                    if (World.doesBlockHaveSolidTopSurface(world, px, y - 1, pz) && !world.getBlock(px, y, pz).getMaterial().isOpaque()
                            && !world.getBlock(px, y + 1, pz).getMaterial().isOpaque()) {
                        if (skip <= 0) return new ChunkCoordinates(px, y, pz);
                        --skip;
                    }
                }
            }
        }
        return null;
    }

    @Override
    public boolean renderAsNormalBlock() {
        return false;
    }

    @Override
    public boolean isOpaqueCube() {
        return false;
    }

    @Override
    public int getRenderType() {
        return 14;
    }

    @Override
    public void setBlockBoundsBasedOnState(legacyconnector.v1_7_10.net.minecraft.world.IBlockAccess world, int x, int y, int z) {
        setBlockBounds(0.0F, 0.0F, 0.0F, 1.0F, 0.5625F, 1.0F);
    }

    @Override
    public int getMobilityFlag() {
        return 1;
    }

    /** Forge: a bed of this class counts as a bed. */
    @Override
    public boolean isBed(legacyconnector.v1_7_10.net.minecraft.world.IBlockAccess world, int x, int y, int z,
            legacyconnector.v1_7_10.net.minecraft.entity.EntityLivingBase player) {
        return true;
    }

    /** Goes to sleep; where nobody respawns (or in the hell biome) the bed blows up. */
    @Override
    public boolean onBlockActivated(World world, int x, int y, int z, EntityPlayer player, int side, float hitX, float hitY, float hitZ) {
        if (mcc$vanilla != null) return super.onBlockActivated(world, x, y, z, player, side, hitX, hitY, hitZ);
        if (world.isRemote) return true;
        int meta = world.getBlockMetadata(x, y, z);
        if (!isBlockHeadOfBed(meta)) {
            int facing = getDirection(meta);
            x += bedDirections[facing][0];
            z += bedDirections[facing][1];
            if (world.getBlock(x, y, z) != this) return true;
            meta = world.getBlockMetadata(x, y, z);
        }
        if (!World.mcc$get$provider(world).canRespawnHere() || world.getBiomeGenForCoords(x, z) == BiomeGenBase.hell) {
            // 1.7.10 worked out the middle of the two halves here and then blew up the last one it looked at
            world.setBlockToAir(x, y, z);
            int facing = getDirection(meta);
            x += bedDirections[facing][0];
            z += bedDirections[facing][1];
            if (world.getBlock(x, y, z) == this) world.setBlockToAir(x, y, z);
            world.newExplosion(null, x + 0.5F, y + 0.5F, z + 0.5F, 5.0F, true, true);
            return true;
        }
        if (isBedOccupied(meta)) {
            EntityPlayer sleeper = null;
            for (Object o : World.mcc$get$playerEntities(world)) {
                EntityPlayer other = (EntityPlayer) o;
                if (!other.isPlayerSleeping()) continue;
                ChunkCoordinates bed = EntityPlayer.mcc$get$playerLocation(other);
                if (bed != null && bed.posX == x && bed.posY == y && bed.posZ == z) sleeper = other;
            }
            if (sleeper != null) {
                player.addChatComponentMessage(new ChatComponentTranslation("tile.bed.occupied"));
                return true;
            }
            setBedOccupied(world, x, y, z, false);
        }
        EntityPlayer.EnumStatus status = player.sleepInBedAt(x, y, z);
        if (status == EntityPlayer.EnumStatus.OK) {
            setBedOccupied(world, x, y, z, true);
            return true;
        }
        if (status == EntityPlayer.EnumStatus.NOT_POSSIBLE_NOW) player.addChatComponentMessage(new ChatComponentTranslation("tile.bed.noSleep"));
        else if (status == EntityPlayer.EnumStatus.NOT_SAFE) player.addChatComponentMessage(new ChatComponentTranslation("tile.bed.notSafe"));
        return true;
    }

    /** Half a bed alone goes; the foot leaves the item. */
    @Override
    public void onNeighborBlockChange(World world, int x, int y, int z, Block neighbor) {
        if (mcc$vanilla != null) {
            super.onNeighborBlockChange(world, x, y, z, neighbor);
            return;
        }
        int meta = world.getBlockMetadata(x, y, z);
        int facing = getDirection(meta);
        if (isBlockHeadOfBed(meta)) {
            if (world.getBlock(x - bedDirections[facing][0], y, z - bedDirections[facing][1]) != this) world.setBlockToAir(x, y, z);
        } else if (world.getBlock(x + bedDirections[facing][0], y, z + bedDirections[facing][1]) != this) {
            world.setBlockToAir(x, y, z);
            if (!world.isRemote) dropBlockAsItem(world, x, y, z, meta, 0);
        }
    }

    @Override
    public Item getItemDropped(int meta, Random random, int fortune) {
        if (mcc$vanilla != null) return super.getItemDropped(meta, random, fortune);
        return isBlockHeadOfBed(meta) ? null : Items.bed;
    }

    @Override
    public void dropBlockAsItemWithChance(World world, int x, int y, int z, int meta, float chance, int fortune) {
        if (mcc$vanilla != null) super.dropBlockAsItemWithChance(world, x, y, z, meta, chance, fortune);
        else if (!isBlockHeadOfBed(meta)) super.dropBlockAsItemWithChance(world, x, y, z, meta, chance, 0);
    }

    /** In creative mode the head takes the foot with it, which would drop the item otherwise. */
    @Override
    public void onBlockHarvested(World world, int x, int y, int z, int meta, EntityPlayer player) {
        if (mcc$vanilla != null) {
            super.onBlockHarvested(world, x, y, z, meta, player);
            return;
        }
        if (!legacyconnector.v1_7_10.net.minecraft.entity.player.PlayerCapabilities.mcc$get$isCreativeMode(player.capabilities) || !isBlockHeadOfBed(meta)) return;
        int facing = getDirection(meta);
        x -= bedDirections[facing][0];
        z -= bedDirections[facing][1];
        if (world.getBlock(x, y, z) == this) world.setBlockToAir(x, y, z);
    }
}
