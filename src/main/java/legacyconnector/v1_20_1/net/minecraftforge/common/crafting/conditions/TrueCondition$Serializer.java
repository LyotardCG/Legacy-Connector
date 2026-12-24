package legacyconnector.v1_20_1.net.minecraftforge.common.crafting.conditions;

import net.neoforged.neoforge.common.conditions.TrueCondition;

/** Forge 1.20.1's {@code TrueCondition.Serializer} (see {@link ConditionSerializer}). */
public final class TrueCondition$Serializer extends ConditionSerializer<TrueCondition> {
    public static final TrueCondition$Serializer INSTANCE = new TrueCondition$Serializer();

    private TrueCondition$Serializer() {
        super("true", TrueCondition.CODEC);
    }
}
