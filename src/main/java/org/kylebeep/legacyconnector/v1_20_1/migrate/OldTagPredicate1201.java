package org.kylebeep.legacyconnector.v1_20_1.migrate;

import com.mojang.serialization.Codec;
import net.minecraft.advancements.critereon.ItemSubPredicate;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.TagParser;
import net.minecraft.world.item.ItemStack;

/**
 * The {@code nbt} of a 1.14.4 to 1.20.1 item predicate that names data 1.21.1 keeps outside the custom data and has no sub-predicate for (the placed block's
 * data, a name): compared with the stack's old tag, as {@code NbtPredicate.matches(ItemStack)} did ({@code NbtUtils.compareNbt(tag, stack.getTag(), true)}).
 */
public record OldTagPredicate1201(CompoundTag tag) implements ItemSubPredicate {
    /** The registry name of the type, under the layer's namespace. */
    public static final String NAME = "old_tag";
    public static final Codec<OldTagPredicate1201> CODEC = TagParser.LENIENT_CODEC.xmap(OldTagPredicate1201::new, OldTagPredicate1201::tag);
    public static final ItemSubPredicate.Type<OldTagPredicate1201> TYPE = new ItemSubPredicate.Type<>(CODEC);

    @Override
    public boolean matches(ItemStack stack) {
        return NbtUtils.compareNbt(tag, ItemStackNbt.getTagCopy(stack, MigrateContext.provider()), true);
    }
}
