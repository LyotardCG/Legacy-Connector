package org.kylepitcock.legacyconnector.v1_16_5.migrate;

/**
 * Forge 36's config spec builder calls that changed in NeoForge ({@code forward/1.16.5/forge-call-rewrites.tsv}). Mods build their config specs early,
 * some in mixin config plugins, before the mixin configs are prepared: this class names no Minecraft class, so a call there loads none
 * ({@code ConfigSpecs1201NoMinecraftClassesTest}; these lived in {@code Misc1165}, which names Minecraft classes).
 */
public final class ConfigSpecs1165 {
    private ConfigSpecs1165() {}

    /**
     * {@code ForgeConfigSpec.Builder.comment(...)} with nothing but blank lines: Forge 36 wrote an empty comment, NeoForge refuses the option ("comprises
     * entirely of blank lines/whitespace"). Such a comment is left out; any other goes on as written.
     */
    public static net.neoforged.neoforge.common.ModConfigSpec.Builder configComment(net.neoforged.neoforge.common.ModConfigSpec.Builder builder, String comment) {
        return comment == null || comment.isBlank() ? builder : builder.comment(comment);
    }

    public static net.neoforged.neoforge.common.ModConfigSpec.Builder configComment(net.neoforged.neoforge.common.ModConfigSpec.Builder builder, String[] comment) {
        if (comment == null) return builder;
        for (String line : comment) if (line != null && !line.isBlank()) return builder.comment(comment);
        return builder;
    }
}
