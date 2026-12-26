package org.kylebeep.legacyconnector.v1_15_2.world;

import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.Event;

/** Forge 28-31's {@code RegisterDimensionsEvent}: mods register their dimensions in it when a world loads. */
public class LegacyRegisterDimensions1152 extends Event {
    private final Set<ResourceLocation> missingNames;

    public LegacyRegisterDimensions1152(Set<ResourceLocation> missingNames) {
        this.missingNames = missingNames;
    }

    /** The dimensions the world was saved with that nobody registered; not known here. */
    public Set<ResourceLocation> getMissingNames() {
        return missingNames;
    }
}
