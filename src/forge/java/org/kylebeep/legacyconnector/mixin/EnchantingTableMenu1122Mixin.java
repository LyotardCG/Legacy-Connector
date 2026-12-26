package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.OptionalInt;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EnchantmentTableBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.kylebeep.legacyconnector.core.LegacyMods;
import org.kylebeep.legacyconnector.v1_12_2.gui.EnchantingTable1122;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The game's enchanting table opens 1.12.2's container when a mod's mixin extends that container (see {@link EnchantingTable1122}). */
@Mixin(EnchantmentTableBlock.class)
public abstract class EnchantingTableMenu1122Mixin {
    @WrapOperation(method = "use", require = 0, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/player/Player;openMenu(Lnet/minecraft/world/MenuProvider;)Ljava/util/OptionalInt;"))
    private OptionalInt legacyconnector$table(Player player, MenuProvider modern, Operation<OptionalInt> original, BlockState state, Level level, BlockPos pos) {
        if (!(player instanceof ServerPlayer sp) || !state.is(Blocks.ENCHANTING_TABLE) || !LegacyMods.hasFamily("1.12.2")) return original.call(player, modern);
        MenuProvider own = EnchantingTable1122.provider(modern, level, pos);
        return own == modern ? original.call(player, modern) : EnchantingTable1122.open(sp, own);
    }
}
