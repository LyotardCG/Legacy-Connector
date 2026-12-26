package legacyconnector.v1_12_2.net.minecraft.world.storage;

/** Saved data that lives in memory only (the client's worlds): nothing is read from or written to files. */
public class SaveDataMemoryStorage extends MapStorage {
    public SaveDataMemoryStorage() {
        super((ISaveHandler) null);
    }

    /** A storage without files hands out no numbers. */
    @Override
    public synchronized int getUniqueDataId(String key) {
        return 0;
    }
}
