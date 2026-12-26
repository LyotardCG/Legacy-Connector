package legacyconnector.v1_6_4.facade.cpw.mods.fml.common.registry;

import java.util.LinkedHashSet;
import java.util.Set;
import legacyconnector.v1_6_4.cpw.mods.fml.common.registry.ItemData;
import legacyconnector.v1_6_4.net.minecraft.util.Ids;
import legacyconnector.v1_7_10.net.minecraft.item.Item;
import legacyconnector.v1_7_10.net.minecraft.nbt.NBTTagCompound;
import legacyconnector.v1_7_10.net.minecraft.nbt.NBTTagList;

/** Facade of the 1.7.10 shim's {@code GameData} for 1.6.4 mods: the numeric item id table saved with a world. See {@code Hierarchy.facadeOf}. Never instantiated. */
public final class GameData {
    private GameData() {}

    /** The id table as records: every item with a numeric id, with the mod that registered it (the namespace of its name) and its class. */
    private static Set<ItemData> current() {
        Set<ItemData> out = new LinkedHashSet<>();
        legacyconnector.v1_7_10.cpw.mods.fml.common.registry.FMLControlledNamespacedRegistry<Item> registry =
                legacyconnector.v1_7_10.cpw.mods.fml.common.registry.GameData.getItemRegistry();
        Item[] items = Ids.itemsList();
        for (int id = 0; id < items.length; id++) {
            Item item = items[id];
            if (item == null) continue;
            String name = registry.getNameForObject(item);
            int colon = name == null ? -1 : name.indexOf(':');
            out.add(new ItemData(colon > 0 ? name.substring(0, colon) : "minecraft", item.getClass().getName(), id));
        }
        return out;
    }

    /** The id table by numeric id, a copy. */
    public static java.util.Map<Integer, ItemData> mcc$idMap() {
        java.util.Map<Integer, ItemData> out = new java.util.LinkedHashMap<>();
        for (ItemData data : current()) out.put(data.getItemId(), data);
        return out;
    }

    /** The index FML built from the id table: mod id, registered name, numeric id. */
    public static com.google.common.collect.ImmutableTable<String, String, Integer> mcc$modObjectTable() {
        java.util.Map<Integer, String> names = new java.util.LinkedHashMap<>();
        Item[] items = Ids.itemsList();
        for (int id = 0; id < items.length; id++) {
            if (items[id] != null) names.put(id, legacyconnector.v1_7_10.cpw.mods.fml.common.registry.GameData.getItemRegistry().getNameForObject(items[id]));
        }
        return mcc$table(names);
    }

    /** Splits each "mod:name" and lists it once, under its first id; an item without a name is left out. */
    static com.google.common.collect.ImmutableTable<String, String, Integer> mcc$table(java.util.Map<Integer, String> names) {
        com.google.common.collect.Table<String, String, Integer> out = com.google.common.collect.TreeBasedTable.create();
        names.forEach((id, name) -> {
            if (name == null) return;
            int colon = name.indexOf(':');
            String mod = colon > 0 ? name.substring(0, colon) : "minecraft";
            String item = name.substring(colon + 1);
            if (!out.contains(mod, item)) out.put(mod, item, id);
        });
        return com.google.common.collect.ImmutableTable.copyOf(out);
    }

    /** 1.6.4 {@code GameData.writeItemData(list)}: appends one tag per item of the id table (mod, class, numeric id). */
    public static void writeItemData(NBTTagList list) {
        for (ItemData data : current()) list.appendTag(data.toNBT(new NBTTagCompound()));
    }

    /** 1.6.4 {@code GameData.buildWorldItemData(list)}: the records a world saved with {@link #writeItemData}. */
    public static Set<ItemData> buildWorldItemData(NBTTagList list) {
        Set<ItemData> out = new LinkedHashSet<>();
        for (int i = 0; i < list.tagCount(); i++) out.add(new ItemData(list.getCompoundTagAt(i)));
        return out;
    }
}
