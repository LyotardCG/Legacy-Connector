package org.kylebeep.legacyconnector.core;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Predicate;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.storage.DimensionDataStorage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * One file of legacy saved data. A mod installed for two Minecraft versions names its data the same in both, and the level keeps one object per name:
 * each layer (1.7.10, 1.12.2) has a part of its own here. The file stays as it was for a name only one layer uses ({@code data} holds the mod's data);
 * {@code data} belongs to the layer {@link #OWNER} names, in files written before that name was kept to the first layer that asks. The other layer's
 * part is under {@link #OTHERS}. When no mod of the owner's layer is installed any more, {@code data} goes to the layer that asks: the player replaced
 * the mod by its build for the other version. Parts nobody asked for are written back as they were read.
 */
public final class LayerSavedData extends SavedData {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/SavedData");
    static final String OWNER = "legacyconnector_layer";
    static final String OTHERS = "legacyconnector_layers";
    /** Whether mods of a layer are installed (replaced by tests). */
    static Predicate<String> installed = LegacyMods::hasFamily;

    /** A layer's live saved data object. */
    public interface Part {
        CompoundTag write();

        boolean dirty();
    }

    private final Map<String, Part> parts = new HashMap<>();
    private final CompoundTag others;
    private CompoundTag data;
    private String owner;

    private LayerSavedData(CompoundTag saved) {
        data = saved.contains("data", 10) ? saved.getCompound("data") : null;
        owner = saved.contains(OWNER, 8) ? saved.getString(OWNER) : null;
        others = saved.getCompound(OTHERS);
    }

    private static LayerSavedData open(DimensionDataStorage storage, String file) {
        SavedData found = storage.get(new Factory<SavedData>(() -> new LayerSavedData(new CompoundTag()), (tag, registries) -> new LayerSavedData(tag), null), file);
        if (found == null || found instanceof LayerSavedData) return (LayerSavedData) found;
        throw new IllegalStateException("the name is used by " + found.getClass().getName());
    }

    /** The part of {@code version} in {@code file}, read with {@code read} the first time; null when that layer saved none or it cannot be read. */
    public static Part load(DimensionDataStorage storage, String file, String version, Function<CompoundTag, ? extends Part> read) {
        try {
            LayerSavedData all = open(storage, file);
            return all == null ? null : all.part(version, read);
        } catch (RuntimeException e) {
            LOG.warn("Cannot load legacy saved data {} of {}", file, version, e);
            return null;
        }
    }

    /** Makes {@code part} the data of {@code version} in {@code file}. */
    public static void set(DimensionDataStorage storage, String file, String version, Part part) {
        LayerSavedData all;
        try {
            all = open(storage, file);
        } catch (IllegalStateException e) {
            LOG.warn("Legacy saved data {} of {} is not saved: {}", file, version, e.getMessage());
            return;
        }
        if (all == null) storage.set(file, all = new LayerSavedData(new CompoundTag()));
        all.put(version, part);
    }

    /**
     * Writes {@code file} now with {@code written} as the data of {@code version}, whether anything is marked changed or not (what the legacy
     * {@code MapStorage.saveData} did). The live object of that layer, if there is one, stays as it is, its dirty mark too; no other file is written.
     */
    public static void write(DimensionDataStorage storage, String file, String version, CompoundTag written) throws IllegalAccessException {
        LayerSavedData all = open(storage, file);
        if (all == null) storage.set(file, all = new LayerSavedData(new CompoundTag()));
        all.write(version, written, SavedDataFiles.folder(storage).resolve(file + ".dat").toFile());
    }

    private synchronized void write(String version, CompoundTag written, java.io.File target) {
        Part live = parts.remove(version); // its own write() would clear its dirty mark
        try {
            if (owner == null) own(version);
            if (version.equals(owner)) data = written;
            else others.put(version, written);
            setDirty();
            save(target, net.minecraft.core.RegistryAccess.EMPTY); // save(tag, registries) above does not use them
        } finally {
            if (live != null) parts.put(version, live);
        }
    }

    private synchronized Part part(String version, Function<CompoundTag, ? extends Part> read) {
        Part live = parts.get(version);
        if (live != null) return live;
        CompoundTag saved = saved(version);
        Part part = saved == null ? null : read.apply(saved);
        if (part != null) parts.put(version, part);
        return part;
    }

    private CompoundTag saved(String version) {
        if (version.equals(owner)) return data;
        if (others.contains(version, 10)) return others.getCompound(version);
        if (data == null || owner != null && (parts.containsKey(owner) || installed.test(owner))) return null;
        own(version);
        return data;
    }

    private void own(String version) {
        owner = version;
        setDirty(); // the next start must not depend on which layer asks first
    }

    private synchronized void put(String version, Part part) {
        if (owner == null) own(version);
        parts.put(version, part);
    }

    @Override
    public synchronized CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        parts.forEach((version, part) -> {
            CompoundTag written = part.write();
            if (version.equals(owner)) data = written;
            else others.put(version, written);
        });
        if (data != null) tag.put("data", data);
        if (owner != null) tag.putString(OWNER, owner);
        if (!others.isEmpty()) tag.put(OTHERS, others.copy()); // written on another thread
        return tag;
    }

    @Override
    public synchronized boolean isDirty() {
        if (super.isDirty()) return true;
        for (Part part : parts.values()) if (part.dirty()) return true;
        return false;
    }
}
