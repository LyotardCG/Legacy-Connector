package legacyconnector.v1_20_1.net.minecraftforge.common.crafting.conditions;

import net.neoforged.neoforge.common.conditions.ModLoadedCondition;

/** Forge 1.20.1's {@code ModLoadedCondition.Serializer} (see {@link ConditionSerializer}). */
public final class ModLoadedCondition$Serializer extends ConditionSerializer<ModLoadedCondition> {
    public static final ModLoadedCondition$Serializer INSTANCE = new ModLoadedCondition$Serializer();

    private ModLoadedCondition$Serializer() {
        super("mod_loaded", ModLoadedCondition.CODEC);
    }
}
