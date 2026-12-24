package legacyconnector.v1_20_1.net.minecraftforge.common.crafting.conditions;

import net.neoforged.neoforge.common.conditions.ItemExistsCondition;

/** Forge 1.20.1's {@code ItemExistsCondition.Serializer} (see {@link ConditionSerializer}). */
public final class ItemExistsCondition$Serializer extends ConditionSerializer<ItemExistsCondition> {
    public static final ItemExistsCondition$Serializer INSTANCE = new ItemExistsCondition$Serializer();

    private ItemExistsCondition$Serializer() {
        super("item_exists", ItemExistsCondition.CODEC);
    }
}
