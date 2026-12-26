package org.kylebeep.legacyconnector.mixin;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.players.SleepStatus;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ServerLevel.class)
public interface ServerLevelSleepStatusAccess {
    @Accessor("sleepStatus")
    SleepStatus legacyconnector$sleepStatus();
}
