package org.kylebeep.legacyconnector.compat.jade;

import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaCommonRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;

/**
 * The Jade plugin of the Waila (1.7.10, 1.12.2) and The One Probe bridges. It names no client class, so a dedicated server loads it and runs
 * the data providers; the tooltips are in {@link LegacyConnectorJadePlugin}, touched only by a client.
 */
@WailaPlugin
public final class LegacyConnectorJadeCommonPlugin implements IWailaPlugin {
    @Override
    public void register(IWailaCommonRegistration registration) {
        LegacyJade1122.registerCommon(registration);
        registration.registerBlockDataProvider(new LegacyWailaData1710(), net.minecraft.world.level.block.entity.BlockEntity.class);
    }

    @Override
    public void registerClient(IWailaClientRegistration registration) {
        new LegacyConnectorJadePlugin().registerClient(registration);
    }
}
