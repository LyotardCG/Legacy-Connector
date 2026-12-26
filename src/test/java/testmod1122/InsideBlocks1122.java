package testmod1122;

import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState;
import legacyconnector.v1_12_2.net.minecraft.entity.Entity;
import legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound;

/** A mod's entity that wants to know which blocks it stands in. */
public class InsideBlocks1122 extends Entity {
    public final List<IBlockState> seen = new ArrayList<>();

    public InsideBlocks1122(net.minecraft.world.entity.Entity modern) {
        super(modern);
    }

    @Override
    public void onInsideBlock(IBlockState state) {
        seen.add(state);
    }

    public void look() {
        doBlockCollisions();
    }

    @Override
    public void entityInit() {}

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {}

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {}
}
