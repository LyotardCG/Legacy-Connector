package org.kylepitcock.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.List;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.EnchantedBookItem;
import net.minecraft.world.item.ItemStack;
import org.kylepitcock.legacyconnector.mixinplugin.CoremodHook;
import org.kylepitcock.legacyconnector.v1_12_2.bridge.CoremodSitesModern1122b;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import com.llamalad7.mixinextras.sugar.Local;

/**
 * Coremod hook site (generic, {@code CoremodSitesModern1122b.Client.BOOK_TOOLTIP}): 1.12.2 coremods write the enchantment lines of an enchanted book's
 * tooltip themselves ({@code ItemEnchantedBook.addInformation}; 1.20.1 adds them in {@code EnchantedBookItem.appendHoverText},
 * which a hook's lines then replace). Client only (the dist is checked before the client class is touched). A no-op without such a hook.
 */
@CoremodHook
@Mixin(EnchantedBookItem.class)
public abstract class ItemStackBookTooltipHookModern1122bMixin {
    @WrapOperation(method = "appendHoverText", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/ItemStack;appendEnchantmentNames(Ljava/util/List;Lnet/minecraft/nbt/ListTag;)V"), require = 0)
    private void legacyconnector$coremodModernBookTooltip(List<Component> out, ListTag enchantments, Operation<Void> original, @Local(argsOnly = true) ItemStack stack) {
        if (net.minecraftforge.fml.loading.FMLEnvironment.dist.isClient()
                && CoremodSitesModern1122b.Client.BOOK_TOOLTIP.listed() && CoremodSitesModern1122b.Client.bookTooltip(stack, out::add)) {
            return;
        }
        original.call(out, enchantments);
    }
}
