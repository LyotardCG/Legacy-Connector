package org.kylepitcock.legacyconnector.v1_19_2.migrate;

import java.lang.reflect.Method;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 1.19.2 asked {@code Player.getStandingEyeHeight(pose, dimensions)} for the eye height, apart from the dimensions (a mod could lower the eye without
 * the box, or scale both differently). 1.21.1 keeps the eye in the dimensions and scales it with them. When the put-back method (mods' injections
 * included) answers other than the default eye height of the pose, the player's dimensions get that eye height times the entity scale.
 */
public final class EyeHeight1192 {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector");
    private static Method method;
    private static boolean looked, failed;

    private EyeHeight1192() {}

    /** The dimensions with the legacy eye height, or null when it is the default one (nothing to change) or cannot be asked. */
    public static EntityDimensions withLegacyEyeHeight(Player player, Pose pose, EntityDimensions dimensions) {
        // 1.19.2 answered 0.2 for a sleeping living entity before asking the player
        if (pose == Pose.SLEEPING) return null;
        Method m = method();
        if (m == null || dimensions == null) return null;
        float legacy;
        try {
            legacy = (float) m.invoke(player, pose, dimensions);
        } catch (ReflectiveOperationException | RuntimeException e) {
            if (!failed) LOG.warn("1.19.2 Player.getStandingEyeHeight failed (reported once): {}", e.toString());
            failed = true;
            return null;
        }
        if (Float.compare(legacy, standard(pose)) == 0) return null;
        return dimensions.withEyeHeight(legacy * player.getScale());
    }

    /** 1.19.2 {@code Player.getStandingEyeHeight}: 0.4 swimming, gliding or spin attacking, 1.27 crouching, else 1.62. */
    public static float standard(Pose pose) {
        return switch (pose) {
            case SWIMMING, FALL_FLYING, SPIN_ATTACK -> 0.4F;
            case CROUCHING -> 1.27F;
            default -> 1.62F;
        };
    }

    private static synchronized Method method() {
        if (looked) return method;
        looked = true;
        try {
            Method m = Player.class.getDeclaredMethod("getStandingEyeHeight", Pose.class, EntityDimensions.class);
            m.setAccessible(true);
            method = m;
        } catch (ReflectiveOperationException | RuntimeException e) {
            method = null;
        }
        return method;
    }
}
