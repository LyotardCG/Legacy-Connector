package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import org.kylebeep.legacyconnector.v1_20_1.migrate.LegacyNbtHooks1201;
import org.spongepowered.asm.mixin.Mixin;
import org.kylebeep.legacyconnector.v1_20_1.migrate.Merchant1201;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Work points of 1.20.1's {@code MerchantOffer} that 1.21.1 dropped, put back so legacy injections into them still have a target ({@code E} and {@code K}
 * rows of {@code forward/1.20.1/mixin-targets.tsv}); applied before mods' mixins (priority). {@code isRequiredItem(given, cost)} decided each cost of
 * {@code satisfiedBy}: the 1.21.1 cost test goes through it (with the cost's own test as its answer). The NBT constructor and {@code createTag()} are called
 * where a villager reads and writes its offers ({@code Merchant1201}),
 * and carry what legacy code adds to an offer's tag over to its {@code copy()} (1.21.1's merchant packet holds copies).
 */
@Mixin(value = MerchantOffer.class, priority = 100)
public abstract class LegacyMerchantOfferMethodsMixin implements LegacyNbtHooks1201.Loaded, LegacyNbtHooks1201.Saved {
    @Unique
    private ItemCost legacyconnector$cost;
    /** The game's own test of that cost, with what other mods wrapped around it. */
    @Unique
    private Operation<Boolean> legacyconnector$costTest;

    @Override
    public void lc$loaded(CompoundTag tag) {
    }

    @Override
    public CompoundTag createTag() {
        return new CompoundTag();
    }

    @Inject(method = "copy", at = @At("RETURN"))
    private void legacyconnector$copyLegacyState(CallbackInfoReturnable<MerchantOffer> cir) {
        Merchant1201.copied((MerchantOffer) (Object) this, cir.getReturnValue());
    }

    private boolean isRequiredItem(ItemStack given, ItemStack cost) {
        ItemCost c = this.legacyconnector$cost;
        return c != null ? legacyconnector$costTest.call(c, given) : ItemStack.isSameItemSameComponents(given, cost);
    }

    @WrapOperation(method = "satisfiedBy", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/trading/ItemCost;test(Lnet/minecraft/world/item/ItemStack;)Z"))
    private boolean legacyconnector$requiredItem(ItemCost cost, ItemStack given, Operation<Boolean> original) {
        ItemCost before = this.legacyconnector$cost;
        Operation<Boolean> testBefore = this.legacyconnector$costTest;
        this.legacyconnector$cost = cost;
        this.legacyconnector$costTest = original;
        try {
            return isRequiredItem(given, cost.itemStack());
        } finally {
            this.legacyconnector$cost = before;
            this.legacyconnector$costTest = testBefore;
        }
    }
}
