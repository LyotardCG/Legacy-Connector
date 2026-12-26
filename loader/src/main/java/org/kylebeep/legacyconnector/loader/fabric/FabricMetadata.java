package org.kylebeep.legacyconnector.loader.fabric;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/** A jar's fabric.mod.json: what the Fabric lane reads of it, and the form Connector gets. */
public final class FabricMetadata {
    static final String FILE = "fabric.mod.json";
    private static final String HOST = "1.21.1";
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    /** Fabric API's own modules; which modules exist differs per version, so a mod's dependency on one becomes one on the whole API. */
    private static final Pattern API_MODULE = Pattern.compile("fabric|fabric-api|fabric-api-base|fabric-(?!permissions-api-)[a-z-]+-v\\d+");

    public final JsonObject json;

    private FabricMetadata(JsonObject json) {
        this.json = json;
    }

    static FabricMetadata parse(byte[] data) {
        // lenient like Fabric Loader's reader: some mods have raw line breaks in their description
        var reader = new com.google.gson.stream.JsonReader(new StringReader(new String(data, StandardCharsets.UTF_8)));
        reader.setLenient(true);
        JsonElement e = JsonParser.parseReader(reader);
        return e.isJsonObject() ? new FabricMetadata(e.getAsJsonObject()) : null;
    }

    /** The metadata of a jar, or null when it has none that can be read. */
    public static FabricMetadata of(Path jar) {
        try (ZipFile zip = new ZipFile(jar.toFile())) {
            ZipEntry e = zip.getEntry(FILE);
            if (e == null) return null;
            try (InputStream in = zip.getInputStream(e)) {
                return parse(new org.kylebeep.legacyconnector.loader.ArchiveBudget(FabricLane.MAX_TEXT, FabricLane.MAX_TEXT).read(in));
            }
        } catch (IOException | RuntimeException e) {
            return null;
        }
    }

    /** Whether the mod says it runs on the client alone ({@code "environment": "client"}). */
    public boolean clientOnly() {
        return json.has("environment") && json.get("environment").isJsonPrimitive() && "client".equals(json.get("environment").getAsString());
    }

    public String id() {
        return string("id", "");
    }

    public String name() {
        return string("name", id());
    }

    public String version() {
        return string("version", "");
    }

    private String string(String key, String fallback) {
        return json.has(key) && json.get(key).isJsonPrimitive() ? json.get(key).getAsString() : fallback;
    }

    private JsonElement minecraft() {
        return json.has("depends") && json.get("depends").isJsonObject() ? json.getAsJsonObject("depends").get("minecraft") : null;
    }

    /** {@link #isFor} 1.20.1. */
    public boolean for1201(boolean placed) {
        return isFor(FabricSource.MC_1_20_1, placed);
    }

    /**
     * Whether this is a mod for that Minecraft version that the lane translates. A mod that admits 1.21.1 is Connector's own business. {@code placed}: the jar
     * lies in the version's folder ({@code mods/fabric-1.20.1/}), so the player says what it is, and an open range ({@code >=1.20}) or none does not keep it out.
     */
    public boolean isFor(FabricSource source, boolean placed) {
        JsonElement mc = minecraft();
        if (mc == null) return placed;
        boolean old = source.taken.stream().anyMatch(v -> FabricVersions.admits(mc, v));
        return old && (placed || !FabricVersions.admits(mc, HOST));
    }

    /** The newest version this is a mod for ({@link #isFor}, not placed) among those that are switched on, or off; null when there is none. */
    FabricSource source(boolean enabled) {
        for (FabricSource s : FabricSource.values()) if (s.enabled() == enabled && isFor(s, false)) return s;
        return null;
    }

    /** Whether the mod names a range that holds both 1.20(.1) and 1.21.1 ({@code >=1.20}). */
    boolean openRange() {
        JsonElement mc = minecraft();
        return mc != null && FabricVersions.admits(mc, HOST) && FabricSource.MC_1_20_1.taken.stream().anyMatch(v -> FabricVersions.admits(mc, v));
    }

    /** Paths of the nested jars ({@code jars}). */
    List<String> nested() {
        List<String> out = new ArrayList<>();
        if (json.has("jars") && json.get("jars").isJsonArray()) {
            for (JsonElement e : json.getAsJsonArray("jars")) if (e.isJsonObject() && e.getAsJsonObject().has("file")) out.add(e.getAsJsonObject().get("file").getAsString());
        }
        return out;
    }

    void removeNested(String path) {
        JsonArray kept = new JsonArray();
        for (JsonElement e : json.getAsJsonArray("jars")) if (!e.isJsonObject() || !e.getAsJsonObject().has("file") || !path.equals(e.getAsJsonObject().get("file").getAsString())) kept.add(e);
        json.add("jars", kept);
    }

    /** Ids of the mods this one cannot do without. */
    Set<String> depends() {
        return json.has("depends") && json.get("depends").isJsonObject() ? json.getAsJsonObject("depends").keySet() : Set.of();
    }

    /** Names of the mixin config files. */
    Set<String> mixins() {
        Set<String> out = new LinkedHashSet<>();
        if (json.has("mixins") && json.get("mixins").isJsonArray()) {
            for (JsonElement e : json.getAsJsonArray("mixins")) {
                if (e.isJsonPrimitive()) out.add(e.getAsString());
                else if (e.isJsonObject() && e.getAsJsonObject().has("config")) out.add(e.getAsJsonObject().get("config").getAsString());
            }
        }
        return out;
    }

    String accessWidener() {
        return string("accessWidener", null);
    }

    /** The metadata of the translated jar: a mod for the host version, with one dependency on Fabric API, its access widener converted already. */
    byte[] hosted() {
        JsonObject out = json.deepCopy();
        out.remove("accessWidener");
        for (String key : new String[] {"depends", "recommends", "suggests", "breaks", "conflicts"}) {
            if (!out.has(key) || !out.get(key).isJsonObject()) continue;
            JsonObject deps = out.getAsJsonObject(key);
            boolean api = false;
            for (String id : new ArrayList<>(deps.keySet())) {
                if (id.equals("minecraft")) deps.remove(id);
                else if (API_MODULE.matcher(id).matches()) {
                    deps.remove(id);
                    api = true;
                } else if (key.equals("depends") && id.equals("java")) deps.remove(id);
                // another mod's 1.20.1 range would refuse its 1.21.1 build
                else if (key.equals("depends") && !id.equals("fabricloader")) deps.addProperty(id, "*");
            }
            if (key.equals("depends")) {
                deps.addProperty("minecraft", HOST);
                if (api) deps.addProperty("fabric-api", "*");
            }
        }
        if (!out.has("depends")) {
            JsonObject deps = new JsonObject();
            deps.addProperty("minecraft", HOST);
            out.add("depends", deps);
        }
        return GSON.toJson(out).getBytes(StandardCharsets.UTF_8);
    }
}
