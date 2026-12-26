package org.kylebeep.legacyconnector.v1_12_2.client;

import org.kylebeep.legacyconnector.v1_12_2.bridge.CoremodSites1122;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import legacyconnector.v1_12_2.net.minecraft.client.gui.ScaledResolution;
import legacyconnector.v1_12_2.net.minecraftforge.client.GuiIngameForge;
import legacyconnector.v1_12_2.net.minecraftforge.client.event.DrawBlockHighlightEvent;
import legacyconnector.v1_12_2.net.minecraftforge.client.event.EntityViewRenderEvent;
import legacyconnector.v1_12_2.net.minecraftforge.client.event.InputUpdateEvent;
import legacyconnector.v1_12_2.net.minecraftforge.client.event.RenderBlockOverlayEvent;
import legacyconnector.v1_12_2.net.minecraftforge.client.event.RenderGameOverlayEvent;
import legacyconnector.v1_12_2.net.minecraftforge.client.event.RenderGameOverlayEvent.ElementType;
import legacyconnector.v1_12_2.net.minecraftforge.client.event.RenderHandEvent;
import legacyconnector.v1_12_2.net.minecraftforge.client.event.RenderLivingEvent;
import legacyconnector.v1_12_2.net.minecraftforge.client.event.RenderPlayerEvent;
import legacyconnector.v1_12_2.net.minecraftforge.client.event.RenderSpecificHandEvent;
import legacyconnector.v1_12_2.net.minecraftforge.client.event.RenderTooltipEvent;
import legacyconnector.v1_12_2.net.minecraft.client.particle.Particle;
import legacyconnector.v1_12_2.net.minecraftforge.client.event.RenderWorldLastEvent;
import legacyconnector.v1_12_2.net.minecraftforge.client.event.ScreenshotEvent;
import legacyconnector.v1_12_2.net.minecraftforge.common.MinecraftForge;
import legacyconnector.v1_12_2.net.minecraftforge.fml.common.eventhandler.Event;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import org.kylebeep.legacyconnector.v1_12_2.bridge.EntityBridge1122;
import org.kylebeep.legacyconnector.v1_12_2.bridge.StatesBridge1122;
import org.kylebeep.legacyconnector.v1_12_2.bridge.Stacks1122;
import org.kylebeep.legacyconnector.v1_7_10.client.LegacyFog;
import org.kylebeep.legacyconnector.v1_7_10.client.RenderContext;

/**
 * Forge's client events for 1.12.2 mods that are not about screens: the HUD (RenderGameOverlayEvent around the game's GUI layers, HUD text,
 * chat position, boss bars, GuiIngameForge's switches), world rendering (RenderWorldLastEvent, block highlight, living entities and players,
 * hands, block overlays), the view (fog density/colour/setup, camera angles, field of view), tooltips, movement input and screenshots.
 * Legacy handlers draw through the emulated GL state of the render context, relative to the camera where 1.12 drew in world space.
 */
public final class ClientEvents1122 {
    private static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger("LegacyConnector/ClientEvents");
    private static final Map<String, Integer> FAILURES = new java.util.concurrent.ConcurrentHashMap<>();
    private static final float LEGACY_OVERLAY_Z = 400.0F;
    private static final Map<ResourceLocation, ElementType> LAYERS = Map.ofEntries(
            Map.entry(VanillaGuiOverlay.CROSSHAIR.id(), ElementType.CROSSHAIRS),
            Map.entry(VanillaGuiOverlay.HOTBAR.id(), ElementType.HOTBAR),
            Map.entry(VanillaGuiOverlay.PLAYER_HEALTH.id(), ElementType.HEALTH),
            Map.entry(VanillaGuiOverlay.ARMOR_LEVEL.id(), ElementType.ARMOR),
            Map.entry(VanillaGuiOverlay.FOOD_LEVEL.id(), ElementType.FOOD),
            Map.entry(VanillaGuiOverlay.AIR_LEVEL.id(), ElementType.AIR),
            Map.entry(VanillaGuiOverlay.EXPERIENCE_BAR.id(), ElementType.EXPERIENCE),
            Map.entry(VanillaGuiOverlay.MOUNT_HEALTH.id(), ElementType.HEALTHMOUNT),
            Map.entry(VanillaGuiOverlay.JUMP_BAR.id(), ElementType.JUMPBAR),
            Map.entry(VanillaGuiOverlay.BOSS_EVENT_PROGRESS.id(), ElementType.BOSSHEALTH),
            Map.entry(VanillaGuiOverlay.CHAT_PANEL.id(), ElementType.CHAT),
            Map.entry(VanillaGuiOverlay.PLAYER_LIST.id(), ElementType.PLAYER_LIST),
            Map.entry(VanillaGuiOverlay.DEBUG_TEXT.id(), ElementType.DEBUG),
            Map.entry(VanillaGuiOverlay.POTION_ICONS.id(), ElementType.POTION_ICONS),
            Map.entry(VanillaGuiOverlay.SUBTITLES.id(), ElementType.SUBTITLES),
            Map.entry(VanillaGuiOverlay.HELMET.id(), ElementType.HELMET));

    private ClientEvents1122() {}

    public static void register() {
        var bus = net.minecraftforge.common.MinecraftForge.EVENT_BUS;
        org.kylebeep.legacyconnector.client.WorldLastDepth.listens(() -> wants(RenderWorldLastEvent.class));
        bus.addListener(ClientEvents1122::onHudPre);
        bus.addListener(net.minecraftforge.eventbus.api.EventPriority.LOWEST, true, net.minecraftforge.client.event.RenderGuiEvent.Pre.class, ClientEvents1122::onHudLeftOut);
        bus.addListener(net.minecraftforge.eventbus.api.EventPriority.LOWEST, ClientEvents1122::onHudPost);
        bus.addListener(ClientEvents1122::onLayerPre);
        bus.addListener(ClientEvents1122::onLayerPost);
        bus.addListener(ClientEvents1122::onDebugText);
        bus.addListener(ClientEvents1122::onChatPosition);
        Chat1122.listen();
        bus.addListener(ClientEvents1122::onBossBar);
        org.kylebeep.legacyconnector.core.client.LegacyVillagerHat.register(bus);
        org.kylebeep.legacyconnector.core.client.BossStatusBar.register(bus, new org.kylebeep.legacyconnector.core.client.BossStatusBar.Fields() {
            @Override
            public String name() {
                return legacyconnector.v1_12_2.net.minecraft.entity.boss.BossStatus.bossName;
            }

            @Override
            public float health() {
                return legacyconnector.v1_12_2.net.minecraft.entity.boss.BossStatus.healthScale;
            }

            @Override
            public int time() {
                return legacyconnector.v1_12_2.net.minecraft.entity.boss.BossStatus.statusBarTime;
            }

            @Override
            public boolean darkens() {
                return legacyconnector.v1_12_2.net.minecraft.entity.boss.BossStatus.hasColorModifier;
            }

            @Override
            public void set(String name, float health, int time) {
                legacyconnector.v1_12_2.net.minecraft.entity.boss.BossStatus.bossName = name;
                legacyconnector.v1_12_2.net.minecraft.entity.boss.BossStatus.healthScale = health;
                legacyconnector.v1_12_2.net.minecraft.entity.boss.BossStatus.statusBarTime = time;
            }
        });
        bus.addListener(ClientEvents1122::onStage);
        bus.addListener(ClientEvents1122::onHighlight);
        // after the legacy highlight event: a handler that drew its own outline has canceled it
        bus.addListener(ClientEvents1122::onSelectedBox);
        bus.addListener(ClientEvents1122::onLivingPre);
        bus.addListener(ClientEvents1122::onNameTag);
        bus.addListener(ClientEvents1122::onLivingPost);
        bus.addListener(ClientEvents1122::onPlayerPre);
        bus.addListener(ClientEvents1122::onPlayerPost);
        bus.addListener((org.kylebeep.legacyconnector.forge.compat.event.TickEvents.RenderFrameEvent.Pre e) -> frame++);
        bus.addListener((org.kylebeep.legacyconnector.forge.compat.event.TickEvents.RenderFrameEvent.Post e) -> Minecraft1122.recordFrame());
        bus.addListener(ClientEvents1122::onHand);
        bus.addListener(ClientEvents1122::onBlockOverlay);
        bus.addListener(ClientEvents1122::onItemInFrame);
        bus.addListener(ClientEvents1122::onFog);
        bus.addListener(ClientEvents1122::onFogColor);
        bus.addListener(ClientEvents1122::onCamera);
        bus.addListener(ClientEvents1122::onFov);
        bus.addListener(ClientEvents1122::onTooltip);
        bus.addListener(ClientEvents1122::onTooltipColor);
        bus.addListener(ClientEvents1122::onInput);
        bus.addListener(ClientEvents1122::onScreenshot);
        bus.addListener(ClientEvents1122::onSoundSource);
        bus.addListener(ClientEvents1122::onStreamingSource);
        BiomeTintRefresh1122.register();
        bus.addListener((org.kylebeep.legacyconnector.forge.compat.event.TickEvents.ClientTickEvent.Post e) -> tickMusic());
        // packets an item's onBlockStartBreak sent outside a prediction still go out
        bus.addListener((org.kylebeep.legacyconnector.forge.compat.event.TickEvents.ClientTickEvent.Pre e) -> org.kylebeep.legacyconnector.v1_12_2.bridge.StartBreak1122.flush());
        bus.addListener((org.kylebeep.legacyconnector.forge.compat.event.TickEvents.ClientTickEvent.Post e) -> postPushOut());
        bus.addListener((org.kylebeep.legacyconnector.forge.compat.event.TickEvents.ClientTickEvent.Post e) -> ClientGui1122.tickManual());
        bus.addListener((net.minecraftforge.client.event.ScreenEvent.Opening e) -> ClientGui1122.leaveAssigned(e.getNewScreen()));
        // Forge 1.20.1 has no SelectMusicEvent: drop vanilla's music sounds (plain SimpleSoundInstance; legacy ones are a subclass) while a mod's ticker owns the music
        bus.addListener((net.minecraftforge.client.event.sound.PlaySoundEvent e) -> {
            var s = e.getSound();
            if (s != null && s.getClass() == net.minecraft.client.resources.sounds.SimpleSoundInstance.class
                    && s.getSource() == net.minecraft.sounds.SoundSource.MUSIC && replacedMusic() != null) e.setSound(null);
        });
    }

