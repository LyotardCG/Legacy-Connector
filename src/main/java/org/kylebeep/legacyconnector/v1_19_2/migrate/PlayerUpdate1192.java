package org.kylebeep.legacyconnector.v1_19_2.migrate;

import com.mojang.authlib.GameProfile;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.RemoteChatSession;
import net.minecraft.util.SignatureValidator;
import net.minecraft.world.entity.player.ProfilePublicKey;
import net.minecraft.world.level.GameType;
import org.jetbrains.annotations.Nullable;

/**
 * {@code ClientboundPlayerInfoPacket.PlayerUpdate} up to 1.19.2: one player of the player info packet. 1.19.3 replaced the packet; mods still build the
 * entry, to make a {@code PlayerInfo} of their own from it or to put it into the packet ({@link PlayerInfoPacket1192}).
 */
public class PlayerUpdate1192 {
    private final GameProfile profile;
    private final int latency;
    private final GameType gameMode;
    @Nullable
    private final Component displayName;
    @Nullable
    private final ProfilePublicKey.Data profilePublicKey;
    /** The session 1.21.1 sends with a player who is added ({@link PlayerInfoPacket1192}); 1.19.2 had the key instead. */
    @Nullable
    RemoteChatSession.Data chatSession;

    /** Up to 1.16: an inner class of the packet it is an entry of. */
    public PlayerUpdate1192(PlayerInfoPacket1192 packet, GameProfile profile, int latency, @Nullable GameType gameMode, @Nullable Component displayName) {
        this(profile, latency, gameMode, displayName, null);
    }

    /** 1.17 and 1.18. */
    public PlayerUpdate1192(GameProfile profile, int latency, @Nullable GameType gameMode, @Nullable Component displayName) {
        this(profile, latency, gameMode, displayName, null);
    }

    /** 1.19.2. */
    public PlayerUpdate1192(GameProfile profile, int latency, @Nullable GameType gameMode, @Nullable Component displayName,
            @Nullable ProfilePublicKey.Data profilePublicKey) {
        this.profile = profile;
        this.latency = latency;
        this.gameMode = gameMode;
        this.displayName = displayName;
        this.profilePublicKey = profilePublicKey;
    }

    public GameProfile getProfile() {
        return profile;
    }

    public int getLatency() {
        return latency;
    }

    public GameType getGameMode() {
        return gameMode;
    }

    @Nullable
    public Component getDisplayName() {
        return displayName;
    }

    @Nullable
    public ProfilePublicKey.Data getProfilePublicKey() {
        return profilePublicKey;
    }

    @Override
    public String toString() {
        return "PlayerUpdate[profile=" + profile + ", latency=" + latency + ", gameMode=" + gameMode + ", displayName=" + displayName + "]";
    }

    /** {@code new PlayerInfo(update)} (up to 1.18.2). */
    public static PlayerInfo playerInfo(PlayerUpdate1192 update) {
        return playerInfo(update, null, false);
    }

    /** {@code new PlayerInfo(update, validator, enforceSecureChat)} (1.19.2): 1.21.1 takes the profile and sets the rest from the packet's actions. */
    public static PlayerInfo playerInfo(PlayerUpdate1192 update, @Nullable SignatureValidator validator, boolean enforceSecureChat) {
        PlayerInfo info = new PlayerInfo(update.profile, enforceSecureChat);
        fill(info, update);
        return info;
    }

    /** The profile for the super call of a mod's own {@code PlayerInfo}. */
    public static GameProfile profile(PlayerUpdate1192 update) {
        return update.profile;
    }

    /** What the 1.21.1 constructor does not take (called after it, also after a subclass's super call: the types a rewritten constructor passes). */
    public static void fill(Object playerInfo, Object playerUpdate) {
        PlayerInfo info = (PlayerInfo) playerInfo;
        PlayerUpdate1192 update = (PlayerUpdate1192) playerUpdate;
        if (update.gameMode != null) info.setGameMode(update.gameMode);
        info.setLatency(update.latency);
        info.setTabListDisplayName(update.displayName);
    }
}
