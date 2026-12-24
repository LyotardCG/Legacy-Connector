package org.kylepitcock.legacyconnector.v1_7_10.client;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.kylepitcock.legacyconnector.v1_7_10.entity.LegacyHost;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The shadow of a hosted 1.7.10 (and 1.6.4, 1.5.2, 1.4.7) entity as {@code Render.renderShadow} drew it: the blocks it falls on and its
 * fading are measured from the legacy {@code posY + getShadowSize()} (Forge 1.7.10's default is half the entity's height; a mod's entity
 * returns its own, 0 for a shadow measured from its feet), not from the feet as the modern shadow is. The shadow stays on the same blocks
 * (the pose moves by the same amount), only its source moves, as {@code ShadowOffsetB173} does for Beta entities.
 */
public final class ShadowOffset1710 {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/Render");
    private static final ThreadLocal<double[]> CURRENT = ThreadLocal.withInitial(() -> new double[1]);
    private static final Set<Class<?>> FAILED = ConcurrentHashMap.newKeySet();

    private ShadowOffset1710() {
    }

    /** Whether the entity is a hosted 1.7.10-shim entity (its shadow is drawn here). */
    public static boolean hosts(net.minecraft.world.entity.Entity entity) {
        return entity instanceof LegacyHost host && host.mcc$legacy() != null;
    }

    /** The shadow source above the modern feet: the legacy posY shift plus the entity's {@code getShadowSize()}. */
    public static double offset(legacyconnector.v1_7_10.net.minecraft.entity.Entity legacy) {
        double shift = legacy.mcc$yShift();
        if (FAILED.contains(legacy.getClass())) return shift;
        try {
            float size = legacy.getShadowSize();
            return Float.isFinite(size) ? shift + size : shift;
        } catch (RuntimeException | LinkageError e) {
            if (FAILED.add(legacy.getClass())) {
                LOG.warn("getShadowSize of {} failed; its shadow is measured from its feet: {}", legacy.getClass().getName(), e.toString());
            }
            return shift;
        }
    }

    public static double sourceY(double nativeY) {
        return nativeY + CURRENT.get()[0];
    }

    /** The shadow of an entity that is not hosted here, its source moved by {@code shift} (coremod hooks on getShadowSize, CoremodSites.shadowShift). */
    public static void renderShifted(double shift, PoseStack pose, Runnable draw) {
        if (shift == 0.0D || !Double.isFinite(shift)) {
            draw.run();
            return;
        }
        double[] current = CURRENT.get();
        double previous = current[0];
        pose.pushPose();
        current[0] = previous + shift;
        try {
            pose.translate(0.0D, shift, 0.0D);
            draw.run();
        } finally {
            current[0] = previous;
            pose.popPose();
        }
    }

    public static void render(net.minecraft.world.entity.Entity entity, PoseStack pose, Runnable draw) {
        if (!(entity instanceof LegacyHost host) || host.mcc$legacy() == null) {
            draw.run();
            return;
        }
        double shift = offset(host.mcc$legacy());
        if (shift == 0.0D) {
            draw.run();
            return;
        }
        double[] current = CURRENT.get();
        double previous = current[0];
        pose.pushPose();
        current[0] = shift;
        try {
            pose.translate(0.0D, shift, 0.0D);
            draw.run();
        } finally {
            current[0] = previous;
            pose.popPose();
        }
    }
}
