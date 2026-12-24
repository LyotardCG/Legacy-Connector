package legacyconnector.v1_20_1.net.minecraftforge.common.crafting.conditions;

import net.neoforged.neoforge.common.conditions.FalseCondition;

/** Forge 1.20.1's {@code FalseCondition.Serializer} (see {@link ConditionSerializer}). */
public final class FalseCondition$Serializer extends ConditionSerializer<FalseCondition> {
    public static final FalseCondition$Serializer INSTANCE = new FalseCondition$Serializer();

    private FalseCondition$Serializer() {
        super("false", FalseCondition.CODEC);
    }
}
