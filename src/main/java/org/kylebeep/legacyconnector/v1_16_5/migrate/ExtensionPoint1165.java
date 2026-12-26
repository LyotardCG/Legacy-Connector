package org.kylebeep.legacyconnector.v1_16_5.migrate;

/**
 * Forge 36's {@code net.minecraftforge.fml.ExtensionPoint}: a key for {@code registerExtensionPoint}, with the value type in the type parameter. Forge 37
 * keyed extension points by class ({@code IExtensionPoint}); the loader renames the class to this one ({@code forward/1.16.5/forge-classes.tsv}) and
 * {@link Forge1165#registerExtensionPoint} turns each key into what replaced it.
 */
public final class ExtensionPoint1165<T> {
    /** {@code Supplier<BiFunction<Minecraft, Screen, Screen>>}: the mod's config screen. */
    public static final ExtensionPoint1165<?> CONFIGGUIFACTORY = new ExtensionPoint1165<>("CONFIGGUIFACTORY");
    /** {@code Supplier<BiFunction<Minecraft, ResourcePackList, IResourcePack>>}: Forge 36's mod resource pack hook (no effect since 1.17). */
    public static final ExtensionPoint1165<?> RESOURCEPACK = new ExtensionPoint1165<>("RESOURCEPACK");
    /** {@code Supplier<Pair<Supplier<String>, BiPredicate<String, Boolean>>>}: the version shown to servers (NeoForge negotiates by payloads). */
    public static final ExtensionPoint1165<?> DISPLAYTEST = new ExtensionPoint1165<>("DISPLAYTEST");

    /** Forge 25 (1.13.2): {@code Supplier<Function<OpenContainer, GuiScreen>>}, the mod's screens for containers the server opened (v1_13_2 Menus1132). */
    public static final ExtensionPoint1165<?> GUIFACTORY = new ExtensionPoint1165<>("GUIFACTORY");

    private final String name;

    private ExtensionPoint1165(String name) {
        this.name = name;
    }

    @Override
    public String toString() {
        return name;
    }
}
