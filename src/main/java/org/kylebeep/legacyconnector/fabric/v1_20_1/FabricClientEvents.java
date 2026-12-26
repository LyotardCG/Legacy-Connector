package org.kylebeep.legacyconnector.fabric.v1_20_1;

import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import org.kylebeep.legacyconnector.v1_20_1.migrate.ApiCompatClient;

/** What Fabric API's client callbacks handed out up to 1.20.4 and hand out in another form since. */
public final class FabricClientEvents {
    private FabricClientEvents() {}

    /** {@code WorldRenderContext.tickDelta()}: the partial tick, now inside the frame's delta tracker. */
    public static float tickDelta(WorldRenderContext context) {
        return ApiCompatClient.deltaPartial(context.tickCounter());
    }
}
