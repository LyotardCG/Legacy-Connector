package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.NonNullList;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;

/**
 * {@code getItems()} / {@code setItems(NonNullList)} of a legacy {@code BaseContainerBlockEntity} subclass (1.21.1 made them abstract; Mc1201Migration
 * generates the two methods): the list is a view of the block entity's own {@code Container} methods, writes go through to {@code setItem}.
 */
public final class ContainerItemsCompat {
    private ContainerItemsCompat() {}

    public static NonNullList<ItemStack> items(Object self) {
        return new View((Container) self);
    }

    public static void setItems(Object self, NonNullList<ItemStack> items) {
        Container container = (Container) self;
        int size = container.getContainerSize();
        for (int i = 0; i < size; i++) container.setItem(i, i < items.size() ? items.get(i) : ItemStack.EMPTY);
    }

    private static final class View extends NonNullList<ItemStack> {
        private final Container container;

        View(Container container) {
            super(snapshot(container), ItemStack.EMPTY);
            this.container = container;
        }

        private static List<ItemStack> snapshot(Container container) {
            int size = container.getContainerSize();
            List<ItemStack> out = new ArrayList<>(size);
            for (int i = 0; i < size; i++) out.add(container.getItem(i));
            return out;
        }

        @Override
        public ItemStack set(int index, ItemStack stack) {
            ItemStack old = super.set(index, stack);
            container.setItem(index, stack);
            return old;
        }
    }
}
