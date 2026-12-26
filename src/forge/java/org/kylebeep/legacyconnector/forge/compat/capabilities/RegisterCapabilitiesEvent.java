package org.kylebeep.legacyconnector.forge.compat.capabilities;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiFunction;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * NeoForge's capability registration on Forge 1.20.1: providers registered here per block entity type or item are attached to each new
 * block entity / stack through {@link AttachCapabilitiesEvent} ({@link #install()}). One shared instance collects every registration.
 */
public final class RegisterCapabilitiesEvent {
    public static final RegisterCapabilitiesEvent INSTANCE = new RegisterCapabilitiesEvent();

    private record Entry<O, T>(Capability<T> cap, BiFunction<O, Direction, T> provider) {}

    private final Map<BlockEntityType<?>, List<Entry<BlockEntity, ?>>> blocks = new ConcurrentHashMap<>();
    private final Map<Item, List<Entry<ItemStack, ?>>> items = new ConcurrentHashMap<>();
    private static boolean installed;

    private RegisterCapabilitiesEvent() {}

    @SuppressWarnings("unchecked")
    public <T, C, BE extends BlockEntity> void registerBlockEntity(BlockCapability<T, C> cap, BlockEntityType<BE> type,
            BiFunction<? super BE, @Nullable Direction, @Nullable T> provider) {
        blocks.computeIfAbsent(type, k -> new ArrayList<>()).add(new Entry<>(cap.forge(), (be, side) -> provider.apply((BE) be, side)));
    }

    public <T, C> void registerItem(ItemCapability<T, C> cap, BiFunction<ItemStack, C, @Nullable T> provider, Item... forItems) {
        for (Item item : forItems) items.computeIfAbsent(item, k -> new ArrayList<>()).add(new Entry<>(cap.forge(), (stack, side) -> provider.apply(stack, null)));
    }

    public boolean isBlockRegistered(BlockCapability<?, ?> cap, net.minecraft.world.level.block.Block block) {
        return false; // only block entity providers exist on Forge
    }

    /** Attaches the registered providers to new block entities and stacks. */
    public static synchronized void install() {
        if (installed) return;
        installed = true;
        ResourceLocation key = new ResourceLocation("legacyconnector", "capabilities");
        MinecraftForge.EVENT_BUS.addGenericListener(BlockEntity.class, (AttachCapabilitiesEvent<BlockEntity> e) -> {
            var list = INSTANCE.blocks.get(e.getObject().getType());
            if (list != null) e.addCapability(key, new Provider<>(e.getObject(), list));
        });
        MinecraftForge.EVENT_BUS.addGenericListener(ItemStack.class, (AttachCapabilitiesEvent<ItemStack> e) -> {
            var list = INSTANCE.items.get(e.getObject().getItem());
            if (list != null) e.addCapability(key, new Provider<>(e.getObject(), list));
        });
    }

    private record Provider<O>(O owner, List<Entry<O, ?>> entries) implements ICapabilityProvider {
        @Override
        public <T> @NotNull LazyOptional<T> getCapability(@NotNull Capability<T> cap, @Nullable Direction side) {
            for (Entry<O, ?> e : entries) {
                if (e.cap() != cap) continue;
                Object value = e.provider().apply(owner, side);
                // shortcut: answered fresh each query and never invalidated; cache per side if a mod holds on to the optional
                if (value != null) return LazyOptional.of(() -> value).cast();
            }
            return LazyOptional.empty();
        }
    }
}
