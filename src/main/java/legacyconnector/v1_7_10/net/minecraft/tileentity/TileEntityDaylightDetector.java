package legacyconnector.v1_7_10.net.minecraft.tileentity;

import legacyconnector.v1_7_10.net.minecraft.block.BlockDaylightDetector;

/** The daylight sensor's tile entity: asks its block for a new signal every 20 ticks. On the game's own sensor the block does nothing, the modern one runs. */
public class TileEntityDaylightDetector extends TileEntity {
    @Override
    public void updateEntity() {
        if (worldObj == null || worldObj.isRemote || worldObj.getTotalWorldTime() % 20L != 0L) return;
        blockType = getBlockType();
        if (blockType instanceof BlockDaylightDetector sensor) sensor.func_149957_e(worldObj, xCoord, yCoord, zCoord);
    }
}
