package legacyconnector.v1_20_1.net.minecraftforge.common.crafting;

/** Forge's {@code PartialNBTIngredient.Serializer} ({@code forge:partial_nbt}), answering through the layer's serializer (see {@link ForwardingIngredientSerializer}). */
public final class PartialNBTIngredient$Serializer extends ForwardingIngredientSerializer<LegacyPartialNBTIngredient> {
    public static final PartialNBTIngredient$Serializer INSTANCE = new PartialNBTIngredient$Serializer();

    private PartialNBTIngredient$Serializer() {
        super(LegacyPartialNBTIngredient.SERIALIZER);
    }
}
