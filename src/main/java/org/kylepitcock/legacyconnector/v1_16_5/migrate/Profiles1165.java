package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import com.mojang.authlib.GameProfile;
import com.mojang.authlib.minecraft.MinecraftProfileTexture;
import com.mojang.authlib.minecraft.MinecraftProfileTextures;
import com.mojang.authlib.minecraft.MinecraftSessionService;
import java.util.EnumMap;
import java.util.Map;

/**
 * 1.16's authlib {@code MinecraftSessionService.getTextures(profile, requireSecure)}: authlib 5 returns the textures as a record (skin, cape, elytra)
 * and checks the signature itself, so the map 1.16 callers read is built from it. Stage A1 row in {@code forward/1.16.5/mc-calls.tsv}, "profile textures
 * (round 10, fork B)".
 */
public final class Profiles1165 {
    private Profiles1165() {}

    public static Map<MinecraftProfileTexture.Type, MinecraftProfileTexture> getTextures(MinecraftSessionService service, GameProfile profile, boolean requireSecure) {
        Map<MinecraftProfileTexture.Type, MinecraftProfileTexture> out = new EnumMap<>(MinecraftProfileTexture.Type.class);
        MinecraftProfileTextures textures = service.getTextures(profile);
        if (textures == null) return out;
        if (textures.skin() != null) out.put(MinecraftProfileTexture.Type.SKIN, textures.skin());
        if (textures.cape() != null) out.put(MinecraftProfileTexture.Type.CAPE, textures.cape());
        if (textures.elytra() != null) out.put(MinecraftProfileTexture.Type.ELYTRA, textures.elytra());
        return out;
    }
}
