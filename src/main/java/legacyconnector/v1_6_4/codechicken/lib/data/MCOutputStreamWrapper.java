package legacyconnector.v1_6_4.codechicken.lib.data;

import java.io.DataOutputStream;
import legacyconnector.v1_7_10.codechicken.lib.data.MCDataOutputWrapper;
import legacyconnector.v1_7_10.codechicken.lib.vec.BlockCoord;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import legacyconnector.v1_7_10.net.minecraft.nbt.NBTTagCompound;
import legacyconnector.v1_7_10.net.minecraftforge.fluids.FluidStack;

/** The 1.6.4 library's name of {@link MCDataOutputWrapper}. */
public class MCOutputStreamWrapper extends MCDataOutputWrapper {
    public DataOutputStream dataout;

    public MCOutputStreamWrapper(DataOutputStream out) {
        super(out);
        dataout = out;
    }

    @Override
    public MCOutputStreamWrapper writeBoolean(boolean b) {
        super.writeBoolean(b);
        return this;
    }

    @Override
    public MCOutputStreamWrapper writeByte(int b) {
        super.writeByte(b);
        return this;
    }

    @Override
    public MCOutputStreamWrapper writeShort(int s) {
        super.writeShort(s);
        return this;
    }

    @Override
    public MCOutputStreamWrapper writeInt(int i) {
        super.writeInt(i);
        return this;
    }

    @Override
    public MCOutputStreamWrapper writeFloat(float f) {
        super.writeFloat(f);
        return this;
    }

    @Override
    public MCOutputStreamWrapper writeDouble(double d) {
        super.writeDouble(d);
        return this;
    }

    @Override
    public MCOutputStreamWrapper writeLong(long l) {
        super.writeLong(l);
        return this;
    }

    @Override
    public MCOutputStreamWrapper writeChar(char c) {
        super.writeChar(c);
        return this;
    }

    @Override
    public MCOutputStreamWrapper writeByteArray(byte[] array) {
        super.writeByteArray(array);
        return this;
    }

    @Override
    public MCOutputStreamWrapper writeCoord(int x, int y, int z) {
        super.writeCoord(x, y, z);
        return this;
    }

    @Override
    public MCOutputStreamWrapper writeCoord(BlockCoord coord) {
        super.writeCoord(coord);
        return this;
    }

    @Override
    public MCOutputStreamWrapper writeString(String s) {
        super.writeString(s);
        return this;
    }

    @Override
    public MCOutputStreamWrapper writeItemStack(ItemStack stack) {
        super.writeItemStack(stack);
        return this;
    }

    @Override
    public MCOutputStreamWrapper writeItemStack(ItemStack stack, boolean large) {
        super.writeItemStack(stack, large);
        return this;
    }

    @Override
    public MCOutputStreamWrapper writeNBTTagCompound(NBTTagCompound tag) {
        super.writeNBTTagCompound(tag);
        return this;
    }

    @Override
    public MCOutputStreamWrapper writeFluidStack(FluidStack fluid) {
        super.writeFluidStack(fluid);
        return this;
    }
}
