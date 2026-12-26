package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.world.level.storage.DimensionDataStorage;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** One mod installed for 1.7.10 and for 1.12.2 names its saved data the same in both: each layer keeps its own. */
class LayerSavedDataTest {
    @TempDir
    Path dir;

    public static class Old extends legacyconnector.v1_7_10.net.minecraft.world.WorldSavedData {
        int day;

        public Old(String name) {
            super(name);
        }

        @Override
        public void readFromNBT(legacyconnector.v1_7_10.net.minecraft.nbt.NBTTagCompound tag) {
            day = tag.getInteger("day");
        }

        @Override
        public void writeToNBT(legacyconnector.v1_7_10.net.minecraft.nbt.NBTTagCompound tag) {
            tag.setInteger("day", day);
        }
    }

    public static class New extends legacyconnector.v1_12_2.net.minecraft.world.storage.WorldSavedData {
        int day;

        public New(String name) {
            super(name);
        }

        @Override
        public void readFromNBT(legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound tag) {
            day = tag.getInteger("day");
        }

        @Override
        public legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound writeToNBT(legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound tag) {
            tag.setInteger("day", day);
            return tag;
        }
    }

    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    @AfterEach
    void finish() {
        LayerSavedData.installed = LegacyMods::hasFamily;
        net.neoforged.neoforge.common.IOUtilities.waitUntilIOWorkerComplete();
    }

    private DimensionDataStorage storage() {
        return new DimensionDataStorage(dir.toFile(), null, RegistryAccess.EMPTY);
    }

    private static void save(DimensionDataStorage storage) {
        storage.save();
        net.neoforged.neoforge.common.IOUtilities.waitUntilIOWorkerComplete();
    }

    private static Old old(DimensionDataStorage s) {
        return (Old) new legacyconnector.v1_7_10.net.minecraft.world.storage.MapStorage(s).loadData(Old.class, "seasons");
    }

    private static New later(DimensionDataStorage s) {
        return (New) new legacyconnector.v1_12_2.net.minecraft.world.storage.MapStorage(s).getOrLoadData(New.class, "seasons");
    }

    private static void create(DimensionDataStorage s, int oldDay, int newDay) {
        if (newDay > 0) {
            New n = new New("seasons");
            n.day = newDay;
            n.markDirty();
            new legacyconnector.v1_12_2.net.minecraft.world.storage.MapStorage(s).setData("seasons", n);
        }
        if (oldDay > 0) {
            Old o = new Old("seasons");
            o.day = oldDay;
            o.markDirty();
            new legacyconnector.v1_7_10.net.minecraft.world.storage.MapStorage(s).setData("seasons", o);
        }
    }

    @Test
    void bothVersionsKeepTheirOwn() {
        LayerSavedData.installed = v -> true;
        var s = storage();
        create(s, 0, 12);
        assertNull(old(s), "the other version's data is not this one's");
        create(s, 7, 0);
        save(s);
        // whoever asks first after a restart
        var again = storage();
        assertEquals(7, old(again).day);
        assertEquals(12, later(again).day);
        var third = storage();
        assertEquals(12, later(third).day);
        assertEquals(7, old(third).day);
    }

    @Test
    void aWorldSavedBeforeKeepsItsData() throws Exception {
        LayerSavedData.installed = v -> true;
        CompoundTag file = new CompoundTag(), data = new CompoundTag();
        CompoundTag seasons = new CompoundTag();
        seasons.putInt("day", 5);
        data.put("data", seasons);
        file.put("data", data);
        NbtIo.writeCompressed(file, dir.resolve("seasons.dat"));
        var s = storage();
        assertEquals(5, old(s).day);
        assertNull(later(s));
        save(s);
        assertNull(later(storage()), "the first owner is remembered");
        assertEquals(5, old(storage()).day);
        assertNotNull(NbtIo.readCompressed(dir.resolve("seasons.dat"), net.minecraft.nbt.NbtAccounter.unlimitedHeap()).getCompound("data").get("data"), "where it always was");
    }

