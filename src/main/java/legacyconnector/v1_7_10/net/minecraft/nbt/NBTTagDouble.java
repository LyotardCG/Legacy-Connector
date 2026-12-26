package legacyconnector.v1_7_10.net.minecraft.nbt;

import net.minecraft.nbt.DoubleTag;
import net.minecraft.nbt.Tag;

public class NBTTagDouble extends NBTBase.NBTPrimitive {
    private final double data;

    /** 1.6.4 tags carried a name: a bare named tag holds the default value. */
    public NBTTagDouble(String name) {
        this(0D);
    }

    public NBTTagDouble(double data) {
        this.data = data;
    }

    @Override
    public byte getId() {
        return 6;
    }

    @Override
    public NBTBase copy() {
        return new NBTTagDouble(data);
    }

    @Override
    public Tag mcc$modern() {
        return DoubleTag.valueOf(data);
    }

    @Override
    public long getLong() {
        return (long) Math.floor(data);
    }

    @Override
    public int getInt() {
        return legacyconnector.v1_7_10.net.minecraft.util.MathHelper.floor_double(data);
    }

    @Override
    public short getShort() {
        return (short) (legacyconnector.v1_7_10.net.minecraft.util.MathHelper.floor_double(data) & 65535);
    }

    @Override
    public byte getByte() {
        return (byte) (legacyconnector.v1_7_10.net.minecraft.util.MathHelper.floor_double(data) & 255);
    }

    @Override
    public double getDouble() {
        return (double) data;
    }

    @Override
    public float getFloat() {
        return (float) data;
    }
}
