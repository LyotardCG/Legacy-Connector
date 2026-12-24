package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import com.mojang.datafixers.util.Either;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.tags.TagKey;

/**
 * A 1.20.1 block or fluid predicate that named a tag AND a set (or one fluid) matched what was in both; a 1.21.1 predicate holds one holder set. This
 * set holds the named members and asks the tag whenever it is read, so tags need not be bound when the predicate is built (mods build predicates in
 * static initialisers). Written as a list (a direct set of the members that are in the tag at that moment) when encoded.
 */
public final class TagFilteredHolderSet1201<T> extends HolderSet.ListBacked<T> {
    private final List<Holder<T>> members;
    private final TagKey<T> tag;

    public TagFilteredHolderSet1201(List<Holder<T>> members, TagKey<T> tag) {
        this.members = List.copyOf(members);
        this.tag = tag;
    }

    /** The members the predicate named (1.20.1's {@code blocks} field), whether or not they are in the tag. */
    public List<Holder<T>> members() {
        return members;
    }

    public TagKey<T> tag() {
        return tag;
    }

    @Override
    protected List<Holder<T>> contents() {
        return members.stream().filter(h -> h.is(tag)).toList();
    }

    @Override
    public boolean contains(Holder<T> holder) {
        return holder.is(tag) && members.contains(holder);
    }

    @Override
    public Either<TagKey<T>, List<Holder<T>>> unwrap() {
        return Either.right(contents());
    }

    @Override
    public Optional<TagKey<T>> unwrapKey() {
        return Optional.empty();
    }

    @Override
    public String toString() {
        return "TagFilteredSet[" + tag.location() + " " + members + "]";
    }
}
