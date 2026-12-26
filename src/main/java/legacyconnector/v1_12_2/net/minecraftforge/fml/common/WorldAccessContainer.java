package legacyconnector.v1_12_2.net.minecraftforge.fml.common;

import java.util.Map;
import legacyconnector.v1_12_2.net.minecraft.nbt.NBTBase;
import legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound;
import legacyconnector.v1_12_2.net.minecraft.world.storage.SaveHandler;
import legacyconnector.v1_12_2.net.minecraft.world.storage.WorldInfo;

/** A coremod's mod container that keeps a compound of its own in {@code level.dat}. */
public interface WorldAccessContainer {
    NBTTagCompound getDataForWriting(SaveHandler handler, WorldInfo info);

    void readData(SaveHandler handler, WorldInfo info, Map<String, NBTBase> propertyMap, NBTTagCompound tag);
}
