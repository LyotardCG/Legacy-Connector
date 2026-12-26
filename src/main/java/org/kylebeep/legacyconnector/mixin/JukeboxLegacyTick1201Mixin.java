package org.kylebeep.legacyconnector.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.JukeboxBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.extensions.IBlockEntityExtension;
import org.kylebeep.legacyconnector.v1_20_1.migrate.Jukebox1201;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 1.20.1's jukebox ticked on the instance ({@code tick(level, pos, state)}); 1.21.1's {@code tick} is static. Legacy hooks land in the method put back
 * here. Applied before mods' mixins (priority).
 *
 * <p>1.20.1's jukebox always saved {@code IsPlaying}, so a mod that sends the jukebox to clients also told them when the disc was gone; an empty 1.21.1
 * jukebox saves nothing, and NeoForge does not load an empty tag. It is loaded here (the game itself sends no such packet for a jukebox).
 */
@Mixin(value = JukeboxBlockEntity.class, priority = 100)
public abstract class JukeboxLegacyTick1201Mixin implements Jukebox1201.Ticked, IBlockEntityExtension {
    @Override
    public void lc$tick(Level level, BlockPos pos, BlockState state) {
    }

    @Override
    public void onDataPacket(Connection connection, ClientboundBlockEntityDataPacket packet, HolderLookup.Provider registries) {
        ((JukeboxBlockEntity) (Object) this).loadWithComponents(packet.getTag(), registries);
    }

    @Inject(method = "tick", at = @At("TAIL"), require = 0)
    private static void legacyconnector$ticked(Level level, BlockPos pos, BlockState state, JukeboxBlockEntity jukebox, CallbackInfo ci) {
        ((Jukebox1201.Ticked) jukebox).lc$tick(level, pos, state);
    }
}
