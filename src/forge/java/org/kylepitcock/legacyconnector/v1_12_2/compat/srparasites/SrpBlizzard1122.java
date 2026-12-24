package org.kylepitcock.legacyconnector.v1_12_2.compat.srparasites;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import legacyconnector.v1_12_2.net.minecraft.client.Minecraft;
import net.minecraft.world.level.material.FogType;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.fml.ModList;
import org.kylepitcock.legacyconnector.v1_12_2.client.ClientEvents1122;

/**
 * Mod-specific (srparasites): the blizzard of its cold worlds. The mod draws it from mixins at vanilla's EntityRenderer and RenderGlobal, whose
 * methods do not exist in the modern game, so the layer drops them; their effects are applied here (MixinEntityRendererBlizzard) and in
 * {@code mixin.compat.SrpBlizzardSkyMixin} (no vanilla rain or snow, no sunrise colours).
 */
public final class SrpBlizzard1122 {
    private static final String WEATHER = "com.dhanantry.scapeandrunparasites.client.weather.";
    private static MethodHandle intensity, fogShells, snow;

    private SrpBlizzard1122() {}

    public static void register() {
        if (!ModList.get().isLoaded("srparasites")) return;
        try {
            var draw = MethodType.methodType(void.class, Minecraft.class, float.class, float.class);
            var fog = find("SRPBlizzardFogRenderer", "render", draw);
            var flakes = find("SRPBlizzardRenderer", "render", draw);
            intensity = find("SRPBlizzardClient", "getIntensity", MethodType.methodType(float.class, float.class));
            fogShells = fog;
            snow = flakes;
        } catch (ReflectiveOperationException | LinkageError e) {
            return; // a version of the mod without the blizzard
        }
        MinecraftForge.EVENT_BUS.addListener(SrpBlizzard1122::onStage);
        // after every other fog handler: the mod set its fog at the end of setupFog
        MinecraftForge.EVENT_BUS.addListener(EventPriority.LOWEST, true, SrpBlizzard1122::onFog);
    }

    private static MethodHandle find(String type, String method, MethodType signature) throws ReflectiveOperationException {
        return MethodHandles.publicLookup().findStatic(Class.forName(WEATHER + type, true, SrpBlizzard1122.class.getClassLoader()), method, signature);
    }

    /** The blizzard's strength, 0 without one. */
    public static float intensity(float partialTick) {
        if (intensity == null) return 0;
        try {
            float value = (float) intensity.invokeExact(partialTick);
            return value > 0.001F ? value : 0;
        } catch (Throwable t) {
            throw failed(t);
        }
    }

    private static void onStage(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_WEATHER) return;
        float partial = e.getPartialTick();
        float strength = intensity(partial);
        if (strength == 0) return;
        ClientEvents1122.drawFromFeet(e.getCamera(), partial, () -> {
            try {
                var mc = Minecraft.getMinecraft();
                fogShells.invokeExact(mc, partial, strength);
                snow.invokeExact(mc, partial, strength);
            } catch (Throwable t) {
                throw failed(t);
            }
        });
    }

    private static void onFog(ViewportEvent.RenderFog e) {
        if (e.getCamera().getFluidInCamera() != FogType.NONE) return;
        float strength = intensity((float) e.getPartialTick());
        if (strength == 0) return;
        float end = 72.0F - 56.0F * strength;
        e.setNearPlaneDistance(end * 0.08F);
        e.setFarPlaneDistance(end);
        e.setCanceled(true);
    }

    private static RuntimeException failed(Throwable t) {
        if (t instanceof Error error) throw error;
        return t instanceof RuntimeException r ? r : new IllegalStateException(t);
    }
}
