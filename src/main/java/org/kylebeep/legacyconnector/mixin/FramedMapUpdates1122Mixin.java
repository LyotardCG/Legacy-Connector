package org.kylebeep.legacyconnector.mixin;

import net.minecraft.server.level.ServerEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ItemFrame;
import org.kylebeep.legacyconnector.v1_12_2.bridge.Maps1122;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The tracker of an item frame sends the vanilla map in it every ten ticks; so did 1.12.2 for a mod's map item, which has no modern map id. */
@Mixin(ServerEntity.class)
public abstract class FramedMapUpdates1122Mixin {
    @Shadow @Final private ServerLevel level;
    @Shadow @Final private Entity entity;
    @Shadow private int tickCount;

    @Inject(method = "sendChanges", at = @At("HEAD"), require = 0)
    private void legacyconnector$legacyMap(CallbackInfo ci) {
        if (tickCount % 10 == 0 && entity instanceof ItemFrame frame) Maps1122.frame(frame, level);
    }
}
