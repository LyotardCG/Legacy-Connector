package legacyconnector.v1_20_1.net.minecraftforge.common.crafting.conditions;

import net.neoforged.neoforge.common.conditions.NotCondition;

/** Forge 1.20.1's {@code NotCondition.Serializer} (see {@link ConditionSerializer}). */
public final class NotCondition$Serializer extends ConditionSerializer<NotCondition> {
    public static final NotCondition$Serializer INSTANCE = new NotCondition$Serializer();

    private NotCondition$Serializer() {
        super("not", NotCondition.CODEC);
    }
}
