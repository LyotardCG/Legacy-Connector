package org.kylepitcock.legacyconnector.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.TheEndGatewayBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;

/**
 * 1.20.1's {@code TheEndGatewayBlockEntity.teleportEntity(level, pos, state, entity, gateway)}, which moved an entity that entered a gateway (an ender
 * pearl's thrower with it). 1.21.1 moves the entity through the gateway block's transition instead; the layer calls this method there
 * ({@code EndGatewayBlockTeleportLegacy1201Mixin}) so that 1.20.1 mods' injections into it run ({@code E} row of {@code mixin-targets.tsv}). Applied
 * before mods' mixins (priority); the body does nothing, so without an injection nothing changes.
 */
@Mixin(value = TheEndGatewayBlockEntity.class, priority = 100)
public abstract class TheEndGatewayTeleportLegacy1201Mixin {
    private static void teleportEntity(Level level, BlockPos pos, BlockState state, Entity entity, TheEndGatewayBlockEntity gateway) {
    }
}
