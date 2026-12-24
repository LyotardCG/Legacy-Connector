package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import com.mojang.authlib.GameProfile;
import com.mojang.authlib.minecraft.MinecraftProfileTexture;
import com.mojang.authlib.minecraft.MinecraftProfileTextures;
import com.mojang.authlib.minecraft.MinecraftSessionService;
import com.mojang.authlib.yggdrasil.YggdrasilAuthenticationService;
import com.mojang.authlib.yggdrasil.response.MinecraftProfilePropertiesResponse;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.EnumMap;
import java.util.Map;

/**
 * Members of authlib 4 (Minecraft 1.20.1) that authlib 6 (1.21.1) removed, for translated mods' calls ({@code mc-calls.tsv}). Record accessors that only
 * lost their {@code get} prefix are renamed in place by the table; the rest are here.
 */
public final class AuthlibCompat {
    private AuthlibCompat() {
    }

    /** authlib 4's {@code getError()}, {@code getErrorMessage()} and {@code getCause()} of a profile response: authlib 6 throws on an error instead, so a response it hands out has none. */
    public static String noError(MinecraftProfilePropertiesResponse response) {
        return null;
    }

    /**
     * authlib 4's {@code MinecraftSessionService.getTextures(profile, requireSecure)}: the profile's textures by type (empty when it has none). authlib 6
     * checks the signature itself; when the caller required a secure answer only signed textures count (authlib 4 threw InsecureTextureException there,
     * which callers caught and treated as no textures).
     */
    public static Map<MinecraftProfileTexture.Type, MinecraftProfileTexture> getTextures(MinecraftSessionService service, GameProfile profile, boolean requireSecure) {
        Map<MinecraftProfileTexture.Type, MinecraftProfileTexture> out = new EnumMap<>(MinecraftProfileTexture.Type.class);
        MinecraftProfileTextures textures = service.getTextures(profile);
        if (textures == null) return out;
        if (requireSecure && textures.signatureState() != com.mojang.authlib.SignatureState.SIGNED) return out;
        if (textures.skin() != null) out.put(MinecraftProfileTexture.Type.SKIN, textures.skin());
        if (textures.cape() != null) out.put(MinecraftProfileTexture.Type.CAPE, textures.cape());
        if (textures.elytra() != null) out.put(MinecraftProfileTexture.Type.ELYTRA, textures.elytra());
        return out;
    }

    /**
     * authlib 4's {@code HttpAuthenticationService.performGetRequest(URL)}: a GET through the service's proxy (15 s timeouts) that answers the body, or the
     * error body when the server answered an error status; IOException when neither could be read.
     */
    public static String performGetRequest(YggdrasilAuthenticationService service, URL url) throws IOException {
        HttpURLConnection connection = (HttpURLConnection) url.openConnection(service.getProxy());
        connection.setConnectTimeout(15000);
        connection.setReadTimeout(15000);
        connection.setUseCaches(false);
        try (InputStream in = connection.getInputStream()) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            InputStream err = connection.getErrorStream();
            if (err == null) throw e;
            try (err) {
                return new String(err.readAllBytes(), StandardCharsets.UTF_8);
            }
        }
    }
}
