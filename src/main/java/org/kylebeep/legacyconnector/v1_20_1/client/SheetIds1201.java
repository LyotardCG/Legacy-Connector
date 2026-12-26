package org.kylebeep.legacyconnector.v1_20_1.client;

import net.minecraft.resources.ResourceLocation;

/**
 * The atlas ids {@code Sheets} holds. A mod reads them while it is constructed, as Fabric mods do to register their sprites, and reading the field makes the
 * class on 1.21.1, which builds the materials of every wood type before the mods have registered theirs ("Sheets loaded too early", signs without
 * textures). The reads are answered from here instead ({@code mc-fields.tsv}).
 */
public final class SheetIds1201 {
    private SheetIds1201() {}

    public static ResourceLocation shulker() {
        return atlas("shulker_boxes");
    }

    public static ResourceLocation bed() {
        return atlas("beds");
    }

    public static ResourceLocation banner() {
        return atlas("banner_patterns");
    }

    public static ResourceLocation shield() {
        return atlas("shield_patterns");
    }

    public static ResourceLocation sign() {
        return atlas("signs");
    }

    public static ResourceLocation chest() {
        return atlas("chest");
    }

    public static ResourceLocation armorTrims() {
        return atlas("armor_trims");
    }

    private static ResourceLocation atlas(String name) {
        return ResourceLocation.withDefaultNamespace("textures/atlas/" + name + ".png");
    }
}
