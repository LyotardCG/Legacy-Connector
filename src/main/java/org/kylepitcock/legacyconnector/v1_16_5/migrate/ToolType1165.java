package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

/**
 * Forge 36's {@code net.minecraftforge.common.ToolType} (removed in Forge 37, where mining tags and tool actions replaced it); the loader renames the
 * class to this one ({@code forward/1.16.5/forge-classes.tsv}). What a block or item says with it becomes native data in {@link Harvest1165}.
 */
public final class ToolType1165 {
    private static final Pattern VALID_NAME = Pattern.compile("[^a-z_]");
    private static final Map<String, ToolType1165> VALUES = new ConcurrentHashMap<>();

    public static final ToolType1165 AXE = get("axe");
    public static final ToolType1165 HOE = get("hoe");
    public static final ToolType1165 PICKAXE = get("pickaxe");
    public static final ToolType1165 SHOVEL = get("shovel");

    /** The tool type of that name, made on first request (Forge 36: only lower-case letters and underscores). */
    public static ToolType1165 get(String name) {
        if (VALID_NAME.matcher(name).find()) throw new IllegalArgumentException("ToolType name can only contain [a-z_]: " + name);
        return VALUES.computeIfAbsent(name, ToolType1165::new);
    }

    private final String name;

    private ToolType1165(String name) {
        this.name = name;
    }

    public String getName() {
        return name;
    }

    @Override
    public String toString() {
        return name;
    }
}
