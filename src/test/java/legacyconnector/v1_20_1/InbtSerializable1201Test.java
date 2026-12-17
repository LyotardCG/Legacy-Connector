package legacyconnector.v1_20_1;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.nbt.IntTag;
import net.minecraft.nbt.Tag;
import org.junit.jupiter.api.Test;

/**
 * A 1.20.1 mod class that extends a NeoForge storage class (item handler, energy storage) and implements a mod interface extending Forge's
 * {@code INBTSerializable}: the old no-argument methods (what the mod calls through its interface) come from the inherited new ones.
 */
class InbtSerializable1201Test {
    interface ModStorage extends legacyconnector.v1_20_1.net.minecraftforge.common.util.INBTSerializable<Tag> {}

    static final class Storage extends net.neoforged.neoforge.energy.EnergyStorage implements ModStorage {
        Storage() {
            super(1000, 1000, 1000, 250);
        }
    }

    @Test
    void oldMethodsReachInheritedNewOnes() {
        ModStorage storage = new Storage();
        assertEquals(IntTag.valueOf(250), storage.serializeNBT());
        storage.deserializeNBT(IntTag.valueOf(600));
        assertEquals(600, ((Storage) storage).getEnergyStored());
    }
}
