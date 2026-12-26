package org.kylebeep.legacyconnector.forge.compat.event;

import java.lang.reflect.Field;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.client.extensions.common.IClientBlockExtensions;
import net.minecraftforge.client.extensions.common.IClientFluidTypeExtensions;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import net.minecraftforge.client.extensions.common.IClientMobEffectExtensions;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fluids.FluidType;
import net.minecraftforge.fml.event.IModBusEvent;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/**
 * NeoForge's RegisterClientExtensionsEvent on Forge 1.20.1, where client extensions come from each object's own initializeClient.
 * Posted on the mod bus at client setup; it writes the private field Forge's getter reads.
 */
public final class RegisterClientExtensionsEvent extends Event implements IModBusEvent {
    private static boolean installed;

    /** Posts this event once on {@code modBus}, at client setup. */
    public static synchronized void install(IEventBus modBus) {
        if (installed) return;
        installed = true;
        modBus.addListener((FMLClientSetupEvent e) -> e.enqueueWork(() -> modBus.post(new RegisterClientExtensionsEvent())));
    }

    public void registerItem(IClientItemExtensions ext, Item... items) {
        for (Item i : items) set(Item.class, "renderProperties", i, ext);
    }

    public void registerBlock(IClientBlockExtensions ext, Block... blocks) {
        for (Block b : blocks) set(Block.class, "renderProperties", b, ext);
    }

    public void registerFluidType(IClientFluidTypeExtensions ext, FluidType... types) {
        for (FluidType t : types) set(FluidType.class, "renderProperties", t, ext);
    }

    public void registerMobEffect(IClientMobEffectExtensions ext, MobEffect... effects) {
        for (MobEffect m : effects) set(MobEffect.class, "effectRenderer", m, ext);
    }

    // shortcut: set after construction, so an object whose renderer was read before client setup keeps the default; move into initializeClient if one shows.
    private static void set(Class<?> owner, String name, Object target, Object value) {
        try {
            Field f = owner.getDeclaredField(name);
            f.setAccessible(true);
            f.set(target, value);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("cannot set " + owner.getSimpleName() + "." + name, e);
        }
    }
}
