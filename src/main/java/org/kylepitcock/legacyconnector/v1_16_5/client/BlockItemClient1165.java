package org.kylepitcock.legacyconnector.v1_16_5.client;

import com.mojang.authlib.minecraft.MinecraftSessionService;
import com.mojang.blaze3d.vertex.PoseStack;
import java.lang.reflect.Method;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.EffectRenderingInventoryScreen;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;

/**
 * Client halves of the 1.16 block and item members that {@code BlockItem1165} forwards (forward stage A1):
 * the skull profile session service and Forge 36's {@code IForgeEffect.renderInventoryEffect} and {@code renderHUDEffect}.
 */
public final class BlockItemClient1165 {
    private BlockItemClient1165() {}

    private static final String RENDER_DESC = "(Lnet/minecraft/world/effect/MobEffectInstance;"
            + "Lnet/minecraft/client/gui/screens/inventory/EffectRenderingInventoryScreen;"
            + "Lcom/mojang/blaze3d/vertex/PoseStack;IIF)V";
    /**
     * Forge 36 {@code renderHUDEffect(EffectInstance, AbstractGui, MatrixStack, int, int, float, float)} after translation: {@code AbstractGui} became
     * 1.19.2's {@code GuiComponent}, which declared types widen to {@code Object} ({@code forward/1.19.2/mc-widened.tsv}; calls on it take the receiver
     * first), or {@code LegacyGuiComponent} where it is kept.
     */
    private static final String HUD_DESC = "(Lnet/minecraft/world/effect/MobEffectInstance;Ljava/lang/Object;"
            + "Lcom/mojang/blaze3d/vertex/PoseStack;IIFF)V";
    private static final String HUD_DESC_KEPT = "(Lnet/minecraft/world/effect/MobEffectInstance;"
            + "Lorg/kylepitcock/legacyconnector/v1_19_2/migrate/LegacyGuiComponent;"
            + "Lcom/mojang/blaze3d/vertex/PoseStack;IIFF)V";
    private static final Map<Class<?>, Method> RENDERERS = new ConcurrentHashMap<>();
    private static final Map<Class<?>, Method> HUD_RENDERERS = new ConcurrentHashMap<>();
    /** The 1.16 {@code AbstractGui} for an override that kept the {@code LegacyGuiComponent} type (its blit calls go to the current GuiGraphics). */
    private static final org.kylepitcock.legacyconnector.v1_19_2.migrate.LegacyGuiComponent HUD =
            new org.kylepitcock.legacyconnector.v1_19_2.migrate.LegacyGuiComponent() {};
    private static final Method NONE;

    static {
        try {
            NONE = Object.class.getMethod("hashCode");
        } catch (NoSuchMethodException e) {
            throw new IllegalStateException(e);
        }
    }

    /** {@code SkullTileEntity.sessionService} on a client: the game's own session service. */
    public static MinecraftSessionService sessionService() {
        Minecraft mc = Minecraft.getInstance();
        return mc == null ? null : mc.getMinecraftSessionService();
    }

    /**
     * {@code effect.renderInventoryEffect(instance, screen, pose, x, y, z)}: Forge's default does nothing; an effect class
     * of a mod that declares the method runs its own.
     */
    public static void renderInventoryEffect(MobEffect effect, MobEffectInstance instance,
            EffectRenderingInventoryScreen<?> screen, PoseStack pose, int x, int y, float z) {
        if (effect == null) return;
        Method m = RENDERERS.computeIfAbsent(effect.getClass(), BlockItemClient1165::findRenderer);
        if (m == NONE) return;
        try {
            m.invoke(effect, instance, screen, pose, x, y, z);
        } catch (ReflectiveOperationException | RuntimeException e) {
            RENDERERS.put(effect.getClass(), NONE);
        }
    }

    /** {@code super.renderInventoryEffect(...)} of an effect's override: Forge 36's default draws nothing. */
    public static void renderInventoryEffectDefault(MobEffect effect, MobEffectInstance instance, EffectRenderingInventoryScreen<?> screen,
            PoseStack pose, int x, int y, float z) {
    }

    /** {@code instance.renderInventoryEffect(screen, pose, x, y, z)}: asks the instance's effect, as Forge 36 did. */
    public static void renderInventoryEffect(MobEffectInstance instance, EffectRenderingInventoryScreen<?> screen,
            PoseStack pose, int x, int y, float z) {
        if (instance == null) return;
        renderInventoryEffect(instance.getEffect().value(), instance, screen, pose, x, y, z);
    }

    /** Whether the effect's class overrides Forge 36's {@code renderInventoryEffect} (its client extensions must then call it). */
    public static boolean drawsInventory(MobEffect effect) {
        return effect != null && RENDERERS.computeIfAbsent(effect.getClass(), BlockItemClient1165::findRenderer) != NONE;
    }

    /** Whether the effect's class overrides Forge 36's {@code renderHUDEffect}. */
    public static boolean drawsHud(MobEffect effect) {
        return effect != null && HUD_RENDERERS.computeIfAbsent(effect.getClass(), BlockItemClient1165::findHudRenderer) != NONE;
    }

    /**
     * Forge 36's HUD call {@code effectinstance.renderHUDEffect(this, mStack, x, y, blitOffset, alpha)}: the mod draws at the effect's background
     * position with the icon's alpha, handed the in-game GUI as Forge 36 handed {@code this} ({@code IngameGui}).
     */
    public static void renderHUDEffect(MobEffectInstance instance, Object gui, PoseStack pose, int x, int y, float z, float alpha) {
        if (instance == null) return;
        MobEffect effect = instance.getEffect().value();
        Method m = HUD_RENDERERS.computeIfAbsent(effect.getClass(), BlockItemClient1165::findHudRenderer);
        if (m == NONE) return;
        try {
            m.invoke(effect, instance, m.getParameterTypes()[1].isInstance(gui) ? gui : HUD, pose, x, y, z, alpha);
        } catch (ReflectiveOperationException | RuntimeException e) {
            HUD_RENDERERS.put(effect.getClass(), NONE);
        }
    }

    private static Method findHudRenderer(Class<?> type) {
        Method m = find(type, "renderHUDEffect", 7, HUD_DESC);
        return m != NONE ? m : find(type, "renderHUDEffect", 7, HUD_DESC_KEPT);
    }

    private static Method findRenderer(Class<?> type) {
        return find(type, "renderInventoryEffect", 6, RENDER_DESC);
    }

    private static Method find(Class<?> type, String name, int params, String desc) {
        for (Class<?> c = type; c != null && c != MobEffect.class && c != Object.class; c = c.getSuperclass()) {
            for (Method m : c.getDeclaredMethods()) {
                if (!m.getName().equals(name) || m.getParameterCount() != params) continue;
                if (!desc.equals(descriptor(m))) continue;
                try {
                    m.setAccessible(true);
                    return m;
                } catch (RuntimeException e) {
                    return NONE;
                }
            }
        }
        return NONE;
    }

    private static String descriptor(Method m) {
        StringBuilder sb = new StringBuilder("(");
        for (Class<?> p : m.getParameterTypes()) sb.append(p.descriptorString());
        return sb.append(')').append(m.getReturnType().descriptorString()).toString();
    }
}
