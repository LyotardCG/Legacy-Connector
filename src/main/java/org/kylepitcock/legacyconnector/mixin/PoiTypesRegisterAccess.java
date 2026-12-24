package org.kylepitcock.legacyconnector.mixin;

import java.util.Set;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** {@code PoiTypes.registerBlockStates(holder, states)} for 1.19.2 mods' one-argument form ({@code Invokers1192.poiRegisterBlockStates}). */
@Mixin(PoiTypes.class)
public interface PoiTypesRegisterAccess {
    @Invoker("registerBlockStates")
    static void legacyconnector$registerBlockStates(Holder<PoiType> holder, Set<BlockState> states) {
        throw new AssertionError();
    }
}
