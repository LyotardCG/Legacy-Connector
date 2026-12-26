package org.kylebeep.legacyconnector.v1_12_2.client;

import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;
import legacyconnector.v1_12_2.net.minecraft.client.gui.GuiIngame;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import org.kylebeep.legacyconnector.v1_7_10.client.RenderContext;

/**
 * 1.12.2's HUD elements ({@code GuiIngame.renderHotbar}, {@code renderPlayerStats}, ...) drawn by the modern HUD's own private methods, and
 * HUDs of mods ({@code Minecraft.ingameGUI} replaced by a subclass) drawn in place of the game's, as 1.12.2 did.
 */
public final class Hud1122 {
    /** HUDs of mods that threw while drawing: the game's HUD is shown again instead of them. */
    private static final Set<GuiIngame> FAILED = Collections.synchronizedSet(Collections.newSetFromMap(new WeakHashMap<>()));
    /** The layers of the frame while a mod's HUD is drawing: a game HUD drawn now is the one that mod asked for with {@code super.renderGameOverlay}. */
    private static Runnable gameLayers;
    private static boolean gameHudDrawn;
    private static boolean leftOut;
    private static boolean own;

    private Hud1122() {}

    /** Draws an element with the modern HUD. */
    public interface Drawing {
        void draw(ForgeGui hud, GuiGraphics graphics);
    }

    /** Runs one of the HUD's drawing methods at the current legacy GUI frame. */
    public static void draw(String element, Drawing drawing) {
        GuiGraphics gui = RenderContext.gui();
        Minecraft mc = Minecraft.getInstance();
        if (gui == null || !(mc.gui instanceof ForgeGui hud) || mc.player == null || mc.level == null || mc.gameMode == null) return;
        try {
            drawing.draw(hud, gui);
        } catch (RuntimeException | LinkageError e) {
            RenderErrors1122.report("drawing the HUD (" + element + ")", e);
        }
    }

    /**
     * {@link #draw} for the elements 1.12.2 drew without touching the blending: the modern ones switch it off when they are done, and what a mod's
     * HUD draws after them would lose its transparency.
     */
    public static void drawKeepingBlend(String element, Drawing drawing) {
        boolean blend = org.lwjgl.opengl.GL11.glIsEnabled(org.lwjgl.opengl.GL11.GL_BLEND);
        draw(element, drawing);
        if (blend) com.mojang.blaze3d.systems.RenderSystem.enableBlend();
        else com.mojang.blaze3d.systems.RenderSystem.disableBlend();
    }

    /**
     * The whole HUD of the game ({@code GuiIngame.renderGameOverlay}). Within a mod's HUD that is what its {@code super.renderGameOverlay} drew: the
     * layers, with 1.12.2's own events around them. The modern events around the HUD are the frame's and come once, however often a HUD asks.
     */
    public static void drawAll() {
        GuiGraphics gui = RenderContext.gui();
        Minecraft mc = Minecraft.getInstance();
        if (gui == null || !(mc.gui instanceof ForgeGui hud) || mc.player == null || mc.level == null) return;
        if (gameLayers == null) {
            hud.render(gui, mc.getFrameTime());
            return;
        }
        gameHudDrawn = true;
        hud.leftHeight = 39;
        hud.rightHeight = 39;
        float partial = mc.getFrameTime();
        if (ClientEvents1122.hudStart(gui, partial)) return;
        gameLayers.run();
        ClientEvents1122.hudEnd(gui, partial);
        // each layer lies above the one before; what the mod draws next was simply painted over them
        gui.flush();
        com.mojang.blaze3d.systems.RenderSystem.clear(256, Minecraft.ON_OSX);
    }

    /**
     * Draws the layers of a frame. A HUD a mod put into {@code Minecraft.ingameGUI} with a {@code renderGameOverlay} of its own is drawn in place of
     * the game's part of them, as 1.12.2's {@code EntityRenderer} did; when it does not call super, the layers of modern mods still follow, with the
     * events around each of the game's layers (1.12.2 had no such mods; its own element events came from the game's HUD, and stay away with it).
     */
    public static void drawLayers(GuiGraphics graphics, float partial, Runnable layers) {
        own = false;
        GuiIngame hud = gameLayers != null ? null : legacyconnector.v1_12_2.net.minecraft.client.Minecraft.getMinecraft().ingameGUI;
        if (!drawn(hud, hidden())) {
            layers.run();
            return;
        }
        gameLayers = layers;
        gameHudDrawn = false;
        boolean failed = false;
        RenderContext.beginGui(graphics);
        try {
            hud.renderGameOverlay(partial);
        } catch (RuntimeException | LinkageError e) {
            failed = true;
            FAILED.add(hud);
            RenderErrors1122.report("drawing the HUD " + hud.getClass().getName() + " (the game's HUD is shown instead from now on)", e);
        } finally {
            RenderContext.end();
            gameLayers = null;
        }
        own = gameHudDrawn || !failed;
        if (gameHudDrawn) return;
        leftOut = !failed;
        try {
            layers.run();
        } finally {
            leftOut = false;
        }
    }

    /** Whether the game's own layer {@code name} is not drawn now, because a mod's HUD took its place. */
    public static boolean leavesOut(net.minecraft.resources.ResourceLocation name) {
        return leftOut && name.getNamespace().equals("minecraft");
    }

    /** Whether the HUD of this frame was a mod's: 1.12.2's events around the HUD came from within it, or not at all. */
    static boolean wasOwn() {
        return own;
    }

    /** Whether the HUD in use is a mod's ({@link #drawLayers} draws it). */
    static boolean inUse() {
        return drawn(legacyconnector.v1_12_2.net.minecraft.client.Minecraft.getMinecraft().ingameGUI, hidden());
    }

    /** F1 with no screen open: 1.12.2's {@code EntityRenderer} did not ask {@code Minecraft.ingameGUI} then, whoever's it was. */
    private static boolean hidden() {
        return !org.kylebeep.legacyconnector.core.client.HudShown.now();
    }

    static boolean drawn(GuiIngame hud, boolean hidden) {
        return !hidden && replaces(hud);
    }

    static boolean replaces(GuiIngame hud) {
        return hud != null && hud != GuiIngame.mcc$INSTANCE && OWN.get(hud.getClass()) && !FAILED.contains(hud);
    }

    /** Whether a mod's class below the layer's own HUD classes declares {@code renderGameOverlay(float)}. */
    private static final ClassValue<Boolean> OWN = new ClassValue<>() {
        @Override
        protected Boolean computeValue(Class<?> type) {
            for (Class<?> c = type; c != null && !c.getName().startsWith("legacyconnector."); c = c.getSuperclass()) {
                // only that method is looked at: another one may name a class of a mod that is not there
                if (org.kylebeep.legacyconnector.util.OwnMethods.declares(c, "renderGameOverlay", float.class)) return true;
            }
            return false;
        }
    };
}
