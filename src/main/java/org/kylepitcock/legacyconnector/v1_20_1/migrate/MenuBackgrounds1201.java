package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import net.minecraft.client.renderer.CubeMap;
import net.minecraft.resources.ResourceLocation;

/**
 * The title screen's panorama and the menu background that 1.19.2/1.20.1 mods swap by writing Minecraft's constants (made writable by their access
 * transformers): {@code TitleScreen.CUBE_MAP} and {@code PANORAMA_OVERLAY} (each new title screen built its panorama from them), and the dirt tile
 * {@code GuiComponent.BACKGROUND_LOCATION} / {@code Screen.BACKGROUND_LOCATION} drawn behind menus while no world is loaded. 1.21.1 keeps one shared
 * panorama and a menu background texture as final constants, so the writes land here ({@code $put$} rows) and the client mixins
 * ({@code PanoramaRenderer1201Mixin}, {@code ScreenMenuBackground1201Mixin}) draw with them. Nothing written: the game's own.
 */
public final class MenuBackgrounds1201 {
    private MenuBackgrounds1201() {}

    private static volatile CubeMap panorama;
    private static volatile ResourceLocation panoramaOverlay;
    private static volatile ResourceLocation menuBackground;

    /** {@code TitleScreen.CUBE_MAP = map}. */
    public static void setPanorama(CubeMap map) {
        panorama = map;
    }

    /** {@code TitleScreen.PANORAMA_OVERLAY = texture}. */
    public static void setPanoramaOverlay(ResourceLocation texture) {
        panoramaOverlay = texture;
    }

    /** {@code Screen.BACKGROUND_LOCATION = texture} (1.20.1) or {@code GuiComponent.BACKGROUND_LOCATION = texture} (1.19.2); the old dirt tile puts the game's own back. */
    public static void setMenuBackground(ResourceLocation texture) {
        menuBackground = DEFAULT_BACKGROUND.equals(texture) || net.minecraft.client.gui.screens.Screen.MENU_BACKGROUND.equals(texture) ? null : texture;
    }

    // 1.20.1's own textures: what the fields held before a mod wrote them. The dirt tiles are not in 1.21.1's assets: a read answers 1.21.1's texture of
    // the same place, and writing either back puts the game's own drawing back
    static final ResourceLocation DEFAULT_BACKGROUND = ResourceLocation.withDefaultNamespace("textures/gui/options_background.png");
    static final ResourceLocation DEFAULT_LIGHT_DIRT = ResourceLocation.withDefaultNamespace("textures/gui/light_dirt_background.png");
    static final ResourceLocation DEFAULT_HEADER_SEPARATOR = ResourceLocation.withDefaultNamespace("textures/gui/header_separator.png");
    static final ResourceLocation DEFAULT_FOOTER_SEPARATOR = ResourceLocation.withDefaultNamespace("textures/gui/footer_separator.png");

    private static volatile ResourceLocation lightDirt;
    private static volatile ResourceLocation headerSeparator;
    private static volatile ResourceLocation footerSeparator;

    /*
     * The static @Accessor pairs of 1.20.1 fields 1.21.1 removed (Mixin1201.REMOVED_STATIC_FIELDS): the getter answers what the field holds (the mod's
     * value, else 1.20.1's), the setter stores it. A menu theme library swaps them all at once and puts the defaults back for the vanilla theme.
     */

    /** {@code Screen.BACKGROUND_LOCATION} read through an accessor. */
    public static ResourceLocation menuBackgroundLocation() {
        ResourceLocation written = menuBackground;
        return written != null ? written : net.minecraft.client.gui.screens.Screen.MENU_BACKGROUND;
    }

    /** {@code Screen.BACKGROUND_LOCATION} written through an accessor. */
    public static void menuBackgroundLocation(ResourceLocation texture) {
        setMenuBackground(texture);
    }

    /** {@code CreateWorldScreen.LIGHT_DIRT_BACKGROUND}: the tile 1.20.1 filled the world creation screen with. */
    public static ResourceLocation lightDirtBackground() {
        ResourceLocation written = lightDirt;
        return written != null ? written : net.minecraft.client.gui.screens.worldselection.CreateWorldScreen.TAB_HEADER_BACKGROUND;
    }

    public static void lightDirtBackground(ResourceLocation texture) {
        lightDirt = DEFAULT_LIGHT_DIRT.equals(texture) || net.minecraft.client.gui.screens.worldselection.CreateWorldScreen.TAB_HEADER_BACKGROUND.equals(texture) ? null : texture;
    }

    /** {@code CreateWorldScreen.HEADER_SEPERATOR}: the line under the tab bar (1.21.1: {@code Screen.HEADER_SEPARATOR}, also above lists). */
    public static ResourceLocation headerSeparator() {
        ResourceLocation written = headerSeparator;
        return written != null ? written : DEFAULT_HEADER_SEPARATOR;
    }

    public static void headerSeparator(ResourceLocation texture) {
        headerSeparator = DEFAULT_HEADER_SEPARATOR.equals(texture) ? null : texture;
    }

    /** {@code CreateWorldScreen.FOOTER_SEPERATOR}: the line above the footer buttons (1.21.1: {@code Screen.FOOTER_SEPARATOR}, also below lists). */
    public static ResourceLocation footerSeparator() {
        ResourceLocation written = footerSeparator;
        return written != null ? written : DEFAULT_FOOTER_SEPARATOR;
    }

    public static void footerSeparator(ResourceLocation texture) {
        footerSeparator = DEFAULT_FOOTER_SEPARATOR.equals(texture) ? null : texture;
    }

    /** The texture to draw where 1.21.1 draws {@code vanilla} as the menu header separator: a mod's, else vanilla's. */
    public static ResourceLocation headerSeparatorOr(ResourceLocation vanilla) {
        ResourceLocation written = headerSeparator;
        return written != null ? written : vanilla;
    }

    /** As {@link #headerSeparatorOr}, for the footer separator. */
    public static ResourceLocation footerSeparatorOr(ResourceLocation vanilla) {
        ResourceLocation written = footerSeparator;
        return written != null ? written : vanilla;
    }

    /** The world creation screen's tile a mod put in place of 1.20.1's light dirt, or null. */
    public static ResourceLocation writtenLightDirt() {
        return lightDirt;
    }

    public static CubeMap panorama() {
        return panorama;
    }

    public static ResourceLocation panoramaOverlay() {
        return panoramaOverlay;
    }

    /** The menu background a mod put in place of the dirt tile, or null. */
    public static ResourceLocation menuBackground() {
        ResourceLocation written = menuBackground;
        if (written != null) return written;
        ResourceLocation legacy = org.kylepitcock.legacyconnector.v1_19_2.migrate.LegacyGuiComponent.BACKGROUND_LOCATION;
        return legacy == null || legacy.equals(org.kylepitcock.legacyconnector.v1_19_2.migrate.LegacyGuiComponent.DEFAULT_BACKGROUND) ? null : legacy;
    }
}
