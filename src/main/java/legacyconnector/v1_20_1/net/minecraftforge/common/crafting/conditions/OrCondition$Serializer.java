package legacyconnector.v1_20_1.net.minecraftforge.common.crafting.conditions;

import net.neoforged.neoforge.common.conditions.OrCondition;

/** Forge 1.20.1's {@code OrCondition.Serializer} (see {@link ConditionSerializer}). */
public final class OrCondition$Serializer extends ConditionSerializer<OrCondition> {
    public static final OrCondition$Serializer INSTANCE = new OrCondition$Serializer();

    private OrCondition$Serializer() {
        super("or", OrCondition.CODEC);
    }
}
