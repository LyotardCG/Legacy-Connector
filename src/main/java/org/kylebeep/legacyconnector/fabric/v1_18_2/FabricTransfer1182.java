package org.kylebeep.legacyconnector.fabric.v1_18_2;

import java.util.Iterator;
import java.util.List;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.fluid.base.SingleFluidStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageUtil;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.fabricmc.fabric.api.transfer.v1.storage.TransferVariant;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;

/**
 * Fabric's transfer API as it was in 1.18.2: a storage was read inside a transaction, which 1.19 no longer asks for, and the storage of a single fluid
 * was a class of its own and not yet a kind of {@code SingleVariantStorage}.
 */
public final class FabricTransfer1182 {
    private FabricTransfer1182() {}

    public static <T> Iterator<StorageView<T>> iterator(Storage<T> storage, TransactionContext transaction) {
        return storage.iterator();
    }

    public static <T> Iterable<StorageView<T>> iterable(Storage<T> storage, TransactionContext transaction) {
        return storage;
    }

    /** The transaction for a mod's own {@code iterator(transaction)}: the open one, null outside any. */
    public static TransactionContext transaction(Object storage) {
        return Transaction.isOpen() ? Transaction.getCurrentUnsafe() : null;
    }

    /** {@code SingleViewIterator.create(view, transaction)}. */
    public static <T> Iterator<StorageView<T>> create(StorageView<T> view, TransactionContext transaction) {
        return List.of(view).iterator();
    }

    public static <T> T findStoredResource(Storage<T> storage, TransactionContext transaction) {
        return storage == null ? null : StorageUtil.findStoredResource(storage);
    }

    public static <T> T findStoredResource(Storage<T> storage, Predicate<T> filter, TransactionContext transaction) {
        return storage == null ? null : StorageUtil.findStoredResource(storage, filter);
    }

    public static <T> int calculateComparatorOutput(Storage<T> storage, TransactionContext transaction) {
        return StorageUtil.calculateComparatorOutput(storage);
    }

    // ---- SingleFluidStorage

    public static FluidVariant fluid(TransferVariant<?> variant) {
        return (FluidVariant) variant;
    }

    public static FluidVariant variant(SingleFluidStorage storage) {
        return storage.variant;
    }

    public static void setVariant(SingleFluidStorage storage, FluidVariant variant) {
        storage.variant = variant;
    }

    public static FluidVariant getResource(SingleFluidStorage storage) {
        return storage.getResource();
    }

    public static long insert(SingleFluidStorage storage, FluidVariant variant, long maxAmount, TransactionContext transaction) {
        return storage.insert(variant, maxAmount, transaction);
    }

    public static long extract(SingleFluidStorage storage, FluidVariant variant, long maxAmount, TransactionContext transaction) {
        return storage.extract(variant, maxAmount, transaction);
    }
}
