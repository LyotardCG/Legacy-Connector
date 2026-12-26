package org.kylebeep.legacyconnector.v1_16_5.client;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.neoforged.neoforge.client.extensions.common.IClientMobEffectExtensions;

/** Forge 36's {@code IForgeEffect.shouldRender}/{@code shouldRenderHUD}: NeoForge's client effect extensions answer them (forward stage A1). */
public final class EffectRender1165 {
    private EffectRender1165() {}

    /** {@code effect.shouldRender(instance)}: shown in the inventory's effect list. */
    public static boolean shouldRender(MobEffect effect, MobEffectInstance instance) {
        return IClientMobEffectExtensions.of(effect).isVisibleInInventory(instance);
    }

    /** {@code effect.shouldRenderHUD(instance)}: shown in the top-right HUD. */
    public static boolean shouldRenderHUD(MobEffect effect, MobEffectInstance instance) {
        return IClientMobEffectExtensions.of(effect).isVisibleInGui(instance);
    }

    /**
     * 1.16's {@code DisplayEffectsScreen.renderBackgrounds/renderIcons/renderLabels(stack, x, spacing, effects)} (a screen of a mod drawing the effect
     * list itself; 1.18 added the compact form, 1.20 the {@code GuiGraphics}): the full-width form, the only one 1.16 had.
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void renderBackgrounds(net.minecraft.client.gui.screens.inventory.EffectRenderingInventoryScreen<?> screen, com.mojang.blaze3d.vertex.PoseStack ps,
            int x, int spacing, Iterable effects) {
        screen.renderBackgrounds(org.kylebeep.legacyconnector.v1_19_2.migrate.Gui1192.graphics(ps), x, spacing, effects, true);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void renderIcons(net.minecraft.client.gui.screens.inventory.EffectRenderingInventoryScreen<?> screen, com.mojang.blaze3d.vertex.PoseStack ps,
            int x, int spacing, Iterable effects) {
        screen.renderIcons(org.kylebeep.legacyconnector.v1_19_2.migrate.Gui1192.graphics(ps), x, spacing, effects, true);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void renderLabels(net.minecraft.client.gui.screens.inventory.EffectRenderingInventoryScreen<?> screen, com.mojang.blaze3d.vertex.PoseStack ps,
            int x, int spacing, Iterable effects) {
        screen.renderLabels(org.kylebeep.legacyconnector.v1_19_2.migrate.Gui1192.graphics(ps), x, spacing, effects);
    }
}
