package legacyconnector.v1_7_10.net.minecraft.nbt;

import net.minecraft.nbt.IntArrayTag;
import net.minecraft.nbt.Tag;

public class NBTTagIntArray extends NBTBase {
    public int[] intArray;

    /** 1.6.4 tags carried a name: a bare named tag holds the default value. */
    public NBTTagIntArray(String name) {
        this(new int[0]);
    }

    public NBTTagIntArray(int[] intArray) {
        this.intArray = intArray == null ? new int[0] : intArray;
    }

    @Override
    public byte getId() {
        return 11;
    }

    @Override
    public NBTBase copy() {
        return new NBTTagIntArray(intArray.clone());
    }

    @Override
    public Tag mcc$modern() {
        // the array itself, as in the game: a mod may go on writing into the array it handed over
        return new IntArrayTag(intArray);
    }

    public int[] getIntArray() {
        return intArray;
    }
}
