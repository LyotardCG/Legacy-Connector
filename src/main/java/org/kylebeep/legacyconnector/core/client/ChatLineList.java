package org.kylebeep.legacyconnector.core.client;

import com.google.common.collect.MapMaker;
import java.util.AbstractList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * An old chat window's list of lines over the modern chat's own: mods read it, take lines out and put their own in. A line is the same object each time it
 * is read, since mods look for the ones they kept.
 *
 * @param <M> the modern line
 * @param <L> the old line
 */
public final class ChatLineList<M, L> extends AbstractList<L> {
    /** The old line of a modern one, by identity; gone with the modern line. */
    private final Map<M, L> known = new MapMaker().weakKeys().makeMap();
    private final Supplier<List<M>> modern;
    private final Function<M, L> toOld;
    private final Function<L, M> toModern;
    private final Runnable changed;

    public ChatLineList(Supplier<List<M>> modern, Function<M, L> toOld, Function<L, M> toModern, Runnable changed) {
        this.modern = modern;
        this.toOld = toOld;
        this.toModern = toModern;
        this.changed = changed;
    }

    private L old(M line) {
        return known.computeIfAbsent(line, toOld);
    }

    private M fresh(L line) {
        M made = toModern.apply(line);
        known.put(made, line);
        return made;
    }

    @Override
    public L get(int index) {
        return old(modern.get().get(index));
    }

    @Override
    public int size() {
        return modern.get().size();
    }

    @Override
    public L set(int index, L line) {
        L before = old(modern.get().set(index, fresh(line)));
        changed.run();
        return before;
    }

    @Override
    public void add(int index, L line) {
        modern.get().add(index, fresh(line));
        modCount++;
        changed.run();
    }

    @Override
    public L remove(int index) {
        L before = old(modern.get().remove(index));
        modCount++;
        changed.run();
        return before;
    }
}
