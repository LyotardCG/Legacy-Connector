package legacyconnector.v1_12_2.net.minecraft.network;

import com.google.gson.JsonArray;
import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonSerializationContext;
import com.google.gson.JsonSerializer;
import com.mojang.authlib.GameProfile;
import java.lang.reflect.Type;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import legacyconnector.v1_12_2.net.minecraft.network.status.server.SPacketServerInfo;
import legacyconnector.v1_12_2.net.minecraft.util.JsonUtils;
import legacyconnector.v1_12_2.net.minecraft.util.text.ITextComponent;
import net.minecraft.network.protocol.status.ServerStatus;

/** What the server list shows about a server: description, player counts, version and icon. 1.8's names of the two inner classes are kept beside 1.12's. */
public class ServerStatusResponse {
    private ITextComponent description;
    private Players players;
    private Version version;
    private String favicon;
    private volatile String json;

    public ITextComponent getServerDescription() {
        return description;
    }

    public void setServerDescription(ITextComponent description) {
        this.description = description;
        invalidateJson();
    }

    public Players getPlayers() {
        return players;
    }

    public void setPlayers(Players players) {
        this.players = players;
        invalidateJson();
    }

    /** 1.8's parameter type. */
    public void setPlayers(PlayerCountData players) {
        setPlayers((Players) players);
    }

    public Version getVersion() {
        return version;
    }

    public void setVersion(Version version) {
        this.version = version;
        invalidateJson();
    }

    /** 1.8's parameter type. */
    public void setVersion(MinecraftProtocolVersionIdentifier version) {
        setVersion((Version) version);
    }

    public void setFavicon(String faviconBlob) {
        this.favicon = faviconBlob;
        invalidateJson();
    }

    public String getFavicon() {
        return favicon;
    }

    /** Forge: the reply as text, made once until something changes. */
    public String getJson() {
        String text = json;
        if (text == null) json = text = SPacketServerInfo.GSON.toJson(this);
        return text;
    }

    /** Forge: call it after changing the player sample in place. */
    public void invalidateJson() {
        this.json = null;
    }

    /** The game's status with the same content; an icon that is no base64 PNG is left out, a missing description is empty. */
    public ServerStatus mcc$modern() {
        Optional<ServerStatus.Players> count = players == null ? Optional.empty()
                : Optional.of(new ServerStatus.Players(players.getMaxPlayers(), players.getOnlinePlayerCount(),
                        players.getPlayers() == null ? List.of() : List.of(players.getPlayers())));
        Optional<ServerStatus.Version> named = version == null ? Optional.empty() : Optional.of(new ServerStatus.Version(version.getName(), version.getProtocol()));
        Optional<ServerStatus.Favicon> icon = Optional.empty();
        if (favicon != null && favicon.startsWith(ICON)) {
            try {
                icon = Optional.of(new ServerStatus.Favicon(java.util.Base64.getDecoder().decode(favicon.substring(ICON.length()).replace("\n", ""))));
            } catch (IllegalArgumentException e) {
                // no icon
            }
        }
        return new ServerStatus(description == null ? net.minecraft.network.chat.Component.empty() : description.mcc$modern(), count, named, icon, false);
    }

    private static final String ICON = "data:image/png;base64,";

    public static ServerStatusResponse mcc$of(ServerStatus status) {
        ServerStatusResponse r = new ServerStatusResponse();
        r.description = ITextComponent.Serializer.jsonToComponent(
                net.minecraft.network.chat.Component.Serializer.toJson(status.description(), net.minecraft.core.RegistryAccess.EMPTY));
        status.players().ifPresent(p -> {
            r.players = new PlayerCountData(p.max(), p.online());
            if (!p.sample().isEmpty()) r.players.setPlayers(p.sample().toArray(new GameProfile[0]));
        });
        status.version().ifPresent(v -> r.version = new MinecraftProtocolVersionIdentifier(v.name(), v.protocol()));
        status.favicon().ifPresent(f -> r.favicon = ICON + java.util.Base64.getEncoder().encodeToString(f.iconBytes()));
        return r;
    }

    /** The player counts and the names listed with them. */
    public static class Players {
        private final int maxPlayers;
        private final int onlinePlayerCount;
        private GameProfile[] players;

        public Players(int maxOnlinePlayers, int onlinePlayers) {
            this.maxPlayers = maxOnlinePlayers;
            this.onlinePlayerCount = onlinePlayers;
        }

        public int getMaxPlayers() {
            return maxPlayers;
        }

        public int getOnlinePlayerCount() {
            return onlinePlayerCount;
        }

        public GameProfile[] getPlayers() {
            return players;
        }

        public void setPlayers(GameProfile[] players) {
            this.players = players;
        }

