package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import java.util.concurrent.Callable;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** The client half of {@link BlueprintCompat} (kept apart so a dedicated server never loads client classes). */
public final class BlueprintClientCompat {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/Blueprint");

    private BlueprintClientCompat() {}

    /** The client extensions of a {@code BEWLRBlockItem}: its renderer, made from the mod's factory the first time the item is drawn. */
    public static Object bewlrExtensions(Supplier<Callable<BlueprintCompat.BewlrBlockItem.LazyBEWLR>> factory) {
        return new IClientItemExtensions() {
            private BlockEntityWithoutLevelRenderer renderer;
            private boolean failed;

            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                if (renderer == null && !failed) {
                    try {
                        Minecraft mc = Minecraft.getInstance();
                        renderer = (BlockEntityWithoutLevelRenderer) factory.get().call().cache(mc.getBlockEntityRenderDispatcher(), mc.getEntityModels());
                    } catch (Exception | LinkageError e) {
                        failed = true;
                        LOG.error("The item renderer of a 1.20.1 Blueprint block item could not be made; the item is drawn by the default renderer", e);
                    }
                }
                return renderer != null ? renderer : IClientItemExtensions.super.getCustomRenderer();
            }
        };
    }
}
