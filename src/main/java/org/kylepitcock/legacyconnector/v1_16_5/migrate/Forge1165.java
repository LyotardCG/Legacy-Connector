package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiFunction;
import java.util.function.Supplier;
import legacyconnector.v1_20_1.ForgeApi1201;
import legacyconnector.v1_20_1.net.minecraftforge.client.ConfigScreenHandler$ConfigScreenFactory;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModLoadingContext;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Forge 36 API whose signature Forge 37 changed (forward stage A1, {@code forward/1.16.5/forge-call-rewrites.tsv}); the calls go on to the 1.20.1
 * layer's own adapters.
 */
public final class Forge1165 {
    private Forge1165() {}

    /** Forge 36 {@code registerConfig(Type, ForgeConfigSpec)}: Forge 37 took any {@code IConfigSpec}. */
    public static void registerConfig(ModLoadingContext ctx, ModConfig.Type type, ModConfigSpec spec) {
        ForgeApi1201.registerConfig(ctx, type, spec);
    }

    public static void registerConfig(ModLoadingContext ctx, ModConfig.Type type, ModConfigSpec spec, String fileName) {
        ForgeApi1201.registerConfig(ctx, type, spec, fileName);
    }

    /** Forge 36 {@code ModConfig.getSpec()} answered the {@code ForgeConfigSpec} (Forge 37: {@code IConfigSpec}). */
    public static ModConfigSpec getSpec(ModConfig config) {
        return (ModConfigSpec) config.getSpec();
    }

    /** Forge 36 {@code registerExtensionPoint(ExtensionPoint, Supplier)} on the active mod. */
    public static void registerExtensionPoint(ModLoadingContext ctx, ExtensionPoint1165<?> point, Supplier<?> value) {
        registerExtensionPoint(ctx.getActiveContainer(), point, value);
    }

    /**
     * The config screen factory becomes the 1.20.1 layer's {@code ConfigScreenFactory} on the container (its client half registers NeoForge's
     * {@code IConfigScreenFactory}); the supplier is only asked when the screen is opened, so no client class is touched on a server. The display test
     * and the resource pack hook have no counterpart.
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void registerExtensionPoint(ModContainer container, ExtensionPoint1165<?> point, Supplier<?> value) {
        if (container == null || point != ExtensionPoint1165.CONFIGGUIFACTORY || value == null) return;
        BiFunction factory = (minecraft, parent) -> ((BiFunction) value.get()).apply(minecraft, parent);
        container.registerExtensionPoint(ConfigScreenHandler$ConfigScreenFactory.class,
                (Supplier) () -> new ConfigScreenHandler$ConfigScreenFactory(factory));
        CONFIG_GUIS.put(container.getModId(), value);
    }

    private static final Map<String, Supplier<?>> CONFIG_GUIS = new ConcurrentHashMap<>();

    /** Forge 36 {@code ModContainer.getCustomExtension(ExtensionPoint)}: the config screen factory registered above. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static Optional getCustomExtension(ModContainer container, ExtensionPoint1165<?> point) {
        if (container == null || point != ExtensionPoint1165.CONFIGGUIFACTORY) return Optional.empty();
        Supplier<?> value = CONFIG_GUIS.get(container.getModId());
        return value == null ? Optional.empty() : Optional.ofNullable(value.get());
    }
}
