package legacyconnector.v1_20_1.net.minecraftforge.common.capabilities;

import net.minecraft.core.Direction;
import net.minecraft.nbt.Tag;

/**
 * Forge 36's (1.16.5) {@code Capability.IStorage}: how a capability's value is written to and read from NBT, given to
 * {@code CapabilityManager.INSTANCE.register}. Forge 37 dropped it (values serialize themselves); kept for 1.16.5 mods (forward stage A1).
 */
public interface Capability$IStorage<T> {
    Tag writeNBT(Capability<T> capability, T instance, Direction side);

    void readNBT(Capability<T> capability, T instance, Direction side, Tag nbt);
}
