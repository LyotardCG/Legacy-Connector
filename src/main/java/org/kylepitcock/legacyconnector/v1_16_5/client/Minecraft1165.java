package org.kylepitcock.legacyconnector.v1_16_5.client;

import com.mojang.authlib.properties.PropertyMap;
import net.minecraft.CrashReport;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.resources.language.LanguageManager;

/**
 * Forward stage A1, 1.16 {@code Minecraft} members whose shape changed. {@code fillReport(languages, version, options, report)} gained the game as
 * its first argument (1.18); {@code getProfileProperties()} was the signed-in user's profile properties (fetched once, the session service's answer),
 * which 1.20.2 keeps on the user's game profile.
 */
public final class Minecraft1165 {
    private Minecraft1165() {
    }

    public static void fillReport(LanguageManager languages, String version, Options options, CrashReport report) {
        Minecraft.fillReport(Minecraft.getInstance(), languages, version, options, report);
    }

    public static PropertyMap getProfileProperties(Minecraft minecraft) {
        return minecraft.getGameProfile().getProperties();
    }
}
