package org.kylebeep.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.lang.reflect.Method;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import org.junit.jupiter.api.Test;

/**
 * The stand-in player renderer records layers itself (#659): the game's {@code addLayer} carries other mods' hooks, which read fields only a constructed
 * renderer has.
 */
class PendingSkinRenderersTest {
    @Test
    void theStandInHasItsOwnAddLayer() throws ReflectiveOperationException {
        Method game = LivingEntityRenderer.class.getMethod("addLayer", RenderLayer.class);
        assertEquals(PendingSkinRenderersClient.Pending.class, PendingSkinRenderersClient.Pending.class.getMethod(game.getName(), RenderLayer.class).getDeclaringClass());
        var pending = (PendingSkinRenderersClient.Pending) PendingSkinRenderersClient.skinMap().get("default");
        pending.addLayer(null);
        assertEquals(1, pending.recorded().size());
        pending.recorded().clear();
    }
}
