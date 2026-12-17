package org.kylepitcock.legacyconnector.v1_18_2.migrate;

import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableSet;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.Event;

/**
 * Forge 1.18.2's {@code RegistryEvent.IdMappingEvent}: "numeric ids were remapped" after a save or a server's ids were loaded. A game-bus event; Forge 41
 * removed it and NeoForge 1.21.1 has no such step, so it links and is never posted ({@link NeverPosted1182}: listeners on either bus are dropped).
 */
public class IdMapping1182 extends Event implements NeverPosted1182 {
    public ImmutableSet<ResourceLocation> getRegistries() {
        return ImmutableSet.of();
    }

    public ImmutableList<ModRemapping> getRemaps(ResourceLocation registry) {
        return ImmutableList.of();
    }

    public boolean isFrozen() {
        return false;
    }

    /** Forge 1.18.2's {@code IdMappingEvent.ModRemapping}. */
    public static class ModRemapping {
        public final ResourceLocation registry;
        public final ResourceLocation key;
        public final int oldId;
        public final int newId;

        public ModRemapping(ResourceLocation registry, ResourceLocation key, int oldId, int newId) {
            this.registry = registry;
            this.key = key;
            this.oldId = oldId;
            this.newId = newId;
        }
    }
}
