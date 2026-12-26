package legacyconnector.v1_12_2.crafttweaker.api.item;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Random;

/** An item and its chance, 1 being always. */
public final class WeightedItemStack {
    private final IItemStack stack;
    private final float p;

    public WeightedItemStack(IItemStack stack, float p) {
        this.stack = stack;
        this.p = p;
    }

    /** One roll per item. */
    public static List<IItemStack> pickRandomDrops(Random random, WeightedItemStack[] items) {
        List<IItemStack> out = new ArrayList<>();
        for (WeightedItemStack item : items) if (random.nextFloat() <= item.getChance()) out.add(item.getStack());
        return out;
    }

    public IItemStack getStack() { return stack; }
    public float getChance() { return p; }
    public float getPercent() { return p * 100.0f; }

    @Override
    public int hashCode() {
        return 29 * (29 * 7 + Objects.hashCode(stack)) + Float.floatToIntBits(p);
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof WeightedItemStack w && Objects.equals(stack, w.stack) && Float.floatToIntBits(p) == Float.floatToIntBits(w.p);
    }
}
