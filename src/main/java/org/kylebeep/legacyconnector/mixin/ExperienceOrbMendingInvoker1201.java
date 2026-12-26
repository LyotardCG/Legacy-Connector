package org.kylebeep.legacyconnector.mixin;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ExperienceOrb;
import org.kylebeep.legacyconnector.v1_20_1.migrate.Members1201Compat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** The orb's own mending, for mods' calls of it. */
@Mixin(ExperienceOrb.class)
public interface ExperienceOrbMendingInvoker1201 extends Members1201Compat.Mending {
    @Override
    @Invoker("repairPlayerItems")
    int legacyconnector$repairPlayerItems(ServerPlayer player, int value);
}
