package org.kylepitcock.legacyconnector.mixin;

import net.minecraft.server.packs.PackSelectionConfig;
import net.minecraft.server.packs.repository.Pack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * 1.20.1's {@code Pack} kept {@code required}, {@code defaultPosition} and {@code fixedPosition} as fields of its own, which mods set through
 * {@code @Mutable} accessors (a pack forced on and pinned to the top). 1.21.1 holds the three in one {@code PackSelectionConfig} record: a legacy
 * write replaces that record with one where only the written value differs ({@code RemovedCalls1201.setPackRequired} and the two others).
 */
@Mixin(Pack.class)
public interface PackSelectionAccess1201 {
    @Mutable @Accessor("selectionConfig") void legacyconnector$setSelectionConfig(PackSelectionConfig config);
}
