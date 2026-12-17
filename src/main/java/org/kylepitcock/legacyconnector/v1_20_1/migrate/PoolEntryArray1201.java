package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import net.minecraft.world.level.storage.loot.entries.LootPoolEntryContainer;

import java.util.AbstractList;
import java.util.Arrays;
import java.util.RandomAccess;

/**
 * The entries of a loot pool whose legacy code wrote the 1.20.1 array field {@code LootPool.entries}: a list over that very array. Legacy code keeps
 * using the field as an array after writing it: the common way to add entries is {@code entries = Arrays.copyOf(pool.entries, n + k);
 * pool.entries = entries; System.arraycopy(added, 0, pool.entries, n, k)}, which writes the new entries into a second read of the field. With a copy
 * per read the pool kept null tails (ATM7: four vanilla tables). Reads of the field answer this array ({@link Round6Compat#poolEntries}), so writes
 * into it reach the pool. Adding or removing through the list (1.21.1 code) replaces the array, as a 1.20.1 field write would.
 */
public final class PoolEntryArray1201 extends AbstractList<LootPoolEntryContainer> implements RandomAccess {
    LootPoolEntryContainer[] array;

    PoolEntryArray1201(LootPoolEntryContainer[] array) {
        this.array = array;
    }

    @Override
    public LootPoolEntryContainer get(int index) {
        return array[index];
    }

    @Override
    public int size() {
        return array.length;
    }

    @Override
    public LootPoolEntryContainer set(int index, LootPoolEntryContainer element) {
        LootPoolEntryContainer old = array[index];
        array[index] = element;
        return old;
    }

    @Override
    public void add(int index, LootPoolEntryContainer element) {
        if (index < 0 || index > array.length) throw new IndexOutOfBoundsException(index);
        LootPoolEntryContainer[] next = Arrays.copyOf(array, array.length + 1);
        System.arraycopy(array, index, next, index + 1, array.length - index);
        next[index] = element;
        array = next;
        modCount++;
    }

    @Override
    public LootPoolEntryContainer remove(int index) {
        LootPoolEntryContainer old = array[index];
        LootPoolEntryContainer[] next = new LootPoolEntryContainer[array.length - 1];
        System.arraycopy(array, 0, next, 0, index);
        System.arraycopy(array, index + 1, next, index, array.length - index - 1);
        array = next;
        modCount++;
        return old;
    }
}