        public static class Serializer implements JsonDeserializer<Players>, JsonSerializer<Players> {
            @Override
            public Players deserialize(JsonElement json, Type type, JsonDeserializationContext context) throws JsonParseException {
                JsonObject o = JsonUtils.getJsonObject(json, "players");
                Players out = new PlayerCountData(JsonUtils.getInt(o, "max"), JsonUtils.getInt(o, "online"));
                if (o.has("sample") && o.get("sample").isJsonArray() && !o.getAsJsonArray("sample").isEmpty()) {
                    JsonArray sample = o.getAsJsonArray("sample");
                    GameProfile[] profiles = new GameProfile[sample.size()];
                    for (int i = 0; i < profiles.length; i++) {
                        JsonObject one = JsonUtils.getJsonObject(sample.get(i), "player[" + i + "]");
                        profiles[i] = new GameProfile(UUID.fromString(JsonUtils.getString(one, "id")), JsonUtils.getString(one, "name"));
                    }
                    out.setPlayers(profiles);
                }
                return out;
            }

            @Override
            public JsonElement serialize(Players players, Type type, JsonSerializationContext context) {
                JsonObject o = new JsonObject();
                o.addProperty("max", players.getMaxPlayers());
                o.addProperty("online", players.getOnlinePlayerCount());
                if (players.getPlayers() != null && players.getPlayers().length > 0) {
                    JsonArray sample = new JsonArray();
                    for (GameProfile profile : players.getPlayers()) {
                        JsonObject one = new JsonObject();
                        one.addProperty("id", profile.getId() == null ? "" : profile.getId().toString());
                        one.addProperty("name", profile.getName());
                        sample.add(one);
                    }
                    o.add("sample", sample);
                }
                return o;
            }
        }
    }

    /** The version name and the protocol number. */
    public static class Version {
        private final String name;
        private final int protocol;

        public Version(String nameIn, int protocolIn) {
            this.name = nameIn;
            this.protocol = protocolIn;
        }

        public String getName() {
            return name;
        }

        public int getProtocol() {
            return protocol;
        }

        public static class Serializer implements JsonDeserializer<Version>, JsonSerializer<Version> {
            @Override
            public Version deserialize(JsonElement json, Type type, JsonDeserializationContext context) throws JsonParseException {
                JsonObject o = JsonUtils.getJsonObject(json, "version");
                return new MinecraftProtocolVersionIdentifier(JsonUtils.getString(o, "name"), JsonUtils.getInt(o, "protocol"));
            }

            @Override
            public JsonElement serialize(Version version, Type type, JsonSerializationContext context) {
                JsonObject o = new JsonObject();
                o.addProperty("name", version.getName());
                o.addProperty("protocol", version.getProtocol());
                return o;
            }
        }
    }

    /** 1.8's name of {@link Players}. */
    public static class PlayerCountData extends Players {
        public PlayerCountData(int maxOnlinePlayers, int onlinePlayers) {
            super(maxOnlinePlayers, onlinePlayers);
        }

        public static PlayerCountData mcc$of(Players p) {
            if (p == null || p instanceof PlayerCountData) return (PlayerCountData) p;
            PlayerCountData out = new PlayerCountData(p.getMaxPlayers(), p.getOnlinePlayerCount());
            out.setPlayers(p.getPlayers());
            return out;
        }
    }

    /** 1.8's name of {@link Version}. */
    public static class MinecraftProtocolVersionIdentifier extends Version {
        public MinecraftProtocolVersionIdentifier(String nameIn, int protocolIn) {
            super(nameIn, protocolIn);
        }

        public static MinecraftProtocolVersionIdentifier mcc$of(Version v) {
            if (v == null || v instanceof MinecraftProtocolVersionIdentifier) return (MinecraftProtocolVersionIdentifier) v;
            return new MinecraftProtocolVersionIdentifier(v.getName(), v.getProtocol());
        }
    }

    /** The whole reply. The original also wrote and read the loader's mod list here; the game's own reply carries the modern one. */
    public static class Serializer implements JsonDeserializer<ServerStatusResponse>, JsonSerializer<ServerStatusResponse> {
        @Override
        public ServerStatusResponse deserialize(JsonElement json, Type type, JsonDeserializationContext context) throws JsonParseException {
            JsonObject o = JsonUtils.getJsonObject(json, "status");
            ServerStatusResponse out = new ServerStatusResponse();
            if (o.has("description")) out.setServerDescription(ITextComponent.Serializer.jsonToComponent(o.get("description").toString()));
            if (o.has("players")) out.setPlayers((Players) context.deserialize(o.get("players"), Players.class));
            if (o.has("version")) out.setVersion((Version) context.deserialize(o.get("version"), Version.class));
            if (o.has("favicon")) out.setFavicon(JsonUtils.getString(o, "favicon"));
            return out;
        }

        @Override
        public JsonElement serialize(ServerStatusResponse status, Type type, JsonSerializationContext context) {
            JsonObject o = new JsonObject();
            if (status.getServerDescription() != null) {
                o.add("description", com.google.gson.JsonParser.parseString(ITextComponent.Serializer.componentToJson(status.getServerDescription())));
            }
            if (status.getPlayers() != null) o.add("players", context.serialize(status.getPlayers(), Players.class));
            if (status.getVersion() != null) o.add("version", context.serialize(status.getVersion(), Version.class));
            if (status.getFavicon() != null) o.addProperty("favicon", status.getFavicon());
            return o;
        }
    }
}
