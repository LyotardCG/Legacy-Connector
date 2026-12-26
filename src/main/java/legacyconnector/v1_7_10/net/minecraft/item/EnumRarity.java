package legacyconnector.v1_7_10.net.minecraft.item;

import legacyconnector.v1_7_10.net.minecraft.util.EnumChatFormatting;

public enum EnumRarity {
    common(EnumChatFormatting.WHITE, "Common"),
    uncommon(EnumChatFormatting.YELLOW, "Uncommon"),
    rare(EnumChatFormatting.AQUA, "Rare"),
    epic(EnumChatFormatting.LIGHT_PURPLE, "Epic");

    public final EnumChatFormatting rarityColor;
    public final String rarityName;

    EnumRarity(EnumChatFormatting color, String name) {
        this.rarityColor = color;
        this.rarityName = name;
    }

    public net.minecraft.world.item.Rarity mcc$modern() {
        if (ordinal() > epic.ordinal()) return mcc$nearest(); // an added constant: a switch map made before it was added is too short for it
        return switch (this) {
            case common -> net.minecraft.world.item.Rarity.COMMON;
            case uncommon -> net.minecraft.world.item.Rarity.UNCOMMON;
            case rare -> net.minecraft.world.item.Rarity.RARE;
            case epic -> net.minecraft.world.item.Rarity.EPIC;
        };
    }

    /** A rarity a mod added through EnumHelper.addRarity: the nearest of the four by its name colour. */
    private net.minecraft.world.item.Rarity mcc$nearest() {
        return switch (rarityColor == null ? "" : rarityColor.name()) { // its toString is the control code
            case "YELLOW", "GOLD" -> net.minecraft.world.item.Rarity.UNCOMMON;
            case "AQUA", "BLUE", "DARK_AQUA", "DARK_BLUE" -> net.minecraft.world.item.Rarity.RARE;
            case "LIGHT_PURPLE", "DARK_PURPLE", "RED", "DARK_RED" -> net.minecraft.world.item.Rarity.EPIC;
            default -> net.minecraft.world.item.Rarity.COMMON;
        };
    }
}
