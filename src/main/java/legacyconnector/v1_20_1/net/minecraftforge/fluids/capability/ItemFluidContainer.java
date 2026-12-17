package legacyconnector.v1_20_1.net.minecraftforge.fluids.capability;

import legacyconnector.v1_20_1.Caps1201;
import legacyconnector.v1_20_1.net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.capability.templates.FluidHandlerItemStack;

/**
 * Forge's {@code ItemFluidContainer} (1.19.2 and 1.20.1; NeoForge removed it): an item that holds one tank of {@code capacity} millibuckets in its stack.
 * As in Forge, {@code initCapabilities} hands out a {@code FluidHandlerItemStack} of that capacity; the layer serves it as the stack's fluid handler
 * capability ({@link Caps1201#asProvider}), the fluid kept in the same component the translated Forge templates use.
 */
public class ItemFluidContainer extends Item implements Caps1201.InitCapabilities1201 {
    protected final int capacity;

    public ItemFluidContainer(Item.Properties properties, int capacity) {
        super(properties);
        this.capacity = capacity;
    }

    @Override
    public ICapabilityProvider initCapabilities(ItemStack stack, CompoundTag nbt) {
        return Caps1201.asProvider(new FluidHandlerItemStack(org.kylepitcock.legacyconnector.v1_20_1.migrate.LegacyComponents.fluidContent(stack), stack, capacity));
    }
}