    /**
     * The local player's per-tick legacy hooks, which the modern client does not have. 1.12's {@code EntityPlayerSP.onLivingUpdate} posts
     * {@code PlayerSPPushOutOfBlocksEvent}, and {@code Entity.move} asks {@code World.getCollisionBoxes} for the movement box, which posts
     * {@code GetCollisionBoxesEvent} (mods add custom collision boxes and measure the player's surroundings there; The Betweenlands recomputes
     * its view-obstruction distance in that event: never asked, the distance stayed 0 and its full-screen black overlay covered the game).
     * A moving player posts the latter from its movement ({@code CollisionBoxes1122}); a player that does not move (spectators, riders) here.
     */
    private static void postPushOut() {
        var mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.isPaused()) return;
        boolean pushOut = wants(legacyconnector.v1_12_2.net.minecraftforge.client.event.PlayerSPPushOutOfBlocksEvent.class);
        boolean boxes = wants(legacyconnector.v1_12_2.net.minecraftforge.event.world.GetCollisionBoxesEvent.class);
        if (!pushOut && !boxes) return;
        if (!(EntityBridge1122.wrap(mc.player) instanceof legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer player)) return;
        var box = mc.player.getBoundingBox();
        if (pushOut) {
            post(new legacyconnector.v1_12_2.net.minecraftforge.client.event.PlayerSPPushOutOfBlocksEvent(player,
                    legacyconnector.v1_12_2.net.minecraft.util.math.AxisAlignedBB.mcc$of(box)), "player push-out");
        }
        if (boxes && (mc.player.noPhysics || mc.player.isPassenger())) {
            var world = org.kylebeep.legacyconnector.v1_12_2.bridge.WorldBridge1122.wrap(mc.level);
            if (world != null) {
                world.getCollisionBoxes(player, legacyconnector.v1_12_2.net.minecraft.util.math.AxisAlignedBB.mcc$of(
                        box.expandTowards(mc.player.getDeltaMovement())));
            }
        }
    }

    static boolean wants(Class<? extends Event> type) {
        return MinecraftForge.EVENT_BUS.mcc$hasListeners(type);
    }

    /** Posts and reports a failing handler once per kind of failure; returns whether the event was cancelled. */

    /**
     * A handler of a mod with a shifted deep-layer generator that draws what that pass computed (legacy y, the floor at 0): moved down by the
     * dimension's floor so it lines up with the blocks the pass placed. Only mods {@link RenderShift1122#shiftsWorldLast} names (none in the
     * generic layer): other mods with shifted generators draw live positions there (Embers' particles were 64 blocks under the ground).
     * Returns whether a matrix was pushed, to be undone by {@link #exitOwner}.
     */
    public static boolean enterOwner(Object container) {
        if (!RenderShift1122.worldLast || !(container instanceof org.kylebeep.legacyconnector.v1_12_2.LegacyModContainer1122 c)) return false;
        var level = Minecraft.getInstance().level;
        if (level == null || level.getMinBuildHeight() >= 0 || !RenderShift1122.shiftsWorldLast(c.getModId(),
                org.kylebeep.legacyconnector.v1_12_2.bridge.WorldGenBridge1122.hasShiftedGenerator(c.getModId()))) return false;
        RenderContext.push();
        RenderContext.translate(0, level.getMinBuildHeight(), 0);
        return true;
    }

    public static void exitOwner(boolean pushed) {
        if (pushed) RenderContext.pop();
    }

    static boolean post(Event event, String what) {
        try {
            return MinecraftForge.EVENT_BUS.post(event);
        } catch (RuntimeException | LinkageError ex) {
            org.kylebeep.legacyconnector.core.degraded.Ledgers.swallowed("1.12.2 client event " + what + " handler", null, ex);
            if (FAILURES.merge(what + ex, 1, Integer::sum) == 1) LOG.warn("A legacy {} handler failed (reported once): {}", what, ex.toString());
            return false;
        }
    }

    private static legacyconnector.v1_12_2.net.minecraft.client.Minecraft legacyMc() {
        return legacyconnector.v1_12_2.net.minecraft.client.Minecraft.getMinecraft();
    }

    private static void setCamera(net.minecraft.world.phys.Vec3 cam) {
        var manager = legacyMc().getRenderManager();
        if (manager != null) manager.setRenderPosition(cam.x, cam.y, cam.z);
        legacyconnector.v1_12_2.net.minecraft.client.renderer.tileentity.TileEntityRendererDispatcher.staticPlayerX = cam.x;
        legacyconnector.v1_12_2.net.minecraft.client.renderer.tileentity.TileEntityRendererDispatcher.staticPlayerY = cam.y;
        legacyconnector.v1_12_2.net.minecraft.client.renderer.tileentity.TileEntityRendererDispatcher.staticPlayerZ = cam.z;
    }

    // ---------------------------------------------------------------- HUD

    /** 1.12's renderGameOverlay (and its events) was skipped while the HUD is hidden (F1). */
    private static boolean hudShown() {
        return org.kylebeep.legacyconnector.core.client.HudShown.now();
    }

    /** Whether a mod listens to this phase of the HUD's events: most listen to one, and each of the game's layers asks for both. */
    static boolean wantsHud(Class<? extends RenderGameOverlayEvent> phase) {
        return hudShown() && wants(phase);
    }

    private static RenderGameOverlayEvent root(float partial) {
        return new RenderGameOverlayEvent(partial, new ScaledResolution(legacyMc()));
    }

    /** GuiIngameForge.renderHelmet for an item of the layer: drawn with blending on, not while the HUD is hidden. */
    static void helmetOverlay(net.minecraft.world.item.ItemStack worn, GuiGraphics graphics, float partial) {
        if (!hudShown()) return;
        var stack = org.kylebeep.legacyconnector.v1_12_2.bridge.Stacks1122.fromModern(worn);
        if (stack == null || stack.isEmpty()) return;
        RenderContext.beginGui(graphics);
        try {
            legacyconnector.v1_12_2.net.minecraft.client.renderer.GlStateManager.enableBlend();
            legacyconnector.v1_12_2.net.minecraft.client.renderer.GlStateManager.blendFunc(770, 771);
            stack.getItem().renderHelmetOverlay(stack, legacyconnector.v1_12_2.net.minecraft.client.Minecraft.mcc$get$player(legacyMc()),
                    new ScaledResolution(legacyMc()), partial);
        } catch (RuntimeException | LinkageError ex) {
            org.kylebeep.legacyconnector.core.degraded.Ledgers.swallowed("1.12.2 helmet overlay", null, ex);
            if (FAILURES.merge("helmet " + ex, 1, Integer::sum) == 1) {
                LOG.warn("The helmet overlay of {} failed (reported once): {}", stack.getItem().getClass().getName(), ex.toString());
            }
        } finally {
            RenderContext.end();
        }
    }

    private static void onHudPre(net.minecraftforge.client.event.RenderGuiEvent.Pre e) {
        GuiIngameForge.left_height = 39;
        GuiIngameForge.right_height = 39;
        if (Hud1122.inUse()) return; // 1.12.2's event came from the game's HUD: only when the mod's draws that ({@link Hud1122#drawAll})
        if (hudStart(e.getGuiGraphics(), e.getPartialTick())) e.setCanceled(true);
    }

    /** What GuiIngameForge.renderGameOverlay began with; true when a handler leaves the HUD out. */
    static boolean hudStart(GuiGraphics graphics, float partial) {
        GuiIngameForge.left_height = 39;
        GuiIngameForge.right_height = 39;
        if (!wantsHud(RenderGameOverlayEvent.Pre.class)) return false;
        RenderContext.beginGui(graphics);
        try {
            return post(new RenderGameOverlayEvent.Pre(root(partial), ElementType.ALL), "HUD");
        } finally {
            RenderContext.end();
        }
    }

    /** 1.12.2 ended the render tick whether or not a handler left the HUD out; without the HUD nothing else posts it. */
    private static void onHudLeftOut(net.minecraftforge.client.event.RenderGuiEvent.Pre e) {
        if (e.isCanceled()) endFrame(e.getGuiGraphics(), e.getPartialTick());
    }

    /** The end of the render tick; with a screen open it comes in that screen's drawing instead (ScreenEvents1122). */
    private static void endFrame(GuiGraphics graphics, float partial) {
        if (Minecraft.getInstance().screen != null) return;
        RenderContext.beginGui(graphics);
        try {
            org.kylebeep.legacyconnector.v1_12_2.bridge.EventBridge1122.renderTickEnd(partial);
        } finally {
            RenderContext.end();
        }
    }

    private static void onHudPost(net.minecraftforge.client.event.RenderGuiEvent.Post e) {
        float partial = e.getPartialTick();
        if (!Hud1122.wasOwn()) hudEnd(e.getGuiGraphics(), partial);
        raised(e.getGuiGraphics(), () -> endFrame(e.getGuiGraphics(), partial));
    }

    private static void raised(GuiGraphics graphics, Runnable drawing) {
        var pose = graphics.pose();
        pose.pushPose();
        pose.translate(0, 0, LEGACY_OVERLAY_Z);
        try {
            drawing.run();
        } finally {
            pose.popPose();
        }
    }

    /** What GuiIngameForge.renderGameOverlay ended with: the HUD text and its events. */
    static void hudEnd(GuiGraphics graphics, float partial) {
        raised(graphics, () -> {
            // 1.12 posted the HUD text every frame and drew what handlers added (on top of the debug screen's lines when it was open)
            if (wantsHud(RenderGameOverlayEvent.Text.class) && !Minecraft.getInstance().options.renderDebug) {
                ArrayList<String> left = new ArrayList<>();
                ArrayList<String> right = new ArrayList<>();
                RenderContext.beginGui(graphics);
                boolean cancelled;
                try {
                    cancelled = post(new RenderGameOverlayEvent.Text(root(partial), left, right), "HUD text");
                } finally {
                    RenderContext.end();
                }
                if (!cancelled) drawText(graphics, left, right);
            }
            if (!wantsHud(RenderGameOverlayEvent.Post.class)) return;
            RenderContext.beginGui(graphics);
            try {
                // GuiIngameForge.renderHUDText ended with post(TEXT) after the text lines; HUD overlays that draw below the hotbar
                // (the spell name under a wand) listen for exactly that element
                post(new RenderGameOverlayEvent.Post(root(partial), ElementType.TEXT), "HUD");
                post(new RenderGameOverlayEvent.Post(root(partial), ElementType.ALL), "HUD");
            } finally {
                RenderContext.end();
            }
        });
    }

    private static void drawText(GuiGraphics graphics, List<String> left, List<String> right) {
        var font = Minecraft.getInstance().font;
        int width = graphics.guiWidth();
        int top = 2;
        for (String line : left) {
            if (line != null && !line.isEmpty()) graphics.drawString(font, line, 2, top, 0xE0E0E0);
            top += font.lineHeight;
        }
        top = 2;
        for (String line : right) {
            if (line != null && !line.isEmpty()) graphics.drawString(font, line, width - 2 - font.width(line), top, 0xE0E0E0);
            top += font.lineHeight;
        }
    }

    /** GuiIngameForge's switches: an element turned off is not drawn. */
    private static boolean switchedOff(ElementType type) {
        return switch (type) {
            case CROSSHAIRS -> !GuiIngameForge.renderCrosshairs;
            case HOTBAR -> !GuiIngameForge.renderHotbar;
            case HEALTH -> !GuiIngameForge.renderHealth;
            case ARMOR -> !GuiIngameForge.renderArmor;
            case FOOD -> !GuiIngameForge.renderFood;
            case AIR -> !GuiIngameForge.renderAir;
            case EXPERIENCE -> !GuiIngameForge.renderExperiance;
            case HEALTHMOUNT -> !GuiIngameForge.renderHealthMount;
            case JUMPBAR -> !GuiIngameForge.renderJumpBar;
            case BOSSHEALTH -> !GuiIngameForge.renderBossHealth;
            case HELMET -> !GuiIngameForge.renderHelmet;
            default -> false;
        };
    }

    /** GuiIngameForge only posted the survival elements when they were drawn for the game mode. */
    private static boolean drawnForMode(ElementType type) {
        var gameMode = Minecraft.getInstance().gameMode;
        if (gameMode == null) return true;
        return switch (type) {
            case HEALTH, ARMOR, FOOD, AIR -> gameMode.canHurtPlayer();
            // posted in every game mode (only the bar itself was survival-only), unless the jump bar of a ridden horse took its place: mods draw
            // their own HUD on it (Techguns' ammo and armor display listens for EXPERIENCE and showed nothing in creative)
            case EXPERIENCE -> Minecraft.getInstance().player == null || Minecraft.getInstance().player.jumpableVehicle() == null;
            default -> true;
        };
    }

    /** Handlers that replace an element draw from the icon sheet without binding it (LegacyHudIcons); bound through 1.12.2's own texture manager. */
    private static void bindIcons(ResourceLocation layer) {
        if (!org.kylebeep.legacyconnector.core.client.LegacyHudIcons.drawnFromIcons(layer)) return;
        try {
            legacyMc().getTextureManager().bindTexture(GuiIngameForge.ICONS);
        } catch (RuntimeException | LinkageError ex) {
            // no sheet: the handler draws from what is bound
        }
    }

    private static void onLayerPre(net.minecraftforge.client.event.RenderGuiOverlayEvent.Pre e) {
        if (Hud1122.leavesOut(e.getOverlay().id())) return;
        ElementType type = LAYERS.get(e.getOverlay().id());
        // an element a mod's HUD draws itself, with its events
        if ((type == null || !switchedOff(type)) && HudElements1122.replaces(legacyMc().ingameGUI, e.getOverlay().id(), e.getGuiGraphics(), hudShown() && (type == null || drawnForMode(type)))) {
            e.setCanceled(true);
            return;
        }
        if (type == null) return;
        if (e.getOverlay().id().equals(VanillaGuiOverlay.SCOREBOARD.id()) && !GuiIngameForge.renderObjective) {
            e.setCanceled(true);
            return;
        }
        if (switchedOff(type)) {
            e.setCanceled(true);
            return;
        }
        if (!wantsHud(RenderGameOverlayEvent.Pre.class) || !drawnForMode(type)) {
            if (type == ElementType.CROSSHAIRS && hudShown() && HudElements1122.hidesCrosshair(legacyMc().ingameGUI)) e.setCanceled(true);
            return;
        }
        RenderContext.beginGui(e.getGuiGraphics());
        try {
            bindIcons(e.getOverlay().id());
            var root = root(e.getPartialTick());
            if (post(new RenderGameOverlayEvent.Pre(root, type), "HUD")) e.setCanceled(true);
            else if (type == ElementType.CROSSHAIRS && HudElements1122.hidesCrosshair(legacyMc().ingameGUI)) {
                e.setCanceled(true);
                post(new RenderGameOverlayEvent.Post(root, type), "HUD"); // the element's events come with or without a crosshair
            }
        } finally {
            RenderContext.end();
        }
    }

    private static void onLayerPost(net.minecraftforge.client.event.RenderGuiOverlayEvent.Post e) {
        if (Hud1122.leavesOut(e.getOverlay().id())) return;
        ElementType type = LAYERS.get(e.getOverlay().id());
        if (type == null) return;
        countRow(type);
        if (!wantsHud(RenderGameOverlayEvent.Post.class) || !drawnForMode(type)) return;
        RenderContext.beginGui(e.getGuiGraphics());
        try {
            if (type != ElementType.EXPERIENCE) bindIcons(e.getOverlay().id()); // the level number left the font bound
            post(new RenderGameOverlayEvent.Post(root(e.getPartialTick()), type), "HUD");
        } finally {
            RenderContext.end();
        }
    }

    /** GuiIngameForge added the room of each status row to {@code left_height}/{@code right_height} before the row's Post event; the modern layers do not. */
    static void countRow(ElementType type) {
        var player = Minecraft.getInstance().player;
        var gameMode = Minecraft.getInstance().gameMode;
        if (player == null || gameMode == null || !gameMode.canHurtPlayer()) return;
        switch (type) {
            case HEALTH -> GuiIngameForge.left_height += org.kylebeep.legacyconnector.core.client.LegacyHudRows.health(player);
            case ARMOR -> GuiIngameForge.left_height += org.kylebeep.legacyconnector.core.client.LegacyHudRows.ARMOR;
            case FOOD -> GuiIngameForge.right_height += org.kylebeep.legacyconnector.core.client.LegacyHudRows.food(player);
            case HEALTHMOUNT -> GuiIngameForge.right_height += org.kylebeep.legacyconnector.core.client.LegacyHudRows.mountHealth(player);
            case AIR -> GuiIngameForge.right_height += org.kylebeep.legacyconnector.core.client.LegacyHudRows.air(player);
            default -> {
            }
        }
    }

    /** With the debug screen open the HUD text is its lines: handlers add to or change them. */
    private static void onDebugText(net.minecraftforge.client.event.CustomizeGuiOverlayEvent.DebugText e) {
        if (!wants(RenderGameOverlayEvent.Text.class)) return;
        ArrayList<String> left = new ArrayList<>(e.getLeft());
        ArrayList<String> right = new ArrayList<>(e.getRight());
        RenderContext.beginGui(e.getGuiGraphics());
        try {
            if (post(new RenderGameOverlayEvent.Text(root(e.getPartialTick()), left, right), "HUD text")) {
                left.clear();
                right.clear();
            }
        } finally {
            RenderContext.end();
        }
        e.getLeft().clear();
        e.getLeft().addAll(left);
        e.getRight().clear();
        e.getRight().addAll(right);
    }

    private static void onChatPosition(net.minecraftforge.client.event.CustomizeGuiOverlayEvent.Chat e) {
        if (!wants(RenderGameOverlayEvent.Chat.class)) return;
        // 1.12.2 names the place 48 above the bottom edge, from which its chat goes 8 down; the modern one names the lower edge of the lines
        var legacy = new RenderGameOverlayEvent.Chat(root(e.getPartialTick()), e.getPosX(), e.getPosY() - 8);
        post(legacy, "chat position");
        e.setPosX(legacy.getPosX());
        e.setPosY(legacy.getPosY() + 8);
    }

    private static void onBossBar(net.minecraftforge.client.event.CustomizeGuiOverlayEvent.BossEventProgress e) {
        if (!wants(RenderGameOverlayEvent.BossInfo.class)) return;
        var legacy = new RenderGameOverlayEvent.BossInfo(root(e.getPartialTick()), ElementType.BOSSINFO,
                legacyconnector.v1_12_2.net.minecraft.client.gui.BossInfoClient.mcc$of(e.getBossEvent()), e.getX(), e.getY(),
                e.getIncrement());
        RenderContext.beginGui(e.getGuiGraphics());
        try {
            if (post(legacy, "boss bar")) e.setCanceled(true);
        } finally {
            RenderContext.end();
        }
        e.setIncrement(legacy.getIncrement());
    }

    // ---------------------------------------------------------------- world rendering

    private static void onStage(net.minecraftforge.client.event.RenderLevelStageEvent e) {
        if (e.getStage() == net.minecraftforge.client.event.RenderLevelStageEvent.Stage.AFTER_SKY) {
            setCamera(e.getCamera().getPosition());
            LegacyDimensionEffects1122.lowerSky(e);
            return;
        }
        if (e.getStage() != net.minecraftforge.client.event.RenderLevelStageEvent.Stage.AFTER_LEVEL || !wants(RenderWorldLastEvent.class)) return;
        float partial = e.getPartialTick();
        drawFromFeet(e.getCamera(), partial, () -> {
            RenderShift1122.worldLast = true;
            try {
                post(new RenderWorldLastEvent(legacyconnector.v1_12_2.net.minecraft.client.Minecraft.mcc$get$renderGlobal(legacyMc()), partial), "RenderWorldLastEvent");
            } finally {
                RenderShift1122.worldLast = false;
            }
        });
    }

    /** Runs a legacy world drawing of a late level stage (AFTER_WEATHER, AFTER_LEVEL) in 1.12's frame: turned to the camera, from the view entity's feet. */
    public static void drawFromFeet(net.minecraft.client.Camera camera, float partial, Runnable draw) {
        Minecraft mc = Minecraft.getInstance();
        var cam = camera.getPosition();
        // 1.12 drew RenderWorldLastEvent relative to the view entity's interpolated feet (the camera transform held the eye height and the third-person
        // distance), and handlers subtract that position themselves (Techguns' particles take lastTickPos + (pos - lastTickPos) * partial):
        // relative to the eye, everything they drew was an eye height too high
        var origin = renderOrigin(camera, partial);
        setCamera(origin);
        var manager = legacyMc().getRenderManager();
        double[] saved = {Particle.interpPosX, Particle.interpPosY, Particle.interpPosZ};
        Particle.interpPosX = origin.x;
        Particle.interpPosY = origin.y;
        Particle.interpPosZ = origin.z;
        if (manager != null) {
            manager.viewerPosX = origin.x;
            manager.viewerPosY = origin.y;
            manager.viewerPosZ = origin.z;
        }
        var buffers = mc.renderBuffers().bufferSource();
        // turned to the camera (rebuilt: Forge 1.20.1's AFTER_LEVEL pose stack holds no camera rotation), from the legacy origin
        org.kylebeep.legacyconnector.v1_7_10.client.RenderContext.pushIdentityModelView();
        var pose = org.kylebeep.legacyconnector.v1_7_10.client.RenderContext.afterLevelPose(camera);
        pose.translate(origin.x - cam.x, origin.y - cam.y, origin.z - cam.z);
        RenderContext.beginWorld(pose, buffers, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        RenderContext.disableLightmap(); // as 1.12 had it here (EntityRenderer.disableLightmap after the particles, lighting off after the last entities)
        RenderContext.setCull(true); // renderWorldPass had enabled GL_CULL_FACE again before dispatchRenderLast (see RenderEvents1710.worldLast)
        try {
            org.kylebeep.legacyconnector.client.WorldLastDepth.draw(() -> {
                try {
                    RenderShift1122.worldLast = true;
                    post(new RenderWorldLastEvent(legacyconnector.v1_12_2.net.minecraft.client.Minecraft.mcc$get$renderGlobal(legacyMc()), partial), "RenderWorldLastEvent");
                } finally {
                    RenderShift1122.worldLast = false;
                }
            }, () -> {
                RenderContext.end();
                buffers.endBatch();
                org.kylebeep.legacyconnector.v1_7_10.client.RenderContext.popIdentityModelView();
            });
        } finally {
            setCamera(cam);
            Particle.interpPosX = saved[0];
            Particle.interpPosY = saved[1];
            Particle.interpPosZ = saved[2];
        }
    }

    private static void onHighlight(net.minecraftforge.client.event.RenderHighlightEvent.Block e) {
        Minecraft mc = Minecraft.getInstance();
        if (!wants(DrawBlockHighlightEvent.class) || mc.player == null) return;
        if (!(EntityBridge1122.wrap(mc.player) instanceof legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer player)) return;
        var legacy = new DrawBlockHighlightEvent(legacyconnector.v1_12_2.net.minecraft.client.Minecraft.mcc$get$renderGlobal(legacyMc()), player,
                legacyconnector.v1_12_2.net.minecraft.util.math.RayTraceResult.mcc$of(e.getTarget()), 0, e.getPartialTick());
        setCamera(e.getCamera().getPosition());
        // the pose is at the camera; 1.12 handlers draw relative to the player's feet (player.lastTickPosY + ..., drawSelectionBox's own offset) in a
        // frame whose camera sits an eye height above that origin, so the pose moves to the feet (the outline floated one eye height too high)
        double[] feet = relative(mc.player, e.getPartialTick());
        var cam = e.getCamera().getPosition();
        var pose = e.getPoseStack();
        pose.pushPose();
        pose.translate(feet[0], feet[1], feet[2]);
        // The last block entity's batch is usually still pending here. A handler changes the real GL state first (Thermal Dynamics' cover and
        // servo previews switch the depth mask off) and its first draw then flushed that batch under it: strongboxes turned see-through (#311)
        if (e.getMultiBufferSource() instanceof net.minecraft.client.renderer.MultiBufferSource.BufferSource pending) pending.endLastBatch();
        // a handler that reads the render position (staticPlayerX/Y/Z, viewerPos) is in that frame too
        setCamera(new net.minecraft.world.phys.Vec3(cam.x + feet[0], cam.y + feet[1], cam.z + feet[2]));
        RenderContext.beginWorld(pose, e.getMultiBufferSource(), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        RenderContext.disableLightmap(); // 1.12 switched both off right before the outline
        try {
            if (post(legacy, "block highlight")) e.setCanceled(true);
        } finally {
            RenderContext.end();
            pose.popPose();
            setCamera(cam);
        }
    }

    /** A block whose mod overrides {@code getSelectedBoundingBox}: the outline is that box, as 1.12 drew it (the modern one is the shape). */
    private static void onSelectedBox(net.minecraftforge.client.event.RenderHighlightEvent.Block e) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        var pos = e.getTarget().getBlockPos();
        var state = mc.level.getBlockState(pos);
        if (!(state.getBlock() instanceof org.kylebeep.legacyconnector.v1_12_2.adapter.Legacy1122BlockHostBase host)) return;
        var box = host.mcc$core().mcc$selectedBox(state, mc.level, pos);
        if (box == null) return;
        var cam = e.getCamera().getPosition();
        net.minecraft.client.renderer.LevelRenderer.renderLineBox(e.getPoseStack(), e.getMultiBufferSource().getBuffer(net.minecraft.client.renderer.RenderType.lines()),
                box.move(-cam.x, -cam.y, -cam.z), 0.0F, 0.0F, 0.0F, 0.4F);
        e.setCanceled(true);
    }

    /** The entity's position relative to the camera, as 1.12's renderers got it. */
    private static double[] relative(net.minecraft.world.entity.Entity entity, float partial) {
        var cam = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        return new double[] {net.minecraft.util.Mth.lerp(partial, entity.xo, entity.getX()) - cam.x,
                net.minecraft.util.Mth.lerp(partial, entity.yo, entity.getY()) - cam.y, net.minecraft.util.Mth.lerp(partial, entity.zo, entity.getZ()) - cam.z};
    }

    /**
     * Where 1.12 had its GL origin while it drew the world: the view entity's interpolated position (the camera transform held the eye height
     * and the third-person distance). Handlers subtract that position themselves (Techguns' particles, LucraftCore's trail lines), so relative
     * to the camera everything they drew was an eye height too high, and behind the camera in third person.
     */
    private static net.minecraft.world.phys.Vec3 renderOrigin(net.minecraft.client.Camera camera, float partial) {
        var viewer = camera.getEntity();
        if (viewer == null) return camera.getPosition();
        return new net.minecraft.world.phys.Vec3(net.minecraft.util.Mth.lerp(partial, viewer.xOld, viewer.getX()),
                net.minecraft.util.Mth.lerp(partial, viewer.yOld, viewer.getY()), net.minecraft.util.Mth.lerp(partial, viewer.zOld, viewer.getZ()));
    }

    /**
     * The frame of an entity render event: the legacy origin with the camera statics on it, the entity's position {@code at} relative to
     * it and a pose there. Closing puts the statics back.
     */
    private record EntityFrame(double[] at, com.mojang.blaze3d.vertex.PoseStack pose, net.minecraft.world.phys.Vec3 before, double[] viewer)
            implements AutoCloseable {
        static EntityFrame open(com.mojang.blaze3d.vertex.PoseStack pose, net.minecraft.world.entity.Entity entity, float partial) {
            var origin = renderOrigin(Minecraft.getInstance().gameRenderer.getMainCamera(), partial);
            double[] at = {net.minecraft.util.Mth.lerp(partial, entity.xOld, entity.getX()) - origin.x,
                    net.minecraft.util.Mth.lerp(partial, entity.yOld, entity.getY()) - origin.y,
                    net.minecraft.util.Mth.lerp(partial, entity.zOld, entity.getZ()) - origin.z};
            var before = new net.minecraft.world.phys.Vec3(
                    legacyconnector.v1_12_2.net.minecraft.client.renderer.tileentity.TileEntityRendererDispatcher.staticPlayerX,
                    legacyconnector.v1_12_2.net.minecraft.client.renderer.tileentity.TileEntityRendererDispatcher.staticPlayerY,
                    legacyconnector.v1_12_2.net.minecraft.client.renderer.tileentity.TileEntityRendererDispatcher.staticPlayerZ);
            var manager = legacyMc().getRenderManager();
            double[] viewer = manager == null ? null : new double[] {manager.viewerPosX, manager.viewerPosY, manager.viewerPosZ};
            setCamera(origin);
            if (manager != null) {
                manager.viewerPosX = origin.x;
                manager.viewerPosY = origin.y;
                manager.viewerPosZ = origin.z;
            }
            return new EntityFrame(at, atCamera(pose, at), before, viewer);
        }

        @Override
        public void close() {
            setCamera(before);
            var manager = legacyMc().getRenderManager();
            if (manager != null && viewer != null) {
                manager.viewerPosX = viewer[0];
                manager.viewerPosY = viewer[1];
                manager.viewerPosZ = viewer[2];
            }
        }
    }

    /** A pose at the legacy origin (the modern pose is at the entity; legacy handlers translate by x/y/z themselves). */
    private static com.mojang.blaze3d.vertex.PoseStack atCamera(com.mojang.blaze3d.vertex.PoseStack pose, double[] at) {
        var out = new com.mojang.blaze3d.vertex.PoseStack();
        out.last().pose().set(pose.last().pose());
        out.last().normal().set(pose.last().normal());
        out.translate(-at[0], -at[1], -at[2]);
        return out;
    }

    /** Tracks whether {@link #onLivingPre} pushed a legacy matrix transform onto {@code e.getPoseStack()} to pop in {@link #onLivingPost}. */
    private static final java.util.ArrayDeque<Boolean> LIVING_POSE_PUSHED = new java.util.ArrayDeque<>();

    private static void onLivingPre(net.minecraftforge.client.event.RenderLivingEvent.Pre<?, ?> e) {
        if (!wants(RenderLivingEvent.Pre.class)) return;
        if (!(EntityBridge1122.wrap(e.getEntity()) instanceof legacyconnector.v1_12_2.net.minecraft.entity.EntityLivingBase living)) return;
        float partial = e.getPartialTick();
        var renderer = livingRenderer(e.getEntity(), living);
        // 1.12 posted this after RenderPlayer.setModelVisibilities had set the arm poses for the held items, and drew the model with what handlers
        // left there (Techguns raises both arms for its two-handed guns); the modern model draws the same poses
        var biped = renderer != null && (Object) renderer.getMainModel() instanceof legacyconnector.v1_12_2.net.minecraft.client.model.ModelBiped b ? b : null;
        var humanoid = e.getRenderer().getModel() instanceof net.minecraft.client.model.HumanoidModel<?> h ? h : null;
        if (biped != null && humanoid != null) {
            biped.leftArmPose = legacyPose(humanoid.leftArmPose);
            biped.rightArmPose = legacyPose(humanoid.rightArmPose);
        }
        var frame = EntityFrame.open(e.getPoseStack(), e.getEntity(), partial);
        double[] at = frame.at();
        var cam = frame.pose();
        var before = new org.joml.Matrix4f(cam.last().pose());
        org.joml.Matrix4f left;
        org.joml.Matrix3f leftNormal;
        if (renderer != null) org.kylebeep.legacyconnector.core.client.LegacyShadows.remember(renderer, renderer.mcc$shadowSize());
        RenderContext.beginWorld(cam, e.getMultiBufferSource(), e.getPackedLight(), OverlayTexture.NO_OVERLAY);
        try (frame) {
            boolean canceled = post(new RenderLivingEvent.Pre<>(living, renderer, partial, at[0], at[1], at[2]), "living render");
            // also for a canceled render: the shadow is drawn apart from the model, as 1.12 drew it
            if (renderer != null) org.kylebeep.legacyconnector.core.client.LegacyShadows.forward(e.getRenderer(), renderer, renderer.mcc$shadowSize());
            if (canceled) {
                e.setCanceled(true);
                return;
            }
            // what the Pre handlers left, read before RenderContext.end(), which pops every matrix a handler left pushed
            left = new org.joml.Matrix4f(cam.last().pose());
            leftNormal = new org.joml.Matrix3f(cam.last().normal());
        } finally {
            RenderContext.end();
        }
        // Forward any matrix transform a RenderLivingEvent.Pre handler left on the stack (e.g. GlStateManager.pushMatrix + scale/translate
        // for entity resizing) onto the modern PoseStack, and pop it in onLivingPost.
        boolean pushed = !left.equals(before, 1e-5f);
        if (pushed) {
            e.getPoseStack().pushPose();
            e.getPoseStack().last().pose().set(left).translate((float) at[0], (float) at[1], (float) at[2]);
            e.getPoseStack().last().normal().set(leftNormal);
        }
        LIVING_POSE_PUSHED.push(pushed);
        if (biped != null && humanoid != null) {
            if (biped.leftArmPose != legacyPose(humanoid.leftArmPose)) humanoid.leftArmPose = modernPose(biped.leftArmPose);
            if (biped.rightArmPose != legacyPose(humanoid.rightArmPose)) humanoid.rightArmPose = modernPose(biped.rightArmPose);
        }
    }

    /**
     * The legacy renderer handed to RenderLivingEvent: a player's skin renderer, a legacy entity's own renderer, or null for a modern entity
     * the legacy side has no renderer of (handlers read {@code event.getRenderer().getMainModel()}; null made Techguns' handler throw).
     */
    private static legacyconnector.v1_12_2.net.minecraft.client.renderer.entity.RenderLivingBase<legacyconnector.v1_12_2.net.minecraft.entity.EntityLivingBase> livingRenderer(
            net.minecraft.world.entity.LivingEntity entity, legacyconnector.v1_12_2.net.minecraft.entity.EntityLivingBase living) {
        Object found;
        if (entity instanceof net.minecraft.world.entity.player.Player player) {
            found = playerRenderer(player);
        } else {
            var manager = legacyMc().getRenderManager();
            if (manager == null) return null;
            try {
                found = manager.getEntityRenderObject(living);
                // a vanilla mob (drawn by its modern renderer): the shim's vanilla legacy renderer, as 1.12 handed it (Techguns' bio and laser
                // deaths cancel the event and draw the mob's main model themselves; without a renderer the dying mob vanished)
                if (!(found instanceof legacyconnector.v1_12_2.net.minecraft.client.renderer.entity.RenderLivingBase<?>)) {
                    Object vanilla = manager.getEntityClassRenderObject(living.getClass());
                    if (vanilla instanceof legacyconnector.v1_12_2.net.minecraft.client.renderer.entity.RenderLivingBase<?>) found = vanilla;
                }
            } catch (RuntimeException | LinkageError ex) {
                return null;
            }
        }
        @SuppressWarnings("unchecked")
        var r = found instanceof legacyconnector.v1_12_2.net.minecraft.client.renderer.entity.RenderLivingBase<?> l
                ? (legacyconnector.v1_12_2.net.minecraft.client.renderer.entity.RenderLivingBase<legacyconnector.v1_12_2.net.minecraft.entity.EntityLivingBase>) l : null;
        return r;
    }

    /** A modern arm pose as 1.12 knew it (the poses 1.12 did not have hold an item). */
    static legacyconnector.v1_12_2.net.minecraft.client.model.ModelBiped.ArmPose legacyPose(net.minecraft.client.model.HumanoidModel.ArmPose pose) {
        if (pose == null) return legacyconnector.v1_12_2.net.minecraft.client.model.ModelBiped.ArmPose.EMPTY;
        return switch (pose.name()) {
            case "EMPTY" -> legacyconnector.v1_12_2.net.minecraft.client.model.ModelBiped.ArmPose.EMPTY;
            case "BLOCK" -> legacyconnector.v1_12_2.net.minecraft.client.model.ModelBiped.ArmPose.BLOCK;
            case "BOW_AND_ARROW" -> legacyconnector.v1_12_2.net.minecraft.client.model.ModelBiped.ArmPose.BOW_AND_ARROW;
            default -> legacyconnector.v1_12_2.net.minecraft.client.model.ModelBiped.ArmPose.ITEM;
        };
    }

    static net.minecraft.client.model.HumanoidModel.ArmPose modernPose(legacyconnector.v1_12_2.net.minecraft.client.model.ModelBiped.ArmPose pose) {
        if (pose == null) return net.minecraft.client.model.HumanoidModel.ArmPose.EMPTY;
        return switch (pose) {
            case EMPTY -> net.minecraft.client.model.HumanoidModel.ArmPose.EMPTY;
            case ITEM -> net.minecraft.client.model.HumanoidModel.ArmPose.ITEM;
            case BLOCK -> net.minecraft.client.model.HumanoidModel.ArmPose.BLOCK;
            case BOW_AND_ARROW -> net.minecraft.client.model.HumanoidModel.ArmPose.BOW_AND_ARROW;
        };
    }

    /** The entity whose RenderLivingEvent.Specials.Pre was posted and not cancelled, until its Post (render thread only). */
    private static net.minecraft.world.entity.LivingEntity specialsOpen;

    /**
     * RenderLivingEvent.Specials.Pre, which 1.12's renderName posted after the model for every living entity, whether or not it had a tag to show: a
     * handler that cancels it hides the name tag. Post follows in {@link #onLivingPost}. The legacy renderer of a mod's own entity posts both itself.
     */
    private static void onNameTag(net.minecraftforge.client.event.RenderNameTagEvent e) {
        specialsOpen = null;
        if (!(e.getEntity() instanceof net.minecraft.world.entity.LivingEntity entity)
                || !(e.getEntityRenderer() instanceof net.minecraft.client.renderer.entity.LivingEntityRenderer<?, ?>)) return;
        boolean pre = wants(RenderLivingEvent.Specials.Pre.class);
        if (!pre && !wants(RenderLivingEvent.Specials.Post.class)) return;
        boolean hidden = false;
        if (pre && EntityBridge1122.wrap(entity) instanceof legacyconnector.v1_12_2.net.minecraft.entity.EntityLivingBase living) {
            var frame = EntityFrame.open(e.getPoseStack(), entity, e.getPartialTick());
            double[] at = frame.at();
            RenderContext.beginWorld(frame.pose(), e.getMultiBufferSource(), e.getPackedLight(), OverlayTexture.NO_OVERLAY);
            try (frame) {
                hidden = post(new RenderLivingEvent.Specials.Pre<>(living, livingRenderer(entity, living), at[0], at[1], at[2]), "living specials");
            } finally {
                RenderContext.end();
            }
        }
        if (hidden) e.setResult(net.minecraftforge.eventbus.api.Event.Result.DENY);
        else specialsOpen = entity;
    }

    private static void onLivingPost(net.minecraftforge.client.event.RenderLivingEvent.Post<?, ?> e) {
        boolean specials = specialsOpen == e.getEntity() && wants(RenderLivingEvent.Specials.Post.class);
        specialsOpen = null;
        if (!LIVING_POSE_PUSHED.isEmpty() && Boolean.TRUE.equals(LIVING_POSE_PUSHED.pop())) {
            e.getPoseStack().popPose();
        }
        if (!specials && !wants(RenderLivingEvent.Post.class)) return;
        if (!(EntityBridge1122.wrap(e.getEntity()) instanceof legacyconnector.v1_12_2.net.minecraft.entity.EntityLivingBase living)) return;
        float partial = e.getPartialTick();
        var frame = EntityFrame.open(e.getPoseStack(), e.getEntity(), partial);
        double[] at = frame.at();
        RenderContext.beginWorld(frame.pose(), e.getMultiBufferSource(), e.getPackedLight(), OverlayTexture.NO_OVERLAY);
        try (frame) {
            var renderer = livingRenderer(e.getEntity(), living);
            if (specials) post(new RenderLivingEvent.Specials.Post<>(living, renderer, at[0], at[1], at[2]), "living specials");
            post(new RenderLivingEvent.Post<>(living, renderer, partial, at[0], at[1], at[2]), "living render");
        } finally {
            RenderContext.end();
        }
    }

    /** The legacy renderer of a player's skin model ("default" or "slim"). */
    private static legacyconnector.v1_12_2.net.minecraft.client.renderer.entity.RenderPlayer playerRenderer(net.minecraft.world.entity.player.Player player) {
        var manager = legacyMc().getRenderManager();
        if (manager == null) return null;
        String type = player instanceof net.minecraft.client.player.AbstractClientPlayer p
                && "slim".equals(p.getModelName()) ? "slim" : "default";
        try {
            return manager.getSkinMap().get(type);
        } catch (RuntimeException | LinkageError e) {
            return null;
        }
    }

    private static void onPlayerPre(net.minecraftforge.client.event.RenderPlayerEvent.Pre e) {
        if (!wants(RenderPlayerEvent.Pre.class) && !wants(RenderPlayerEvent.Specials.Pre.class)) {
            // the legacy model keeps what a Post handler hid for the next player drawn (a mask that covers the head)
            if ((wants(RenderPlayerEvent.Post.class) || wants(RenderPlayerEvent.Specials.Post.class)) && (Object) playerRenderer(e.getEntity()) instanceof
                    legacyconnector.v1_12_2.net.minecraft.client.renderer.entity.RenderPlayer kept && (Object) kept.getMainModel() instanceof legacyconnector.v1_12_2.net.minecraft.client.model.ModelBiped biped) {
                hideParts(biped, e.getRenderer().getModel());
            }
            return;
        }
        if (!(EntityBridge1122.wrap(e.getEntity()) instanceof legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer player)) return;
        float partial = e.getPartialTick();
        var renderer = playerRenderer(e.getEntity());
        if (renderer != null) org.kylebeep.legacyconnector.core.client.LegacyShadows.remember(renderer, renderer.mcc$shadowSize());
        var frame = EntityFrame.open(e.getPoseStack(), e.getEntity(), partial);
        double[] at = frame.at();
        RenderContext.beginWorld(frame.pose(), e.getMultiBufferSource(), e.getPackedLight(), OverlayTexture.NO_OVERLAY);
        try (frame) {
            boolean canceled = post(new RenderPlayerEvent.Pre(player, renderer, partial, at[0], at[1], at[2]), "player render");
            if (renderer != null) org.kylebeep.legacyconnector.core.client.LegacyShadows.forward(e.getRenderer(), renderer, renderer.mcc$shadowSize());
            if (canceled) {
                e.setCanceled(true);
                return;
            }
            if (renderer != null && (Object) renderer.getMainModel() instanceof legacyconnector.v1_12_2.net.minecraft.client.model.ModelBiped biped) {
                hideParts(biped, e.getRenderer().getModel());
            }
            if (wants(RenderPlayerEvent.Specials.Pre.class)) post(new RenderPlayerEvent.Specials.Pre(player, renderer, partial), "player specials");
        } finally {
            RenderContext.end();
        }
    }

    /**
     * Parts a {@code RenderPlayerEvent.Pre} handler hid with {@code isHidden} or by an offset out of sight. ({@code showModel} does not count: 1.12.2's
     * RenderPlayer set it for every part after the event.)
     */
    private static void hideParts(legacyconnector.v1_12_2.net.minecraft.client.model.ModelBiped legacy, net.minecraft.client.model.PlayerModel<?> model) {
        if (gone(legacy.bipedHead)) model.head.visible = false;
        if (gone(legacy.bipedHeadwear)) model.hat.visible = false;
        if (gone(legacy.bipedBody)) model.body.visible = model.jacket.visible = false;
        if (gone(legacy.bipedRightArm)) model.rightArm.visible = model.rightSleeve.visible = false;
        if (gone(legacy.bipedLeftArm)) model.leftArm.visible = model.leftSleeve.visible = false;
        if (gone(legacy.bipedRightLeg)) model.rightLeg.visible = model.rightPants.visible = false;
        if (gone(legacy.bipedLeftLeg)) model.leftLeg.visible = model.leftPants.visible = false;
    }

    private static boolean gone(legacyconnector.v1_12_2.net.minecraft.client.model.ModelRenderer part) {
        return part != null && (part.isHidden || org.kylebeep.legacyconnector.client.LegacyArmorPose.outOfSight(part.offsetX, part.offsetY, part.offsetZ));
    }

    private static void onPlayerPost(net.minecraftforge.client.event.RenderPlayerEvent.Post e) {
        if (!wants(RenderPlayerEvent.Post.class) && !wants(RenderPlayerEvent.Specials.Post.class)) return;
        if (!(EntityBridge1122.wrap(e.getEntity()) instanceof legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer player)) return;
        float partial = e.getPartialTick();
        var renderer = playerRenderer(e.getEntity());
        var frame = EntityFrame.open(e.getPoseStack(), e.getEntity(), partial);
        double[] at = frame.at();
        RenderContext.beginWorld(frame.pose(), e.getMultiBufferSource(), e.getPackedLight(), OverlayTexture.NO_OVERLAY);
        try (frame) {
            if (wants(RenderPlayerEvent.Specials.Post.class)) post(new RenderPlayerEvent.Specials.Post(player, renderer, partial), "player specials");
            post(new RenderPlayerEvent.Post(player, renderer, partial, at[0], at[1], at[2]), "player render");
        } finally {
            RenderContext.end();
        }
    }

    private static long frame;
    private static long handFrame = -1;
    private static boolean handCanceled;

    /** RenderHandEvent once per frame (its answer holds for both hands), then RenderSpecificHandEvent for each hand. */
    private static void onHand(net.minecraftforge.client.event.RenderHandEvent e) {
        if (handFrame != frame) {
            handFrame = frame;
            handCanceled = false;
            if (wants(RenderHandEvent.class)) {
                RenderContext.beginWorld(e.getPoseStack(), e.getMultiBufferSource(), e.getPackedLight(), OverlayTexture.NO_OVERLAY);
                RenderContext.setCull(true); // 1.12's hand pass ran with GL_CULL_FACE on
                try {
                    handCanceled = post(new RenderHandEvent(legacyconnector.v1_12_2.net.minecraft.client.Minecraft.mcc$get$renderGlobal(legacyMc()),
                            e.getPartialTick(), 2), "hand");
                } finally {
                    RenderContext.end();
                }
            }
        }
        if (handCanceled) {
            e.setCanceled(true);
            return;
        }
        if (!wants(RenderSpecificHandEvent.class)) return;
        RenderContext.beginWorld(e.getPoseStack(), e.getMultiBufferSource(), e.getPackedLight(), OverlayTexture.NO_OVERLAY);
        // 1.12's hand pass ran with GL_CULL_FACE on (EntityRenderer.renderWorldPass enabled it before renderHand). A mod's zero-thickness model boxes
        // (ModelBook's covers: Botania's Lexica in hand) have a front and a back face in one plane, the cover texture and the page texture: drawn from
        // both sides they fought for the pixels, the flicker of #470.
        RenderContext.setCull(true);
        try {
            if (post(new RenderSpecificHandEvent(legacyconnector.v1_12_2.net.minecraft.util.EnumHand.mcc$of(e.getHand()), e.getPartialTick(),
                    e.getInterpolatedPitch(), e.getSwingProgress(), e.getEquipProgress(), Stacks1122.view(e.getItemStack())), "specific hand")) {
                e.setCanceled(true);
            }
        } finally {
            RenderContext.end();
        }
    }

    private static void onBlockOverlay(net.minecraftforge.client.event.RenderBlockScreenEffectEvent e) {
        if (!wants(RenderBlockOverlayEvent.class)) return;
        if (!(EntityBridge1122.wrap(e.getPlayer()) instanceof legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer player)) return;
        RenderBlockOverlayEvent.OverlayType type = switch (e.getOverlayType()) {
            case FIRE -> RenderBlockOverlayEvent.OverlayType.FIRE;
            case WATER -> RenderBlockOverlayEvent.OverlayType.WATER;
            default -> RenderBlockOverlayEvent.OverlayType.BLOCK;
        };
        var pos = e.getBlockPos();
        var buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        RenderContext.beginWorld(e.getPoseStack(), buffers, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        try {
            if (post(new RenderBlockOverlayEvent(player, Minecraft.getInstance().getFrameTime(), type,
                    StatesBridge1122.toLegacy(e.getBlockState()), new legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos(pos.getX(), pos.getY(), pos.getZ())),
                    "block overlay")) {
                e.setCanceled(true);
            }
        } finally {
            RenderContext.end();
            buffers.endBatch();
        }
    }

    private static legacyconnector.v1_12_2.net.minecraft.client.renderer.entity.RenderItemFrame itemFrameRenderer;

    private static void onItemInFrame(net.minecraftforge.client.event.RenderItemInFrameEvent e) {
        boolean map = MapDrawing1122.turnFrame(e);
        postItemInFrame(e);
        if (map && !e.isCanceled()) MapDrawing1122.inFrame(e);
    }

    private static void postItemInFrame(net.minecraftforge.client.event.RenderItemInFrameEvent e) {
        if (!wants(legacyconnector.v1_12_2.net.minecraftforge.client.event.RenderItemInFrameEvent.class)) return;
        if (!(EntityBridge1122.wrap(e.getItemFrameEntity()) instanceof legacyconnector.v1_12_2.net.minecraft.entity.item.EntityItemFrame frame)) return;
        if (itemFrameRenderer == null) itemFrameRenderer = new legacyconnector.v1_12_2.net.minecraft.client.renderer.entity.RenderItemFrame(legacyMc().getRenderManager(),
                legacyMc().getRenderItem());
        RenderContext.beginWorld(e.getPoseStack(), e.getMultiBufferSource(), e.getPackedLight(), OverlayTexture.NO_OVERLAY);
        try {
            if (post(new legacyconnector.v1_12_2.net.minecraftforge.client.event.RenderItemInFrameEvent(frame, itemFrameRenderer), "item frame")) e.setCanceled(true);
        } finally {
            RenderContext.end();
        }
    }

    // ---------------------------------------------------------------- view

    private static legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState stateAt(net.minecraft.client.Camera camera) {
        var level = Minecraft.getInstance().level;
        if (level == null) return null;
        try {
            var modern = level.getBlockState(camera.getBlockPosition());
            var legacy = StatesBridge1122.toLegacy(modern);
            if (legacy != null) return legacy;
            // the block at the camera is a vanilla one the legacy states do not cover: handlers read getState().getBlock() (EnderCore's fluid fog)
            if (modern.getFluidState().is(net.minecraft.tags.FluidTags.WATER)) return legacyconnector.v1_12_2.net.minecraft.init.Blocks.WATER.getDefaultState();
            if (modern.getFluidState().is(net.minecraft.tags.FluidTags.LAVA)) return legacyconnector.v1_12_2.net.minecraft.init.Blocks.LAVA.getDefaultState();
            return legacyconnector.v1_12_2.net.minecraft.init.Blocks.AIR.getDefaultState();
        } catch (RuntimeException | LinkageError e) {
            return null;
        }
    }

    /** The fog colour the block at the camera answers ({@code Block.getFogColor}, which fluid blocks answer with their fluid's), or null. */
    static float[] fluidFogColor(net.minecraft.client.Camera camera, float partialTick, float red, float green, float blue) {
        try {
            var entity = EntityBridge1122.wrap(camera.getEntity());
            var state = stateAt(camera);
            if (entity == null || state == null) return null;
            var at = camera.getBlockPosition();
            var color = state.getBlock().getFogColor(entity.getEntityWorld(), new legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos(at.getX(), at.getY(), at.getZ()),
                    state, entity, new legacyconnector.v1_12_2.net.minecraft.util.math.Vec3d(red, green, blue), partialTick);
            return color == null ? null : new float[] {(float) color.x, (float) color.y, (float) color.z};
        } catch (RuntimeException | LinkageError e) {
            return null;
        }
    }

    private static legacyconnector.v1_12_2.net.minecraft.client.renderer.EntityRenderer entityRenderer() {
        return legacyconnector.v1_12_2.net.minecraft.client.Minecraft.mcc$get$entityRenderer(legacyMc());
    }

    /**
     * 1.12's setupFog: FogDensity first (cancelled, the density makes exponential fog), then
     * RenderFogEvent, whose handlers set the fog with GL fog calls (captured by {@link LegacyFog}).
     */
    private static void onFog(net.minecraftforge.client.event.ViewportEvent.RenderFog e) {
        boolean density = wants(EntityViewRenderEvent.FogDensity.class);
        boolean render = wants(EntityViewRenderEvent.RenderFogEvent.class);
        if (!density && !render) return;
        var entity = EntityBridge1122.wrap(e.getCamera().getEntity());
        if (entity == null) return;
        var state = stateAt(e.getCamera());
        LegacyFog.begin();
        try {
            if (density) {
                var event = new EntityViewRenderEvent.FogDensity(entityRenderer(), entity, state, e.getPartialTick(), 0.1F);
                if (post(event, "fog density")) {
                    LegacyFog.setExp(e, event.getDensity());
                    e.setCanceled(true);
                    return;
                }
            }
            if (!render) return;
            int mode = e.getMode() == net.minecraft.client.renderer.FogRenderer.FogMode.FOG_SKY ? -1 : 0;
            post(new EntityViewRenderEvent.RenderFogEvent(entityRenderer(), entity, state, e.getPartialTick(), mode, e.getFarPlaneDistance()), "fog");
            boolean changed = false;
            if (!Float.isNaN(LegacyFog.start)) {
                e.setNearPlaneDistance(LegacyFog.start);
                changed = true;
            }
            if (!Float.isNaN(LegacyFog.end)) {
                e.setFarPlaneDistance(LegacyFog.end);
                changed = true;
            } else if (!Float.isNaN(LegacyFog.density) && (LegacyFog.mode == LegacyFog.GL_EXP || LegacyFog.mode == LegacyFog.GL_EXP2)) {
                LegacyFog.setExp(e, LegacyFog.density);
                changed = true;
            }
            if (changed) e.setCanceled(true);
        } finally {
            LegacyFog.end();
        }
    }

    private static void onFogColor(net.minecraftforge.client.event.ViewportEvent.ComputeFogColor e) {
        if (CoremodSites1122.FOG_COLOR.listed()) {
            var level = net.minecraft.client.Minecraft.getInstance().level;
            if (level != null) {
                var own = new net.minecraft.world.phys.Vec3(e.getRed(), e.getGreen(), e.getBlue());
                var changed = CoremodSites1122.viewColor(CoremodSites1122.FOG_COLOR, level, own);
                if (changed != own) {
                    e.setRed((float) changed.x);
                    e.setGreen((float) changed.y);
                    e.setBlue((float) changed.z);
                }
            }
        }
        if (!wants(EntityViewRenderEvent.FogColors.class)) return;
        var entity = EntityBridge1122.wrap(e.getCamera().getEntity());
        if (entity == null) return;
        var legacy = new EntityViewRenderEvent.FogColors(entityRenderer(), entity, stateAt(e.getCamera()), e.getPartialTick(), e.getRed(), e.getGreen(), e.getBlue());
        post(legacy, "fog colour");
        e.setRed(legacy.getRed());
        e.setGreen(legacy.getGreen());
        e.setBlue(legacy.getBlue());
    }

    private static void onCamera(net.minecraftforge.client.event.ViewportEvent.ComputeCameraAngles e) {
        if (!wants(EntityViewRenderEvent.CameraSetup.class)) return;
        var entity = EntityBridge1122.wrap(e.getCamera().getEntity());
        if (entity == null) return;
        var legacy = new EntityViewRenderEvent.CameraSetup(entityRenderer(), entity, stateAt(e.getCamera()), e.getPartialTick(), e.getYaw(), e.getPitch(), e.getRoll());
        post(legacy, "camera setup");
        // an angle that is no number would turn the whole picture black and never let the frustum search end (client/CameraWatch)
        if (Float.isFinite(legacy.getYaw())) e.setYaw(legacy.getYaw());
        if (Float.isFinite(legacy.getPitch())) e.setPitch(legacy.getPitch());
        if (Float.isFinite(legacy.getRoll())) e.setRoll(legacy.getRoll());
    }

    private static void onFov(net.minecraftforge.client.event.ViewportEvent.ComputeFov e) {
        if (!wants(EntityViewRenderEvent.FOVModifier.class)) return;
        var entity = EntityBridge1122.wrap(e.getCamera().getEntity());
        if (entity == null) return;
        var legacy = new EntityViewRenderEvent.FOVModifier(entityRenderer(), entity, stateAt(e.getCamera()), e.getPartialTick(), (float) e.getFOV());
        post(legacy, "field of view");
        if (Float.isFinite(legacy.getFOV())) e.setFOV(legacy.getFOV());
    }

    // ---------------------------------------------------------------- tooltips, input, screenshots

    /** The tooltip's lines as 1.12 formatted strings. */
    private static List<String> tooltipLines(net.minecraft.world.item.ItemStack stack) {
        List<String> out = new ArrayList<>();
        try {
            out.addAll(ClientGui1122.tooltipLines(stack));
        } catch (RuntimeException | LinkageError e) {
            // a tooltip that fails to build has no lines here
        }
        return out;
    }

    private static void onTooltip(net.minecraftforge.client.event.RenderTooltipEvent.Pre e) {
        if (!wants(RenderTooltipEvent.Pre.class) || e.getItemStack().isEmpty()) return;
        var font = e.getFont() instanceof LegacyFont1122 own ? own.legacy() : legacyconnector.v1_12_2.net.minecraft.client.gui.FontRenderer.mcc$INSTANCE;
        var legacy = new RenderTooltipEvent.Pre(Stacks1122.view(e.getItemStack()), tooltipLines(e.getItemStack()), e.getX(), e.getY(), e.getScreenWidth(),
                e.getScreenHeight(), -1, font);
        RenderContext.beginGui(e.getGraphics());
        try {
            if (post(legacy, "tooltip")) {
                e.setCanceled(true);
                return;
            }
        } finally {
            RenderContext.end();
        }
        e.setX(legacy.getX());
        e.setY(legacy.getY());
        if (legacy.getFontRenderer() != null && legacy.getFontRenderer() != font) {
            var chosen = LegacyFont1122.of(legacy.getFontRenderer());
            e.setFont(chosen != null ? chosen : net.minecraft.client.Minecraft.getInstance().font);
        }
    }

    private static void onTooltipColor(net.minecraftforge.client.event.RenderTooltipEvent.Color e) {
        if (!wants(RenderTooltipEvent.Color.class) || e.getItemStack().isEmpty()) return;
        var legacy = new RenderTooltipEvent.Color(Stacks1122.view(e.getItemStack()), tooltipLines(e.getItemStack()), e.getX(), e.getY(),
                legacyconnector.v1_12_2.net.minecraft.client.gui.FontRenderer.mcc$INSTANCE, e.getBackgroundStart(), e.getBorderStart(), e.getBorderEnd());
        post(legacy, "tooltip colour");
        if (legacy.getBackground() != legacy.getOriginalBackground()) e.setBackground(legacy.getBackground());
        e.setBorderStart(legacy.getBorderStart());
        e.setBorderEnd(legacy.getBorderEnd());
    }

    private static void onInput(net.minecraftforge.client.event.MovementInputUpdateEvent e) {
        if (!wants(InputUpdateEvent.class)) return;
        if (!(EntityBridge1122.wrap(e.getEntity()) instanceof legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer player)) return;
        post(new InputUpdateEvent(player, legacyconnector.v1_12_2.net.minecraft.util.MovementInput.mcc$of(e.getInput())), "input update");
    }

    private static void onScreenshot(net.minecraftforge.client.event.ScreenshotEvent e) {
        if (!wants(ScreenshotEvent.class)) return;
        var image = e.getImage();
        java.awt.image.BufferedImage copy = new java.awt.image.BufferedImage(image.getWidth(), image.getHeight(), java.awt.image.BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                int abgr = image.getPixelRGBA(x, y);
                copy.setRGB(x, y, (abgr & 0xFF00FF00) | (abgr & 0xFF) << 16 | (abgr >> 16) & 0xFF);
            }
        }
        var legacy = new ScreenshotEvent(copy, e.getScreenshotFile());
        boolean cancelled = post(legacy, "screenshot");
        e.setScreenshotFile(legacy.getScreenshotFile());
        if (legacy.getResultMessage() != null) e.setResultMessage(legacy.getResultMessage().mcc$modern());
        if (cancelled) e.setCanceled(true);
    }

    // ---------------------------------------------------------------- sound engine

    private static void onSoundSource(net.minecraftforge.client.event.sound.PlaySoundSourceEvent e) {
        if (!wants(legacyconnector.v1_12_2.net.minecraftforge.client.event.sound.PlaySoundSourceEvent.class)) return;
        post(new legacyconnector.v1_12_2.net.minecraftforge.client.event.sound.PlaySoundSourceEvent(legacyconnector.v1_12_2.net.minecraft.client.audio.SoundManager.mcc$INSTANCE,
                LegacySounds1122.legacy(e.getSound()), Integer.toHexString(System.identityHashCode(e.getChannel()))), "sound source");
    }

    private static void onStreamingSource(net.minecraftforge.client.event.sound.PlayStreamingSourceEvent e) {
        if (!wants(legacyconnector.v1_12_2.net.minecraftforge.client.event.sound.PlayStreamingSourceEvent.class)) return;
        post(new legacyconnector.v1_12_2.net.minecraftforge.client.event.sound.PlayStreamingSourceEvent(
                legacyconnector.v1_12_2.net.minecraft.client.audio.SoundManager.mcc$INSTANCE, LegacySounds1122.legacy(e.getSound()),
                Integer.toHexString(System.identityHashCode(e.getChannel()))), "streaming sound source");
    }

    /** On the mod bus (SoundEngineLoadEvent is a mod-bus event; the game bus refuses it). */
    static void onSoundEngineLoad(net.minecraftforge.client.event.sound.SoundEngineLoadEvent e) {
        if (!wants(legacyconnector.v1_12_2.net.minecraftforge.client.event.sound.SoundLoadEvent.class)) return;
        post(new legacyconnector.v1_12_2.net.minecraftforge.client.event.sound.SoundLoadEvent(legacyconnector.v1_12_2.net.minecraft.client.audio.SoundManager.mcc$INSTANCE),
                "sound load");
    }

    // ---------------------------------------------------------------- music

    private static boolean musicFailed;

    private static boolean providerMusicFailed;

    /** The music of the dimension's 1.12.2 provider, or the game's own choice. */
    public static net.minecraft.sounds.Music situationalMusic(net.minecraft.sounds.Music own) {
        try {
            var music = Client1122.present() ? Minecraft1122.providerMusic() : null;
            return music != null ? music : own;
        } catch (RuntimeException | LinkageError ex) {
            if (!providerMusicFailed) LOG.warn("The music of the dimension's provider was not read: {}", ex.toString());
            providerMusicFailed = true;
            return own;
        }
    }

    private static legacyconnector.v1_12_2.net.minecraft.client.audio.MusicTicker replacedMusic() {
        return musicFailed || !Client1122.present() ? null : legacyMc().mcc$replacedMusicTicker();
    }

    /** A mod's own music ticker (installed by reflection) is updated every tick and owns the music meanwhile. */
    private static void tickMusic() {
        var ticker = replacedMusic();
        if (ticker == null) return;
        try {
            ticker.update();
        } catch (RuntimeException | LinkageError e) {
            musicFailed = true;
            LOG.warn("The legacy music ticker {} failed; vanilla music plays again: {}", ticker.getClass().getName(), e.toString());
        }
    }
}
