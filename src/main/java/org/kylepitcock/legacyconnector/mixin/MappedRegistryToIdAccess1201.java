package org.kylepitcock.legacyconnector.mixin;

import it.unimi.dsi.fastutil.objects.Reference2IntMap;
import net.minecraft.core.MappedRegistry;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** A registry's value-to-id map, for 1.20.1 code that edits it as an {@code Object2IntMap} ({@code RegistryInternals1201.toId}). */
@Mixin(MappedRegistry.class)
public interface MappedRegistryToIdAccess1201 {
    @Accessor("toId")
    Reference2IntMap<Object> legacyconnector$toId();
}
