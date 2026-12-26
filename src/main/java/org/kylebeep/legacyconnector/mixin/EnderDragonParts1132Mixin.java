package org.kylebeep.legacyconnector.mixin;

import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import org.kylebeep.legacyconnector.v1_13_2.migrate.MultiPart1132;
import org.spongepowered.asm.mixin.Mixin;

/** The dragon is 1.13's {@code IEntityMultiPart} again. Applied only with a 1.13.2 mod ({@code LegacyMixinPlugin}). */
@Mixin(EnderDragon.class)
public abstract class EnderDragonParts1132Mixin implements MultiPart1132 {}
