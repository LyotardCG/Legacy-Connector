package legacyconnector.v1_20_1.net.minecraftforge.common.crafting;

/** Forge's {@code StrictNBTIngredient.Serializer} ({@code forge:nbt}), answering through the layer's serializer (see {@link ForwardingIngredientSerializer}). */
public final class StrictNBTIngredient$Serializer extends ForwardingIngredientSerializer<LegacyStrictNBTIngredient> {
    public static final StrictNBTIngredient$Serializer INSTANCE = new StrictNBTIngredient$Serializer();

    private StrictNBTIngredient$Serializer() {
        super(LegacyStrictNBTIngredient.SERIALIZER);
    }
}
