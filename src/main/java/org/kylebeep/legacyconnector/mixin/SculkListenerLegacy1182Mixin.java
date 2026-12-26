package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.gameevent.vibrations.VibrationSystem;
import net.minecraft.world.phys.Vec3;
import org.kylebeep.legacyconnector.v1_18_2.migrate.SensorListener1182;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

/**
 * An event that reaches a vanilla sculk sensor passes 1.18.2's {@code VibrationListener.handleGameEvent} first when a mod hooks it ({@link SensorListener1182}).
 */
@Mixin(value = VibrationSystem.Listener.class, priority = 100)
public abstract class SculkListenerLegacy1182Mixin {
    @Shadow
    @Final
    private VibrationSystem system;

    @WrapMethod(method = "handleGameEvent")
    private boolean legacyconnector$oldEntry(ServerLevel level, Holder<GameEvent> event, GameEvent.Context context, Vec3 pos, Operation<Boolean> original) {
        if (!(system instanceof SensorListener1182.Sensor sensor) || !SensorListener1182.listenerHooked()) return original.call(level, event, context, pos);
        return sensor.legacyconnector$listener().run(level, event.value(), context.sourceEntity(), BlockPos.containing(pos),
                () -> original.call(level, event, context, pos));
    }
}