    @Test
    void aModReplacedByItsBuildForAnotherVersionTakesTheDataOver() {
        LayerSavedData.installed = Set.of("1.7.10")::contains;
        var s = storage();
        create(s, 9, 0);
        save(s);
        LayerSavedData.installed = Set.of("1.12.2")::contains;
        assertEquals(9, later(storage()).day);
    }

    @Test
    void aPartNobodyAsksForIsWrittenBack() {
        LayerSavedData.installed = v -> true;
        var s = storage();
        create(s, 7, 12);
        save(s);
        var again = storage();
        New n = later(again);
        n.day = 13;
        n.markDirty();
        save(again);
        assertEquals(7, old(storage()).day);
        assertEquals(13, later(storage()).day);
    }

    @Test
    void savingOneLayerPreservesUnopenedNestedDataOfTheOther() throws Exception {
        LayerSavedData.installed = v -> true;
        CompoundTag oldPart = new CompoundTag(), modState = new CompoundTag();
        oldPart.putInt("day", 7);
        modState.putString("mode", "legacy");
        modState.putIntArray("counters", new int[] {2, 4, 8});
        oldPart.put("modState", modState); // the Old test adapter would not write this field

        CompoundTag newPart = new CompoundTag(), layers = new CompoundTag();
        newPart.putInt("day", 12);
        layers.put("1.7.10", oldPart);
        CompoundTag data = new CompoundTag(), file = new CompoundTag();
        data.put("data", newPart);
        data.putString("legacyconnector_layer", "1.12.2");
        data.put("legacyconnector_layers", layers);
        file.put("data", data);
        Path path = dir.resolve("seasons.dat");
        NbtIo.writeCompressed(file, path);

        var s = storage();
        New changed = later(s);
        assertEquals(12, changed.day);
        changed.day = 13;
        changed.markDirty();
        save(s);

        assertEquals(13, later(storage()).day, "the active layer really was rewritten");
        CompoundTag saved = NbtIo.readCompressed(path, net.minecraft.nbt.NbtAccounter.unlimitedHeap()).getCompound("data");
        assertEquals(oldPart, saved.getCompound("legacyconnector_layers").getCompound("1.7.10"));
    }

    @Test
    void saveDataWritesThatFileAtOnceAndLeavesTheDirtyMark() {
        LayerSavedData.installed = v -> true;
        var s = storage();
        create(s, 7, 0);
        var maps = new legacyconnector.v1_12_2.net.minecraft.world.storage.MapStorage(s);
        New n = new New("seasons"), other = new New("other");
        n.day = 12;
        n.markDirty();
        other.markDirty();
        maps.setData("seasons", n);
        maps.setData("other", other);
        maps.saveData(n);
        assertTrue(n.isDirty());
        n.setDirty(false); // what a mod does next
        net.neoforged.neoforge.common.IOUtilities.waitUntilIOWorkerComplete();
        assertEquals(12, later(storage()).day);
        assertEquals(7, old(storage()).day);
        assertFalse(java.nio.file.Files.exists(dir.resolve("other.dat")));
        New clean = new New("unregistered");
        clean.day = 3;
        maps.saveData(clean); // neither changed nor registered
        net.neoforged.neoforge.common.IOUtilities.waitUntilIOWorkerComplete();
        assertEquals(3, ((New) new legacyconnector.v1_12_2.net.minecraft.world.storage.MapStorage(storage()).getOrLoadData(New.class, "unregistered")).day);
        new legacyconnector.v1_12_2.net.minecraft.world.storage.MapStorage((DimensionDataStorage) null).saveData(n);
    }

    @Test
    void saveDataOf1710() {
        var s = storage();
        Old o = new Old("seasons");
        o.day = 4;
        new legacyconnector.v1_7_10.net.minecraft.world.storage.MapStorage(s).saveData(o);
        net.neoforged.neoforge.common.IOUtilities.waitUntilIOWorkerComplete();
        assertEquals(4, old(storage()).day);
        new legacyconnector.v1_7_10.net.minecraft.world.storage.MapStorage((DimensionDataStorage) null).saveData(o);
    }
}
