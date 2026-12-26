package legacyconnector.v1_12_2.latefixture.getters;

import legacyconnector.v1_12_2.net.minecraftforge.registries.ForgeRegistry;
import legacyconnector.v1_12_2.net.minecraftforge.registries.IForgeRegistryEntry;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Keeps entries out of a registry. */
@Mixin(ForgeRegistry.class)
public abstract class RegistryMixin<V extends IForgeRegistryEntry<V>> {
    @Inject(method = "register", at = @At("HEAD"), cancellable = true)
    private void getters$register(V value, CallbackInfo ci) {
        if (value == null) ci.cancel();
    }
}
