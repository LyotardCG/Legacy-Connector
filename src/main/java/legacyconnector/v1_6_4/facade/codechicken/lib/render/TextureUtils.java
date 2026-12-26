package legacyconnector.v1_6_4.facade.codechicken.lib.render;

/** Facade of CodeChickenLib's {@code TextureUtils} for 1.6.4 mods. See {@code Hierarchy.facadeOf}. Never instantiated. */
public final class TextureUtils {
    private TextureUtils() {}

    /** {@code addIconRegistrar(registrar)}: the registrar's icons are registered whenever the atlas it names is stitched. */
    public static void addIconRegistrar(legacyconnector.v1_6_4.codechicken.lib.render.TextureUtils$IIconRegister registrar) {
        legacyconnector.v1_7_10.codechicken.lib.render.TextureUtils.addIconRegistrar(registrar);
    }
}
