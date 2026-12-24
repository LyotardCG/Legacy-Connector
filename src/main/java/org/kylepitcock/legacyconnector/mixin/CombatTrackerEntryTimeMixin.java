package org.kylepitcock.legacyconnector.mixin;

import java.util.List;
import net.minecraft.world.damagesource.CombatEntry;
import net.minecraft.world.damagesource.CombatTracker;
import net.minecraft.world.entity.LivingEntity;
import org.kylepitcock.legacyconnector.v1_19_2.migrate.LinkGaps1192;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The mob's tick count when a combat entry was recorded: legacy {@code CombatEntry.getTime()} (1.20 took the time out of the entry). */
@Mixin(CombatTracker.class)
public abstract class CombatTrackerEntryTimeMixin {
    @Shadow
    @Final
    private List<CombatEntry> entries;

    @Shadow
    @Final
    private LivingEntity mob;

    @Inject(method = "recordDamage", at = @At("RETURN"))
    private void legacyconnector$entryTime(CallbackInfo ci) {
        if (!entries.isEmpty()) LinkGaps1192.recordedEntry(entries.get(entries.size() - 1), mob.tickCount);
    }
}
