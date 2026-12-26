package org.kylebeep.legacyconnector.mixin;

import net.minecraft.world.level.levelgen.WorldGenSettings;
import org.kylebeep.legacyconnector.v1_18_2.world.StableDimensions1182;
import org.spongepowered.asm.mixin.Mixin;

/** 1.18.2's {@code WorldGenSettings.stable()} for mods' hooks ({@link StableDimensions1182}). Merged before the mods' own mixins (priority). */
@Mixin(value = WorldGenSettings.class, priority = 100)
public abstract class WorldGenSettingsStableLegacy1182Mixin implements StableDimensions1182.Settings {
    /** Asked only after 1.21.1's own check, the same one, has said no. */
    private boolean stable() {
        return false;
    }

    @Override
    public boolean legacyconnector$stable() {
        return this.stable();
    }
}
