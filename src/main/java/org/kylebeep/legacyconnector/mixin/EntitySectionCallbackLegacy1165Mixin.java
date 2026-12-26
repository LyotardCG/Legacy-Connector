package org.kylebeep.legacyconnector.mixin;

import net.minecraft.world.level.entity.EntityAccess;
import org.kylebeep.legacyconnector.v1_16_5.migrate.EntityChunkPos1165;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** An entity a 1.13-1.16 mod keeps in its chunk section does not change it when it moves ({@link EntityChunkPos1165}). */
@Mixin(targets = {"net.minecraft.world.level.entity.PersistentEntitySectionManager$Callback", "net.minecraft.world.level.entity.TransientEntitySectionManager$Callback"})
public abstract class EntitySectionCallbackLegacy1165Mixin {
    @Shadow(remap = false) // Mixin refuses a remappable shadow in a mixin of two classes
    @Final
    private EntityAccess entity;

    @Inject(method = "onMove", at = @At("HEAD"), cancellable = true)
    private void legacyconnector$staysInItsSection(CallbackInfo ci) {
        if (EntityChunkPos1165.stays(this.entity)) ci.cancel();
    }
}
