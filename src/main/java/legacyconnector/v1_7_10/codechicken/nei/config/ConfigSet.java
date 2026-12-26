package legacyconnector.v1_7_10.codechicken.nei.config;

import java.io.File;
import legacyconnector.v1_7_10.codechicken.lib.config.ConfigTagParent;
import legacyconnector.v1_7_10.codechicken.nei.NEIServerUtils;
import legacyconnector.v1_7_10.net.minecraft.nbt.NBTTagCompound;

/** One set of NEI's settings: a config file and an NBT file beside it. */
public class ConfigSet {
    /** Null: the set is only kept in memory. */
    private final File nbtFile;
    public NBTTagCompound nbt;
    public ConfigTagParent config;

    public ConfigSet(File nbtFile, ConfigTagParent config) {
        this.nbtFile = nbtFile;
        this.config = config;
        loadNBT();
    }

    /** Reads the NBT file; a missing, empty or unreadable one is an empty tag. (NEI made the empty file at once, here it appears when saved.) */
    public void loadNBT() {
        nbt = new NBTTagCompound();
        try {
            if (nbtFile != null && nbtFile.length() > 0L) nbt = NEIServerUtils.readNBT(nbtFile);
        } catch (Exception e) {
            org.apache.logging.log4j.LogManager.getLogger("NotEnoughItems").error("Could not read {}", nbtFile.getName(), e);
        }
    }

    public void saveNBT() {
        if (nbtFile == null) return;
        try {
            nbtFile.getAbsoluteFile().getParentFile().mkdirs();
            NEIServerUtils.writeNBT(nbt, nbtFile);
        } catch (Exception e) {
            org.apache.logging.log4j.LogManager.getLogger("NotEnoughItems").error("Could not write {}", nbtFile.getName(), e);
        }
    }
}
