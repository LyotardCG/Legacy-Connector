package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.entity.SculkSensorBlockEntity;
import net.minecraft.world.level.gameevent.GameEvent;
import org.kylebeep.legacyconnector.v1_18_2.migrate.SensorListener1182;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

/**
 * A vibration that reached a sculk sensor goes through 1.18.2's {@code onSignalReceive} (SculkSensorLegacy1182Mixin) when a mod hooks it. 1.18.2 handed over
 * the distance between the two blocks rounded down; 1.21.1's ticker passes that distance unrounded.
 */
@Mixin(targets = "net.minecraft.world.level.block.entity.SculkSensorBlockEntity$VibrationUser", priority = 100)
public abstract class SculkSensorUserLegacy1182Mixin {
    @Shadow
    @Final
    SculkSensorBlockEntity this$0;

    @WrapMethod(method = "onReceiveVibration")
    private void legacyconnector$signal(ServerLevel level, BlockPos pos, Holder<GameEvent> event, Entity entity, Entity owner, float distance,
            Operation<Void> original) {
        if (!SensorListener1182.signalHooked()) {
            original.call(level, pos, event, entity, owner, distance);
            return;
        }
        ((SensorListener1182.Sensor) this$0).legacyconnector$receive(level, event.value(), Mth.floor(distance),
                () -> original.call(level, pos, event, entity, owner, distance));
    }
}
