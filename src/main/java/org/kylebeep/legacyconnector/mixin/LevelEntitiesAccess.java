package org.kylebeep.legacyconnector.mixin;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.entity.LevelEntityGetter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** The entities of a level, for a mod's own level that shows another one ({@code OwnLevelGaps1165}). */
@Mixin(Level.class)
public interface LevelEntitiesAccess {
    @Invoker("getEntities")
    LevelEntityGetter<Entity> legacyconnector$entities();
}
