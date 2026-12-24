package org.kylepitcock.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Leaves of Forge 40/43 mods (Minecraft 1.18.2/1.19.2): later versions made {@code LeavesBlock} waterloggable, and its constructor, placement, shape
 * update and fluid lookup set or read {@code WATERLOGGED}, but a 1.18/1.19 leaves block that builds its own state definition (distance and persistent
 * only) never added it, so its constructor threw and the block was replaced by a plain stand-in. A state without the property reads as not waterlogged
 * and is left unchanged when the leaves would set it, which is how such leaves behaved on 1.18/1.19. Vanilla leaves all have the property.
 */
@Mixin(LeavesBlock.class)
public abstract class LeavesWaterlogged1182Mixin {
    @WrapOperation(method = {"getFluidState", "updateShape"}, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/state/BlockState;getValue(Lnet/minecraft/world/level/block/state/properties/Property;)Ljava/lang/Comparable;"),
            require = 0)
    private Comparable<?> legacyconnector$absentWaterlogged(BlockState state, Property<?> property, Operation<Comparable<?>> original) {
        if (property == LeavesBlock.WATERLOGGED && !state.hasProperty(property)) return Boolean.FALSE;
        return original.call(state, property);
    }

    @WrapOperation(method = {"<init>", "getStateForPlacement"}, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/state/BlockState;setValue(Lnet/minecraft/world/level/block/state/properties/Property;Ljava/lang/Comparable;)Ljava/lang/Object;"),
            require = 0)
    private Object legacyconnector$skipAbsentWaterlogged(BlockState state, Property<?> property, Comparable<?> value, Operation<Object> original) {
        if (property == LeavesBlock.WATERLOGGED && !state.hasProperty(property)) return state;
        return original.call(state, property, value);
    }
}
