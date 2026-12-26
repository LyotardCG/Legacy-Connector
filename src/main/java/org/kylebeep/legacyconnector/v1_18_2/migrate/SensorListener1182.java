package org.kylebeep.legacyconnector.v1_18_2.migrate;

import java.util.function.BooleanSupplier;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.SculkSensorBlockEntity;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.gameevent.GameEventListener;
import org.kylebeep.legacyconnector.mixinplugin.LegacyHookTargets;
import org.kylebeep.legacyconnector.v1_19_2.migrate.GameEventMessage1192;
import org.kylebeep.legacyconnector.v1_19_2.migrate.LegacyVibrationListener1192;

/**
 * A vanilla sculk sensor's listener as 1.18.2 mods see it ({@code SculkSensorBlockEntity.listener}, a {@code VibrationListener}): it stands for the sensor's
 * own 1.21.1 listener. When a mod hooks {@code VibrationListener.handleGameEvent}, every event of the sensor passes through this one first
 * (SculkListenerLegacy1182Mixin), with the sensor's own work as the body, so state a mod keeps on the listener is there when the signal arrives.
 */
public final class SensorListener1182 extends LegacyVibrationListener1192 {
    /** What the layer's mixin adds to the sensor. */
    public interface Sensor {
        SensorListener1182 legacyconnector$listener();

        void legacyconnector$receive(Level level, GameEvent event, int distance, Runnable body);
    }

    /** Never asked: the sensor's own user answers for it. */
    private static final class None implements Config {
        @Override
        public boolean shouldListen(ServerLevel level, GameEventListener listener, BlockPos pos, GameEvent event, GameEvent.Context context) {
            return false;
        }

        @Override
        public void onSignalReceive(ServerLevel level, GameEventListener listener, BlockPos pos, GameEvent event, Entity entity, Entity projectileOwner, float distance) {
        }
    }

    private static final String STAND_IN = "org/kylebeep/legacyconnector/v1_19_2/migrate/LegacyVibrationListener1192";
    private static final String SENSOR = "net/minecraft/world/level/block/entity/SculkSensorBlockEntity";
    /** Whether a mod hooks the listener's or the sensor's old method: 0 not asked, 1 no, 2 yes (this class's parent is loaded, so its hooks are recorded). */
    private static byte listenerHooked;
    private static byte signalHooked;

    private BooleanSupplier body;

    public SensorListener1182(SculkSensorBlockEntity sensor) {
        super(sensor.getListener().getListenerSource(), sensor.getListener().getListenerRadius(), new None(), null, 0.0F, 0);
    }

    /** {@code sensor.listener} in a 1.18.2 mod. */
    public static LegacyVibrationListener1192 of(SculkSensorBlockEntity sensor) {
        return ((Sensor) sensor).legacyconnector$listener();
    }

    /** Whether {@code VibrationListener.handleGameEvent} has a 1.18.2 hook. */
    public static boolean listenerHooked() {
        if (listenerHooked == 0) listenerHooked = LegacyHookTargets.hooksAny(STAND_IN, java.util.Set.of("handleGameEvent")) ? (byte) 2 : (byte) 1;
        return listenerHooked == 2;
    }

    /** Whether {@code SculkSensorBlockEntity.onSignalReceive} has a hook. */
    public static boolean signalHooked() {
        if (signalHooked == 0) signalHooked = LegacyHookTargets.hooksAny(SENSOR, java.util.Set.of("onSignalReceive")) ? (byte) 2 : (byte) 1;
        return signalHooked == 2;
    }

    /** Runs 1.18.2's {@code handleGameEvent} with {@code original} as its body. */
    public boolean run(ServerLevel level, GameEvent event, Entity entity, BlockPos pos, BooleanSupplier original) {
        BooleanSupplier before = body;
        body = original;
        try {
            return handleGameEvent((Level) level, event, entity, pos);
        } finally {
            body = before;
        }
    }

    @Override
    protected boolean dispatch(Level level, GameEvent event, Entity entity, BlockPos pos, GameEventMessage1192 message) {
        return body != null && body.getAsBoolean();
    }
}
