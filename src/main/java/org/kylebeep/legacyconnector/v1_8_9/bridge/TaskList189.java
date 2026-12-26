package org.kylebeep.legacyconnector.v1_8_9.bridge;

import java.util.AbstractList;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import legacyconnector.v1_12_2.net.minecraft.entity.ai.EntityAITasks;
import legacyconnector.v1_12_2.net.minecraft.entity.ai.EntityAITasks.EntityAITaskEntry;

/**
 * {@code EntityAITasks.taskEntries} as the {@code List} it was up to 1.8.9: a live view of the set 1.9 made of it, in the order the tasks were added, so a
 * mod that removes an entry through its iterator, by index or by value changes the tasks of its own mob. On the view of a vanilla mob the goals that run are the
 * game's: there an entry taken out of the list is only unlisted, as with the set, and {@code removeTask} is what stops it.
 */
public final class TaskList189 extends AbstractList<EntityAITaskEntry> {
    private final Set<EntityAITaskEntry> entries;

    TaskList189(Set<EntityAITaskEntry> entries) {
        this.entries = entries;
    }

    public static List<EntityAITaskEntry> of(EntityAITasks tasks) {
        return new TaskList189(EntityAITasks.mcc$get$taskEntries(tasks));
    }

    /** {@code EntityAITasks.executingTaskEntries} the same way; empty on the view of a vanilla mob, whose goals the game runs. */
    public static List<EntityAITaskEntry> running(EntityAITasks tasks) {
        return new TaskList189(tasks.mcc$executing());
    }

    public static void set(EntityAITasks tasks, List<EntityAITaskEntry> list) {
        EntityAITasks.mcc$set$taskEntries(tasks, list == null ? null : new LinkedHashSet<>(list));
    }

    @Override
    public int size() {
        return entries.size();
    }

    @Override
    public EntityAITaskEntry get(int index) {
        if (index < 0 || index >= entries.size()) throw new IndexOutOfBoundsException(index);
        Iterator<EntityAITaskEntry> it = entries.iterator();
        while (index-- > 0) it.next();
        return it.next();
    }

    /** The set's own iterator: its remove works, and a change behind its back is noticed as in 1.8's list. */
    @Override
    public Iterator<EntityAITaskEntry> iterator() {
        return entries.iterator();
    }

    @Override
    public void add(int index, EntityAITaskEntry entry) {
        if (index == entries.size()) {
            if (entries.add(entry)) modCount++;
            return;
        }
        List<EntityAITaskEntry> copy = new ArrayList<>(entries);
        copy.add(index, entry);
        refill(copy);
    }

    @Override
    public EntityAITaskEntry set(int index, EntityAITaskEntry entry) {
        List<EntityAITaskEntry> copy = new ArrayList<>(entries);
        EntityAITaskEntry old = copy.set(index, entry);
        refill(copy);
        return old;
    }

    @Override
    public EntityAITaskEntry remove(int index) {
        EntityAITaskEntry old = get(index);
        entries.remove(old);
        modCount++;
        return old;
    }

    @Override
    public void clear() {
        entries.clear();
        modCount++;
    }

    private void refill(List<EntityAITaskEntry> order) {
        entries.clear();
        entries.addAll(order);
        modCount++;
    }
}
