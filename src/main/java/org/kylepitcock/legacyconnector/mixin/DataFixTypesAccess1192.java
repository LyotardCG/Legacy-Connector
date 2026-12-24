package org.kylepitcock.legacyconnector.mixin;

import com.mojang.datafixers.DSL;
import net.minecraft.util.datafix.DataFixTypes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The type reference of a {@link DataFixTypes} constant: up to 1.19.2 {@code DataFixTypes.getType()}, private since 1.20. */
@Mixin(DataFixTypes.class)
public interface DataFixTypesAccess1192 {
    @Accessor("type") DSL.TypeReference legacyconnector$type();
}
