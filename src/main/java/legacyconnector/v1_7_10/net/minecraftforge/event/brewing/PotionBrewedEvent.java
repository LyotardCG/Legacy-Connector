package legacyconnector.v1_7_10.net.minecraftforge.event.brewing;

import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;

/** A brewing stand finished brewing: listeners may change the stacks in {@link #brewingStacks} (the three bottles, then the ingredient). */
public class PotionBrewedEvent extends PotionBrewEvent {
    public ItemStack[] brewingStacks;

    public PotionBrewedEvent(ItemStack[] brewingStacks) {
        super(brewingStacks);
        this.brewingStacks = brewingStacks;
    }
}
