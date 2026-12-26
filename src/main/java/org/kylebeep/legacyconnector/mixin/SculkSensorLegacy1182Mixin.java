package org.kylebeep.legacyconnector.mixin;

import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.SculkSensorBlockEntity;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.gameevent.GameEventListener;
import org.kylebeep.legacyconnector.v1_18_2.migrate.SensorListener1182;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/**
 * 1.18.2's {@code SculkSensorBlockEntity.onSignalReceive(level, listener, event, distance)}, which 1.21.1 replaced by the sensor's vibration user. Its body is
 * the user's {@code onReceiveVibration} (SculkSensorUserLegacy1182Mixin), so a hook at its head runs before the sensor turns on, and one that cancels keeps it off.
 */
@Mixin(value = SculkSensorBlockEntity.class, priority = 100)
public abstract class SculkSensorLegacy1182Mixin implements SensorListener1182.Sensor {
    @Unique
    private SensorListener1182 legacyconnector$view;
    @Unique
    private Runnable legacyconnector$body;

    @Override
    public SensorListener1182 legacyconnector$listener() {
        if (legacyconnector$view == null) legacyconnector$view = new SensorListener1182((SculkSensorBlockEntity) (Object) this);
        return legacyconnector$view;
    }

    public void onSignalReceive(Level level, GameEventListener listener, GameEvent event, int distance) {
        Runnable body = legacyconnector$body;
        legacyconnector$body = null;
        if (body != null) body.run();
    }

    @Override
    public void legacyconnector$receive(Level level, GameEvent event, int distance, Runnable body) {
        legacyconnector$body = body;
        try {
            onSignalReceive(level, legacyconnector$listener(), event, distance);
        } finally {
            legacyconnector$body = null;
        }
    }
}
