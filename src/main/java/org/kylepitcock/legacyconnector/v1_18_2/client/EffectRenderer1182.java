package org.kylepitcock.legacyconnector.v1_18_2.client;

import net.minecraft.world.effect.MobEffectInstance;

/**
 * Forge 1.18.2's {@code net.minecraftforge.client.EffectRenderer}, the class a mob effect handed to {@code initializeClient} to draw its own icon
 * (Forge 1.19 made it {@code IClientMobEffectExtensions}, NeoForge 1.21.1 registers those through an event). Mods keep a subclass in a static field of
 * the effect class, so the class has to exist on both sides for the effect to be created at all. The visibility answers keep their Forge defaults;
 * the mod's own icon drawing ({@code renderInventoryEffect}, {@code renderHUDEffect}) is not called on 1.21.1, so the vanilla icon shows.
 */
public abstract class EffectRenderer1182 {
    public boolean shouldRender(MobEffectInstance effect) {
        return true;
    }

    public boolean shouldRenderInvText(MobEffectInstance effect) {
        return true;
    }

    public boolean shouldRenderHUD(MobEffectInstance effect) {
        return true;
    }
}
