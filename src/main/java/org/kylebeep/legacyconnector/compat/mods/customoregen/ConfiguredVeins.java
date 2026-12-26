package org.kylebeep.legacyconnector.compat.mods.customoregen;

/**
 * Mod-specific (CustomOreGen, #82, #295). Its veins are drawn by the player's own settings: motherlodes with branches many chunks long, at the
 * heights the settings name, and its debug wireframes show where it computed them. So
 * <ul>
 * <li>its ores move down as one piece (legacy y=0 on the world's floor): spread over several heights ({@code OreSpread}) every ten blocks of such a
 * vein would land at a height of their own, and no wireframe could lie on it;</li>
 * <li>its {@code RenderWorldLastEvent} drawing (1.12.2) moves down by the same floor. A vein's shape reads the seed and the biome only (the
 * world's height just bounds the blocks written), so one move fits every vein.</li>
 * </ul>
 * The generic layer moves no mod's drawing and spreads every mod's ores. To drop the exception remove this class, its line in
 * {@code Compat1122.register} and the one in {@code DeepGenerationPolicy}.
 */
public final class ConfiguredVeins {
    private ConfiguredVeins() {}

    /** The mod's id is "CustomOreGen"; a generator's namespace has it in small letters. */
    public static boolean madeBy(String modId) {
        return "customoregen".equalsIgnoreCase(modId);
    }
}
