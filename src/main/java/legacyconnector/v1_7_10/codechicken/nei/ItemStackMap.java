package legacyconnector.v1_7_10.codechicken.nei;

import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import legacyconnector.v1_7_10.codechicken.lib.inventory.InventoryUtils;
import legacyconnector.v1_7_10.net.minecraft.item.Item;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import legacyconnector.v1_7_10.net.minecraft.nbt.NBTTagCompound;

/**
 * NEI's map keyed by item stacks. A key is exact in damage and tag, or open in one or both: damage 32767 stands for every damage, a tag holding a
 * true "*" ({@link #WILDCARD_TAG}) for every tag. A lookup asks the open keys first: whole item, damage, tag, then the exact stack.
 */
public class ItemStackMap<T> {
    public static NBTTagCompound WILDCARD_TAG = new NBTTagCompound();

    static {
        WILDCARD_TAG.setBoolean("*", true);
    }

    private final HashMap<Item, DetailMap> itemMap = new HashMap<>();
    private int size;

    /** 0: exact, 1: every damage, 2: every tag, 3: the whole item. */
    public static int getKeyType(int damage, NBTTagCompound tag) {
        return (isWildcard(damage) ? 1 : 0) | (isWildcard(tag) ? 2 : 0);
    }

    public static ItemStack wildcard(Item item) {
        return InventoryUtils.newItemStack(item, 1, 32767, WILDCARD_TAG);
    }

    public static boolean isWildcard(int damage) {
        return damage == 32767;
    }

    public static boolean isWildcard(NBTTagCompound tag) {
        return tag != null && tag.getBoolean("*");
    }

    public T get(ItemStack key) {
        DetailMap map = key == null || key.getItem() == null ? null : itemMap.get(key.getItem());
        return map == null ? null : map.get(key);
    }

    public void put(ItemStack key, T value) {
        if (key == null || key.getItem() == null) return;
        itemMap.computeIfAbsent(key.getItem(), i -> new DetailMap()).put(key, value);
    }

    /** NEI left {@link #size()} as it was, so a cleared map never counted as empty again; the count starts over here. */
    public void clear() {
        itemMap.clear();
        size = 0;
    }

    public T remove(ItemStack key) {
        DetailMap map = key == null || key.getItem() == null ? null : itemMap.get(key.getItem());
        return map == null ? null : map.remove(key);
    }

    public List<ItemStack> keys() {
        List<ItemStack> out = new LinkedList<>();
        itemMap.forEach((item, map) -> map.addKeys(item, out));
        return out;
    }

    public List<T> values() {
        List<T> out = new LinkedList<>();
        for (DetailMap map : itemMap.values()) map.addValues(out);
        return out;
    }

    public List<Entry<T>> entries() {
        List<Entry<T>> out = new LinkedList<>();
        itemMap.forEach((item, map) -> map.addEntries(item, out));
        return out;
    }

    public int size() {
        return size;
    }

    public boolean isEmpty() {
        return size == 0;
    }

    /** The entries of one item, a table per kind of key. */
    public class DetailMap {
        private boolean hasWildcard;
        private T wildcard;
        private HashMap<Integer, T> damageMap;
        private HashMap<NBTTagCompound, T> tagMap;
        private HashMap<StackMetaKey, T> metaMap;
        private int size;

        public T get(ItemStack key) {
            if (wildcard != null) return wildcard;
            T found = damageMap == null ? null : damageMap.get(InventoryUtils.actualDamage(key));
            if (found == null && tagMap != null) found = tagMap.get(key.getTagCompound());
            if (found == null && metaMap != null) found = metaMap.get(new StackMetaKey(key));
            return found;
        }

        public T put(ItemStack key, T value) {
            int damage = InventoryUtils.actualDamage(key);
            NBTTagCompound tag = key.getTagCompound();
            T old;
            switch (getKeyType(damage, tag)) {
                case 1 -> {
                    if (tagMap == null) tagMap = new HashMap<>();
                    old = tagMap.put(tag, value);
                }
                case 2 -> {
                    if (damageMap == null) damageMap = new HashMap<>();
                    old = damageMap.put(damage, value);
                }
                case 3 -> {
                    old = wildcard;
                    wildcard = value;
                    hasWildcard = true;
                }
                default -> {
                    if (metaMap == null) metaMap = new HashMap<>();
                    old = metaMap.put(new StackMetaKey(damage, tag), value);
                }
            }
            updateSize();
            return old;
        }

        public T remove(ItemStack key) {
            int damage = InventoryUtils.actualDamage(key);
            NBTTagCompound tag = key.getTagCompound();
            T old;
            switch (getKeyType(damage, tag)) {
                case 1 -> old = tagMap == null ? null : tagMap.remove(tag);
                case 2 -> old = damageMap == null ? null : damageMap.remove(damage);
                case 3 -> {
                    old = wildcard;
                    wildcard = null;
                    hasWildcard = false;
                }
                default -> old = metaMap == null ? null : metaMap.remove(new StackMetaKey(damage, tag));
            }
            updateSize();
            return old;
        }

        private void updateSize() {
            int now = (hasWildcard ? 1 : 0) + (metaMap == null ? 0 : metaMap.size()) + (tagMap == null ? 0 : tagMap.size())
                    + (damageMap == null ? 0 : damageMap.size());
            ItemStackMap.this.size += now - size;
            size = now;
        }

        public void addKeys(Item item, List<ItemStack> list) {
            List<Entry<T>> entries = new LinkedList<>();
            addEntries(item, entries);
            for (Entry<T> e : entries) list.add(e.key);
        }

        public void addValues(List<T> list) {
            if (wildcard != null) list.add(wildcard);
            if (damageMap != null) list.addAll(damageMap.values());
            if (tagMap != null) list.addAll(tagMap.values());
            if (metaMap != null) list.addAll(metaMap.values());
        }

        public void addEntries(Item item, List<Entry<T>> list) {
            if (wildcard != null) list.add(new Entry<>(ItemStackMap.wildcard(item), wildcard));
            if (damageMap != null) {
                for (Map.Entry<Integer, T> e : damageMap.entrySet()) {
                    list.add(new Entry<>(InventoryUtils.newItemStack(item, 1, e.getKey(), WILDCARD_TAG), e.getValue()));
                }
            }
            if (tagMap != null) {
                for (Map.Entry<NBTTagCompound, T> e : tagMap.entrySet()) {
                    list.add(new Entry<>(InventoryUtils.newItemStack(item, 1, 32767, e.getKey()), e.getValue()));
                }
            }
            if (metaMap != null) {
                for (Map.Entry<StackMetaKey, T> e : metaMap.entrySet()) {
                    list.add(new Entry<>(InventoryUtils.newItemStack(item, 1, e.getKey().damage, e.getKey().tag), e.getValue()));
                }
            }
        }
    }

    public static class Entry<T> {
        public ItemStack key;
        public T value;

        public Entry(ItemStack key, T value) {
            this.key = key;
            this.value = value;
        }
    }

    public static class StackMetaKey {
        public int damage;
        public NBTTagCompound tag;

        public StackMetaKey(int damage, NBTTagCompound tag) {
            this.damage = damage;
            this.tag = tag;
        }

        public StackMetaKey(ItemStack key) {
            this(InventoryUtils.actualDamage(key), key.getTagCompound());
        }

        @Override
        public int hashCode() {
            return Objects.hash(damage, tag);
        }

        @Override
        public boolean equals(Object o) {
            return o instanceof StackMetaKey k && damage == k.damage && Objects.equals(tag, k.tag);
        }
    }
}
