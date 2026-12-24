package legacyconnector.v1_20_1.net.minecraftforge.common.crafting.conditions;

import net.neoforged.neoforge.common.conditions.TagEmptyCondition;

/** Forge 1.20.1's {@code TagEmptyCondition.Serializer} (see {@link ConditionSerializer}). */
public final class TagEmptyCondition$Serializer extends ConditionSerializer<TagEmptyCondition> {
    public static final TagEmptyCondition$Serializer INSTANCE = new TagEmptyCondition$Serializer();

    private TagEmptyCondition$Serializer() {
        super("tag_empty", TagEmptyCondition.CODEC);
    }
}
