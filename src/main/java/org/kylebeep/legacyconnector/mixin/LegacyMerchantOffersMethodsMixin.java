package org.kylebeep.legacyconnector.mixin;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.item.trading.MerchantOffers;
import org.kylebeep.legacyconnector.v1_20_1.migrate.LegacyNbtHooks1201;
import org.kylebeep.legacyconnector.v1_20_1.migrate.Merchant1201;
import org.kylebeep.legacyconnector.v1_20_1.migrate.PacketCompat1201;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Work points of 1.20.1's {@code MerchantOffers} that 1.21.1 moved into codecs, put back so legacy injections into them still have a target ({@code E} and
 * {@code K} rows of {@code forward/1.20.1/mixin-targets.tsv}); applied before mods' mixins (priority). The NBT constructor and {@code createTag()} are
 * called where a villager reads and writes its {@code Offers} tag ({@code Merchant1201}); {@code writeToStream} and the static {@code createFromStream}
 * where the merchant offers packet writes and reads the list ({@code PacketCompat1201}), as 1.20.1's packet did. 1.21.1's packet holds a copy of the
 * list ({@code copy()}), which 1.20.1 did not make: what legacy code adds to the list's tag is carried over to the copy through the same two points, so
 * a state a mod keeps on the list or its offers reaches the client in single player too (the packet is not encoded there).
 */
@Mixin(value = MerchantOffers.class, priority = 100)
public abstract class LegacyMerchantOffersMethodsMixin implements LegacyNbtHooks1201.Loaded, LegacyNbtHooks1201.Saved, LegacyNbtHooks1201.Streamed {
    @Override
    public void lc$loaded(CompoundTag tag) {
    }

    @Override
    public CompoundTag createTag() {
        return new CompoundTag();
    }

    @Override
    public void writeToStream(FriendlyByteBuf buf) {
        PacketCompat1201.encodeOffers((MerchantOffers) (Object) this, buf);
    }

    private static MerchantOffers createFromStream(FriendlyByteBuf buf) {
        return PacketCompat1201.decodeOffers(buf);
    }

    @Inject(method = "copy", at = @At("RETURN"))
    private void legacyconnector$copyLegacyState(CallbackInfoReturnable<MerchantOffers> cir) {
        Merchant1201.copied((MerchantOffers) (Object) this, cir.getReturnValue());
    }
}
