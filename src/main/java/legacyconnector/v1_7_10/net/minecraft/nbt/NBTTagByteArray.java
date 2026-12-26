package legacyconnector.v1_7_10.net.minecraft.nbt;

import net.minecraft.nbt.ByteArrayTag;
import net.minecraft.nbt.Tag;

public class NBTTagByteArray extends NBTBase {
    public byte[] byteArray;

    /** 1.6.4 tags carried a name: a bare named tag holds the default value. */
    public NBTTagByteArray(String name) {
        this(new byte[0]);
    }

    public NBTTagByteArray(byte[] byteArray) {
        this.byteArray = byteArray == null ? new byte[0] : byteArray;
    }

    @Override
    public byte getId() {
        return 7;
    }

    @Override
    public NBTBase copy() {
        return new NBTTagByteArray(byteArray.clone());
    }

    @Override
    public Tag mcc$modern() {
        // the array itself, as in the game: a mod may go on writing into the array it handed over
        return new ByteArrayTag(byteArray);
    }

    public byte[] getByteArray() {
        return byteArray;
    }
}
