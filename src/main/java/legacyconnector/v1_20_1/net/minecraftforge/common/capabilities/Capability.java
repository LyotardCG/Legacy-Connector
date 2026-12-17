package legacyconnector.v1_20_1.net.minecraftforge.common.capabilities;

import legacyconnector.v1_20_1.net.minecraftforge.common.util.LazyOptional;
import org.kylepitcock.legacyconnector.forge.compat.capabilities.BlockCapability;
import net.minecraftforge.capabilities.EntityCapability;
import org.kylepitcock.legacyconnector.forge.compat.capabilities.ItemCapability;

/**
 * Forge 1.20.1's capability key. NeoForge 1.21.1 has one key class per target kind ({@code BlockCapability}, {@code EntityCapability},
 * {@code ItemCapability}); a Forge capability that NeoForge also knows (item handler, fluid handler, energy) carries its NeoForge counterparts, any
 * other (a mod's own, from {@code CapabilityManager.get}) is a plain name that only the mods exchange among themselves.
 */
public final class Capability<T> {
    private final String name;
    /** The NeoForge keys for the same interface, or null. */
    public final BlockCapability<T, ?> mcc$block;
    public final EntityCapability<T, ?> mcc$entity;
    public final ItemCapability<T, ?> mcc$item;

    public Capability(String name) {
        this(name, null, null, null);
    }

    public Capability(String name, BlockCapability<T, ?> block, EntityCapability<T, ?> entity, ItemCapability<T, ?> item) {
        this.name = name;
        this.mcc$block = block;
        this.mcc$entity = entity;
        this.mcc$item = item;
    }

    /** Forge's "tell me when this capability is registered": registration is immediate here, so the callback runs at once. */
    public Capability<T> addListener(java.util.function.Consumer<Capability<T>> listener) {
        listener.accept(this);
        return this;
    }

    public String getName() {
        return name;
    }

    public boolean isRegistered() {
        return true;
    }

    @SuppressWarnings("unchecked")
    public <R> LazyOptional<R> orEmpty(Capability<R> toCheck, LazyOptional<T> inst) {
        return this == toCheck ? inst.cast() : LazyOptional.empty();
    }

    // ---- Forge 36 (1.16.5): a capability carried a storage (its NBT form) and a factory of default instances, given to CapabilityManager.register

    private volatile Capability$IStorage<T> storage;
    private volatile java.util.concurrent.Callable<? extends T> factory;

    void mcc$registered(Capability$IStorage<T> storage, java.util.concurrent.Callable<? extends T> factory) {
        this.storage = storage;
        this.factory = factory;
    }

    public Capability$IStorage<T> getStorage() {
        return storage;
    }

    public void readNBT(T instance, net.minecraft.core.Direction side, net.minecraft.nbt.Tag nbt) {
        if (storage != null) storage.readNBT(this, instance, side, nbt);
    }

    public net.minecraft.nbt.Tag writeNBT(T instance, net.minecraft.core.Direction side) {
        return storage == null ? null : storage.writeNBT(this, instance, side);
    }

    public T getDefaultInstance() {
        try {
            return factory == null ? null : factory.call();
        } catch (Exception e) {
            throw new RuntimeException("Could not make the default instance of " + name, e);
        }
    }

    @Override
    public String toString() {
        return "Capability[" + name + "]";
    }
}
