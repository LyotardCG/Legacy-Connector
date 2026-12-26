package org.kylebeep.legacyconnector.v1_18_2.migrate;

import java.lang.invoke.MethodType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import org.kylebeep.legacyconnector.util.LegacyCallers;
import org.kylebeep.legacyconnector.util.OwnMethods;

/**
 * The second question of old mounts. Up to 1.18.2 a mob was steered by its rider when {@code getControllingPassenger()} named one <em>and</em>
 * {@code canBeControlledByRider()} said yes ({@code Mob.isControlledByLocalInstance}; the answer of a plain mob is no). Later versions ask the first alone, so
 * an old mob that names its rider but refuses the reins (untamed, without a saddle, only carrying) stood still on the server and moved on the rider's client.
 */
public final class RiderControl1182 {
    private RiderControl1182() {}

    private static final ClassValue<Boolean> OLD_CONTROLLER = new ClassValue<>() {
        @Override
        protected Boolean computeValue(Class<?> type) {
            OwnMethods.Found own = OwnMethods.find(type, "getControllingPassenger", MethodType.methodType(LivingEntity.class));
            return own != null && askedTwice(LegacyCallers.sourceVersion(own.declaredBy()));
        }
    };

    /** The in-place hosted versions that asked both: 1.13 to 1.18.2. */
    static boolean askedTwice(String sourceVersion) {
        return sourceVersion.matches("1\\.1[3-8](\\..*)?");
    }

    /** Whether a player sits on the reins of an old mod's mob that does not let itself be steered. */
    public static boolean refusesRider(Entity self) {
        return self instanceof Mob mob && mob.isVehicle() && OLD_CONTROLLER.get(mob.getClass()) && mob.getControllingPassenger() instanceof Player
                && !WorldMembers1182.canBeControlledByRider(mob);
    }
}
