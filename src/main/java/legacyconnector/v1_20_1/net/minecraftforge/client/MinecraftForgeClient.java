package legacyconnector.v1_20_1.net.minecraftforge.client;

import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import org.kylepitcock.legacyconnector.v1_18_2.migrate.Render1182;

/**
 * Forge 1.18.2's {@code MinecraftForgeClient} (removed in Forge 41: the layer goes to {@code getQuads}, tooltip factories to an event, the partial
 * tick to the timer).
 */
public final class MinecraftForgeClient {
    private static final Map<Class<?>, Function<TooltipComponent, ClientTooltipComponent>> TOOLTIPS = new java.util.LinkedHashMap<>();
    private static boolean tooltipsBuilt;

    private MinecraftForgeClient() {}

    /** The chunk layer the current thread meshes (set by the bridge of a 1.18.2 model's {@code getQuads}), or null. */
    public static RenderType getRenderType() {
        return Render1182.currentLayer();
    }

    public static float getPartialTick() {
        Minecraft mc = Minecraft.getInstance();
        return mc.getTimer().getGameTimeDeltaPartialTick(!mc.isPaused());
    }

    public static Locale getLocale() {
        String code = Minecraft.getInstance().getLanguageManager().getSelected();
        return Locale.forLanguageTag(code.replace('_', '-'));
    }

    /**
     * Mods register in client setup, which NeoForge runs after it built the tooltip factory table: a factory that comes late is added to the built
     * table (a private field of NeoForge's); one that comes first waits for the event ({@link #drainTooltips}).
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static synchronized <T extends TooltipComponent> void registerTooltipComponentFactory(Class<T> type,
            Function<? super T, ? extends ClientTooltipComponent> factory) {
        Function<TooltipComponent, ClientTooltipComponent> f = (Function) factory;
        if (!tooltipsBuilt) {
            TOOLTIPS.put(type, f);
            return;
        }
        try {
            java.lang.reflect.Field table = net.neoforged.neoforge.client.gui.ClientTooltipComponentManager.class.getDeclaredField("FACTORIES");
            table.setAccessible(true);
            Map<Class<? extends TooltipComponent>, Function<TooltipComponent, ClientTooltipComponent>> built = (Map) table.get(null);
            var copy = new java.util.HashMap<Class<? extends TooltipComponent>, Function<TooltipComponent, ClientTooltipComponent>>(built == null ? Map.of() : built);
            copy.put(type, f);
            table.set(null, com.google.common.collect.ImmutableMap.copyOf(copy));
        } catch (ReflectiveOperationException | RuntimeException e) {
            org.slf4j.LoggerFactory.getLogger("LegacyConnector/1.18.2").warn("Could not add the tooltip factory of {}: {}", type.getName(), e.toString());
        }
    }

    /** The factories registered before NeoForge's event, for it; later ones go straight to the table. */
    public static synchronized Map<Class<?>, Function<TooltipComponent, ClientTooltipComponent>> drainTooltips() {
        tooltipsBuilt = true;
        Map<Class<?>, Function<TooltipComponent, ClientTooltipComponent>> out = new java.util.LinkedHashMap<>(TOOLTIPS);
        TOOLTIPS.clear();
        return out;
    }
}
