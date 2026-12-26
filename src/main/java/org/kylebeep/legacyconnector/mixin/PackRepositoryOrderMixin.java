package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import java.util.List;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackRepository;
import org.kylebeep.legacyconnector.core.pack.GeneratedPackOrder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Whatever order options.txt or the resource pack screen gives, the generated assets are above the mods' own and the packs legacy mods add are in their place ({@link GeneratedPackOrder}). */
@Mixin(PackRepository.class)
public abstract class PackRepositoryOrderMixin {
    @ModifyReturnValue(method = "rebuildSelected", at = @At("RETURN"), require = 0)
    private List<Pack> legacyconnector$generatedAboveMods(List<Pack> selected) {
        return GeneratedPackOrder.order(selected, Pack::getId);
    }
}
