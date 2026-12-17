package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import java.util.concurrent.Callable;
import java.util.function.Supplier;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Client side of forward stage A1 (1.16.5): the item renderers Forge 1.16 mods gave with their item properties ({@link Isters1165}). */
public final class Client1165 {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector");

    private Client1165() {}

    public static void install(IEventBus modBus) {
        org.kylepitcock.legacyconnector.v1_16_5.client.Tooltips1165.activate();
        modBus.addListener(Client1165::registerExtensions);
    }

    private static void registerExtensions(RegisterClientExtensionsEvent e) {
        for (var entry : Isters1165.items().entrySet()) {
            Item item = entry.getKey();
            Supplier<Callable<?>> ister = entry.getValue();
            try {
                e.registerItem(new IClientItemExtensions() {
                    private BlockEntityWithoutLevelRenderer renderer;

                    @Override
                    public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                        if (renderer == null) renderer = make(ister);
                        return renderer != null ? renderer : IClientItemExtensions.super.getCustomRenderer();
                    }
                }, item);
            } catch (RuntimeException ex) {
                LOG.warn("Could not register the item renderer of {}: {}", item, ex.toString());
            }
        }
    }

    private static BlockEntityWithoutLevelRenderer make(Supplier<Callable<?>> ister) {
        try {
            return (BlockEntityWithoutLevelRenderer) ister.get().call();
        } catch (Exception ex) {
            LOG.warn("A legacy item renderer could not be made: {}", ex.toString());
            return null;
        }
    }

    /** Forge 36 {@code Item.getItemStackTileEntityRenderer()}: the item's renderer (the vanilla one when it has none of its own). */
    public static BlockEntityWithoutLevelRenderer getItemStackTileEntityRenderer(Item item) {
        return IClientItemExtensions.of(item).getCustomRenderer();
    }
}
