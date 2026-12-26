package legacyconnector.v1_12_2.net.minecraft.client.stream;

import java.util.HashMap;
import java.util.Map;

/** 1.8.9's description of a moment of a broadcast: a name, a text for people and up to 51 named values. */
public class Metadata {
    private final String name;
    private String description;
    private Map<String, String> payload;

    public Metadata(String nameIn, String descriptionIn) {
        this.name = nameIn;
        this.description = descriptionIn;
    }

    public Metadata(String nameIn) {
        this(nameIn, null);
    }

    public void func_152807_a(String descriptionIn) {
        this.description = descriptionIn;
    }

    /** The text for people, else the name. */
    public String func_152809_a() {
        return description == null ? name : description;
    }

    /** Adds a named value. */
    public void func_152808_a(String key, String value) {
        if (payload == null) payload = new HashMap<>();
        if (payload.size() > 50) throw new IllegalArgumentException("Metadata payload is full, cannot add more to it!");
        if (key == null) throw new IllegalArgumentException("Metadata payload key cannot be null!");
        if (key.length() > 255) throw new IllegalArgumentException("Metadata payload key is too long!");
        if (value == null) throw new IllegalArgumentException("Metadata payload value cannot be null!");
        if (value.length() > 255) throw new IllegalArgumentException("Metadata payload value is too long!");
        payload.put(key, value);
    }

    /** The named values as JSON, null without any. */
    public String func_152806_b() {
        return payload == null || payload.isEmpty() ? null : new com.google.gson.Gson().toJson(payload);
    }

    public String func_152810_c() {
        return name;
    }

    @Override
    public String toString() {
        return com.google.common.base.MoreObjects.toStringHelper(this).add("name", name).add("description", description).add("data", func_152806_b()).toString();
    }
}
