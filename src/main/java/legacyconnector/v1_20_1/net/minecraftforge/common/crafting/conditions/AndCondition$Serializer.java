package legacyconnector.v1_20_1.net.minecraftforge.common.crafting.conditions;

import net.neoforged.neoforge.common.conditions.AndCondition;

/** Forge 1.20.1's {@code AndCondition.Serializer} (see {@link ConditionSerializer}). */
public final class AndCondition$Serializer extends ConditionSerializer<AndCondition> {
    public static final AndCondition$Serializer INSTANCE = new AndCondition$Serializer();

    private AndCondition$Serializer() {
        super("and", AndCondition.CODEC);
    }
}
