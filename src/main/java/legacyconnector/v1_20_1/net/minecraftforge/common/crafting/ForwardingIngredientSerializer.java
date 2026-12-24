package legacyconnector.v1_20_1.net.minecraftforge.common.crafting;

import com.google.gson.JsonObject;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.item.crafting.Ingredient;

/**
 * Forge's nested {@code Serializer} class of one of its own ingredients ({@code PartialNBTIngredient.Serializer.INSTANCE}): the layer registers that
 * ingredient's serializer itself (under Forge's id), so the nested class answers through it. {@link CraftingHelper#getID} sees through it, so a mod
 * that writes {@code getID(PartialNBTIngredient.Serializer.INSTANCE)} as an ingredient's type gets Forge's id.
 */
public abstract class ForwardingIngredientSerializer<T extends Ingredient> implements IIngredientSerializer<T> {
    private final IIngredientSerializer<T> delegate;

    protected ForwardingIngredientSerializer(IIngredientSerializer<T> delegate) {
        this.delegate = delegate;
    }

    /** The registered serializer this one answers through. */
    public final IIngredientSerializer<T> delegate() {
        return delegate;
    }

    @Override
    public T parse(FriendlyByteBuf buffer) {
        return delegate.parse(buffer);
    }

    @Override
    public T parse(JsonObject json) {
        return delegate.parse(json);
    }

    @Override
    public void write(FriendlyByteBuf buffer, T ingredient) {
        delegate.write(buffer, ingredient);
    }
}
