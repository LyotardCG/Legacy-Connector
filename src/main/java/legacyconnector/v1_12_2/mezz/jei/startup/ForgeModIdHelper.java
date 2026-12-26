package legacyconnector.v1_12_2.mezz.jei.startup;

import legacyconnector.v1_12_2.net.minecraft.util.text.TextFormatting;

/** JEI 4's (1.12.2) mod name helper: names from the loaded mods. */
public class ForgeModIdHelper extends AbstractModIdHelper {
    private static final String MOD_NAME_FORMAT_CODE = "%MODNAME%";
    private static ForgeModIdHelper INSTANCE;

    private ForgeModIdHelper() {
    }

    public static IModIdHelper getInstance() {
        if (INSTANCE == null) INSTANCE = new ForgeModIdHelper();
        return INSTANCE;
    }

    /** The mod's name, or the id itself when no such mod is loaded. */
    @Override
    public String getModNameForModId(String modId) {
        var mod = legacyconnector.v1_12_2.net.minecraftforge.fml.common.Loader.instance().getIndexedModList().get(modId);
        if (mod != null) return mod.getName();
        // Forge's list held the game itself and every mod; the modern mods beside the legacy ones are in NeoForge's
        var list = net.minecraftforge.fml.ModList.get();
        return list == null ? modId : list.getModContainerById(modId).map(c -> c.getModInfo().getDisplayName()).orElse(modId);
    }

    @Override
    public String getFormattedModNameForModId(String modId) {
        return mcc$format(legacyconnector.v1_12_2.mezz.jei.config.Config.getModNameFormat(), getModNameForModId(modId));
    }

    static String mcc$format(String format, String modName) {
        if (format.isEmpty()) return null;
        String plain = TextFormatting.getTextWithoutFormattingCodes(modName);
        if (plain == null) plain = "";
        return format.contains(MOD_NAME_FORMAT_CODE) ? org.apache.commons.lang3.StringUtils.replaceOnce(format, MOD_NAME_FORMAT_CODE, plain) : format + plain;
    }

    /** JEI 4 looked whether another mod already writes the mod name into item tooltips; the modern JEI does that itself ({@code Config.getModNameFormat}). */
    @Override
    public String getModNameTooltipFormatting() {
        return null;
    }
}
