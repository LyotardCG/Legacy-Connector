package org.kylebeep.legacyconnector.loader.resource;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Vanilla block and item models of older versions that 1.21.1 no longer has under that name (redstone_dot, melon_stem_growth3, oak_bark,
 * sandstone_outer_stairs, flower_pot_rose, ...), which 1.12 blockstates name as models and 1.12 model files name as parents. Each one is
 * written back as a small model file of the {@code minecraft} namespace (the way {@link LegacyResourceConverter} already generates the vine
 * models), either an alias of the model 1.21.1 renamed it to or a definition of the same geometry, so a reference by the old name resolves
 * wherever it is read (the game's model loader, {@code Assets1122}'s blockstate conversion). A jar gets only the files its own JSON names.
 * The names come from {@code vanilla-model-names.tsv}, which {@code tools/compat/vanilla_model_names.py} makes from the game's own model lists; the shapes
 * that no model of 1.21.1 has (1.8's one model per set of connections) are built here.
 */
public final class VanillaModelShims {
    private static final String TABLE = "/legacyconnector/resource/vanilla-model-names.tsv";
    /** Old name to {@code PARENT[<TAB>SLOT=TEXTURE,...]}; {@code 1.12:} in front of a name that meant something else from 1.13 on. */
    private static final Map<String, String> NAMES = new HashMap<>();
    private static final Map<String, String> EXACT = new LinkedHashMap<>();
    private static final Pattern STAIRS = Pattern.compile("(.+)_(inner|outer)_stairs");
    private static final Pattern DOOR = Pattern.compile("(acacia|birch|dark_oak|jungle|spruce|oak|wooden)_door_(bottom|top)(_rh)?");
    private static final Pattern CONNECTED = Pattern.compile("(fence|wall|pane|bars)_(?=[nsew])(n?)(s?)(e?)(w?)(_above)?");
    private static final Pattern FIRE = Pattern.compile("fire_(?=[nsew])(n?)(s?)(e?)(w?)(u[12])?(_flip)?");
    private static final Pattern REDSTONE = Pattern.compile("redstone_(none|(?:u?[nsew])+)");
    private static final Pattern TRIPWIRE = Pattern.compile("tripwire_(attached_)?suspended_(?=[nsew])(n?)(s?)(e?)(w?)");
    private static final Pattern BREWING = Pattern.compile("brewing_stand_(?:empty|bottles_([123]+))");
    private static final Map<String, String> STAIR_MATERIALS = new LinkedHashMap<>();
    private static final String[] WOODS = {"oak", "spruce", "birch", "jungle", "acacia", "dark_oak"};

    static {
        try (InputStream in = VanillaModelShims.class.getResourceAsStream(TABLE)) {
            if (in == null) throw new IllegalStateException(TABLE + " is missing");
            BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            for (String line; (line = r.readLine()) != null; ) {
                int tab = line.indexOf('\t');
                if (tab > 0 && line.charAt(0) != '#') NAMES.put(line.substring(0, tab), line.substring(tab + 1).replace("shape:", ""));
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }

        EXACT.put("block/column_side", "{\"parent\":\"minecraft:block/block\",\"textures\":{\"particle\":\"#side\"},\"elements\":[{\"from\":[0,0,0],\"to\":[16,16,16],"
                + "\"faces\":{\"north\":{\"texture\":\"#side\",\"cullface\":\"north\"},\"east\":{\"texture\":\"#side\",\"cullface\":\"east\"},"
                + "\"south\":{\"texture\":\"#side\",\"cullface\":\"south\"},\"west\":{\"texture\":\"#side\",\"cullface\":\"west\"}}}]}");
        // 1.13 draws beds in code; the bed's own textures are gone from the block atlas, a mod's bed names its own
        EXACT.put("block/bed_head", bed("\"south\""));
        EXACT.put("block/bed_foot", bed("\"north\""));
        EXACT.put("block/pressure_plate_inventory", "{\"parent\":\"minecraft:block/block\",\"textures\":{\"particle\":\"#texture\"},\"elements\":["
                + plain("1,6,1", "15,10,15", "texture", "down up north south west east") + "]}");

        STAIR_MATERIALS.put("sandstone", "sandstone_bottom|sandstone_top|sandstone");
        STAIR_MATERIALS.put("red_sandstone", "red_sandstone_bottom|red_sandstone_top|red_sandstone");
        STAIR_MATERIALS.put("brick", "bricks|bricks|bricks");
        STAIR_MATERIALS.put("stone_brick", "stone_bricks|stone_bricks|stone_bricks");
        STAIR_MATERIALS.put("nether_brick", "nether_bricks|nether_bricks|nether_bricks");
        STAIR_MATERIALS.put("quartz", "quartz_block_bottom|quartz_block_top|quartz_block_side");
        STAIR_MATERIALS.put("purpur", "purpur_block|purpur_block|purpur_block");
        STAIR_MATERIALS.put("cobblestone", "cobblestone|cobblestone|cobblestone");
        STAIR_MATERIALS.put("stone", "cobblestone|cobblestone|cobblestone");
        for (String wood : WOODS) STAIR_MATERIALS.put(wood, wood + "_planks|" + wood + "_planks|" + wood + "_planks");
        STAIR_MATERIALS.put("wood", "oak_planks|oak_planks|oak_planks");
    }

    private VanillaModelShims() {}

    /**
     * The model file ({@code models/<path>.json}, so {@code block/redstone_dot}) of a 1.12 vanilla model that 1.21.1 lacks, as JSON bytes; null for
     * every other path (a name 1.21.1 still has must stay vanilla's).
     */
    public static byte[] json(String path) {
        return json(path, false);
    }

    /** {@link #json(String)} for a mod of 1.13.2 or later ({@code flattened}), where a few names mean something else ({@code block/grass} is the plant). */
    public static byte[] json(String path, boolean flattened) {
        String s = text(path, flattened);
        return s == null ? null : s.getBytes(StandardCharsets.UTF_8);
    }

    /**
     * Writes the shims for the vanilla models that {@code refs} name (a blockstate of 1.12 relative to {@code models/block/}, everything else by path),
     * and for the parents of those, into {@code files}, where none of that name is.
     */
    static int add(java.util.Collection<String> refs, boolean flattened, Map<String, byte[]> files) {
        int added = 0;
        java.util.Deque<String> queue = new java.util.ArrayDeque<>(refs);
        while (!queue.isEmpty()) {
            String ref = queue.poll();
            int colon = ref.indexOf(':');
            if (colon >= 0 && !ref.startsWith("minecraft:")) continue;
            String path = ref.substring(colon + 1);
            for (String candidate : flattened ? new String[] {path} : new String[] {path, "block/" + path}) {
                // block/grass is another model for the newer mods beside it: a jar's own files name the renamed one instead (MODEL_RENAMES, Assets1122)
                if (!flattened && NAMES.containsKey("1.12:" + candidate)) continue;
                byte[] json = json(candidate, flattened);
                if (json == null || files.putIfAbsent("assets/minecraft/models/" + candidate + ".json", json) != null) continue;
                added++;
                Matcher m = PARENT.matcher(new String(json, StandardCharsets.UTF_8));
                if (m.find()) queue.add("minecraft:" + m.group(1)); // block/cobblestone_wall_n is a block/wall_n
            }
        }
        return added;
    }

    /** The models a blockstate or model file names: a variant's or an override's model, a submodel, a parent. */
    private static final Pattern REFS = Pattern.compile("\"(?:model|parent|submodel)\"\\s*:\\s*\"([^\"]+)\"");

    static void collect(byte[] json, java.util.Collection<String> refs) {
        Matcher m = REFS.matcher(new String(json, StandardCharsets.UTF_8));
        while (m.find()) refs.add(m.group(1));
    }

    private static final Pattern PARENT = Pattern.compile("\"parent\":\"minecraft:([^\"]+)\"");

    private static String named(String row) {
        int tab = row.indexOf('\t');
        StringBuilder out = new StringBuilder("{\"parent\":\"minecraft:").append(tab < 0 ? row : row.substring(0, tab)).append('"');
        if (tab >= 0) {
            String separator = ",\"textures\":{";
            for (String slot : row.substring(tab + 1).split(",")) {
                int eq = slot.indexOf('=');
                String texture = slot.substring(eq + 1);
                out.append(separator).append('"').append(slot, 0, eq).append("\":\"").append(texture.startsWith("#") ? "" : "minecraft:").append(texture).append('"');
                separator = ",";
            }
            out.append('}');
        }
        return out.append('}').toString();
    }

    private static String text(String path, boolean flattened) {
        String row = flattened ? null : NAMES.get("1.12:" + path);
        if (row == null) row = NAMES.get(path);
        if (row != null) return named(row);
        String exact = EXACT.get(path);
        if (exact != null) return exact;
        if (!path.startsWith("block/")) return null;
        String name = path.substring("block/".length());
        String vine = LegacyResourceConverter.vineModel(name);
        if (vine != null) return vine;
        Matcher m = STAIRS.matcher(name);
        if (m.matches() && STAIR_MATERIALS.containsKey(m.group(1))) {
            String[] t = STAIR_MATERIALS.get(m.group(1)).split("\\|");
            return "{\"parent\":\"minecraft:block/" + m.group(2) + "_stairs\",\"textures\":{\"bottom\":\"minecraft:block/" + t[0] + "\",\"top\":\"minecraft:block/" + t[1]
                    + "\",\"side\":\"minecraft:block/" + t[2] + "\"}}";
        }
        m = DOOR.matcher(name);
        if (m.matches()) {
            String wood = m.group(1).equals("wooden") ? "oak" : m.group(1);
            String parent = "door_" + m.group(2) + (m.group(3) != null ? "_right" : "_left");
            return "{\"parent\":\"minecraft:block/" + parent + "\",\"textures\":{\"bottom\":\"minecraft:block/" + wood + "_door_bottom\",\"top\":\"minecraft:block/" + wood
                    + "_door_top\"}}";
        }
        m = CONNECTED.matcher(name);
        if (m.matches() && (m.group(6) == null || name.equals("wall_ns_above"))) {
            return connected(m.group(1), !m.group(2).isEmpty(), !m.group(3).isEmpty(), !m.group(4).isEmpty(), !m.group(5).isEmpty(), m.group(6) != null);
        }
        m = FIRE.matcher(name);
        if (m.matches()) return fire(!m.group(1).isEmpty(), !m.group(2).isEmpty(), !m.group(3).isEmpty(), !m.group(4).isEmpty(), m.group(5), m.group(6) != null);
        m = REDSTONE.matcher(name);
        if (m.matches()) return redstone(m.group(1));
        m = TRIPWIRE.matcher(name);
        if (m.matches()) return tripwire(m.group(1) != null, !m.group(2).isEmpty(), !m.group(3).isEmpty(), !m.group(4).isEmpty(), !m.group(5).isEmpty());
        m = BREWING.matcher(name);
        if (m.matches()) return brewingStand(m.group(1) == null ? "" : m.group(1));
        return null;
    }

    /**
     * A fence, wall or glass pane of 1.8 to its neighbours on the given sides, in one model ({@code fence_nse}, {@code wall_ns_above}, {@code pane_ne}):
     * 1.8 had one model per set of connections, which the blockstate turned; 1.9 puts the block together from a post and sides instead. Texture slots
     * "texture", "wall", and "pane" and "edge".
     */
    private static String connected(String kind, boolean n, boolean s, boolean e, boolean w, boolean above) {
        StringBuilder out = new StringBuilder();
        switch (kind) {
            case "fence" -> {
                box(out, "texture", 6, 0, 6, 10, 16, 10, "down up north south west east");
                for (int y : new int[] {12, 6}) {
                    if (n || s) box(out, "texture", 7, y, n ? 0 : 7, 9, y + 3, s ? 16 : 9, "down up west east" + (n ? " north" : "") + (s ? " south" : ""));
                    if (e || w) box(out, "texture", w ? 0 : 7, y, 7, e ? 16 : 9, y + 3, 9, "down up north south" + (w ? " west" : "") + (e ? " east" : ""));
                }
            }
            case "wall" -> {
                boolean straight = n && s && !e && !w;
                if (!straight || above) box(out, "wall", 4, 0, 4, 12, 16, 12, "down up north south west east");
                if (straight) {
                    box(out, "wall", 5, 0, 0, 11, 13, 16, "down up north south west east");
                } else {
                    if (n) box(out, "wall", 5, 0, 0, 11, 13, 4, "down up north west east");
                    if (s) box(out, "wall", 5, 0, 12, 11, 13, 16, "down up south west east");
                    if (e) box(out, "wall", 12, 0, 5, 16, 13, 11, "down up north south east");
                    if (w) box(out, "wall", 0, 0, 5, 4, 13, 11, "down up north south west");
                }
            }
            case "bars" -> {
                if (n || s) bars(out, true, n ? 0 : 8, s ? 16 : 8);
                if (e || w) bars(out, false, w ? 0 : 8, e ? 16 : 8);
            }
            default -> {
                if (n || s) pane(out, true, n ? 0 : e && w ? 9 : 7, s ? 16 : e && w ? 7 : 9);
                if (e || w) pane(out, false, w ? 0 : n || s ? 9 : 7, e ? 16 : n || s ? 7 : 9);
            }
        }
        if (kind.equals("bars")) {
            return "{\"ambientocclusion\":false,\"textures\":{\"particle\":\"minecraft:block/iron_bars\",\"bars\":\"minecraft:block/iron_bars\",\"edge\":\"minecraft:block/iron_bars\"},"
                    + "\"elements\":[" + out + "]}";
        }
        String slot = kind.equals("fence") ? "texture" : kind;
        return "{" + (slot.equals("pane") ? "\"ambientocclusion\":false," : "") + "\"textures\":{\"particle\":\"#" + slot + "\"},\"elements\":[" + out + "]}";
    }

    /** A box with the named faces, each showing the part of the texture it covers; a face on the block's border is hidden by a full neighbour. */
    private static void box(StringBuilder out, String slot, int x0, int y0, int z0, int x1, int y1, int z1, String faces) {
        element(out, x0, y0, z0, x1, y1, z1, "");
        String separator = "";
        for (String side : faces.split(" ")) {
            // the short walls to the east and west show the lower and upper face of the ones to the north and south, turned
            boolean turned = slot.equals("wall") && x1 - x0 == 4;
            String uv = switch (side) {
                case "down", "up" -> turned ? z0 + "," + x0 + "," + z1 + "," + x1 : x0 + "," + z0 + "," + x1 + "," + z1;
                case "north", "south" -> x0 + "," + (16 - y1) + "," + x1 + "," + (16 - y0);
                default -> z0 + "," + (16 - y1) + "," + z1 + "," + (16 - y0);
            };
            boolean border = switch (side) {
                case "down" -> y0 == 0;
                case "up" -> y1 == 16;
                case "north" -> z0 == 0;
                case "south" -> z1 == 16;
                case "west" -> x0 == 0;
                default -> x1 == 16;
            };
            out.append(separator).append(face(side, "", uv, slot, border));
            separator = ",";
        }
        out.append("}}");
    }

    /** A pane from {@code a} to {@code b}, 2 pixels thick, along the z axis or the x axis. */
    private static void pane(StringBuilder out, boolean alongZ, int a, int b) {
        if (alongZ) element(out, 7, 0, a, 9, 16, b, "\"shade\":false,");
        else element(out, a, 0, 7, b, 16, 9, "\"shade\":false,");
        String top = "7," + a + ",9," + b;
        String extra = alongZ ? "" : "\"rotation\":90,"; // the edge texture runs along z
        String back = (16 - a) + ",0," + (16 - b) + ",16", front = a + ",0," + b + ",16", cap = "7,0,9,16";
        String mirrored = (16 - b) + ",0," + (16 - a) + ",16";
        out.append(face("down", extra, top, "edge", false)).append(',').append(face("up", extra, top, "edge", false)).append(',');
        if (alongZ) {
            out.append(face("north", "", cap, "edge", a == 0)).append(',').append(face("south", "", cap, "edge", b == 16)).append(',')
                    .append(face("west", "", back, "pane", false)).append(',').append(face("east", "", mirrored, "pane", false));
        } else {
            out.append(face("north", "", b + ",0," + a + ",16", "pane", false)).append(',').append(face("south", "", front, "pane", false)).append(',')
                    .append(face("west", "", cap, "edge", a == 0)).append(',').append(face("east", "", cap, "edge", b == 16));
        }
        out.append("}}");
    }

    /** Iron bars from {@code a} to {@code b}: the sheet in the middle and the narrow edges on top, below and at the block's border. */
    private static void bars(StringBuilder out, boolean alongZ, int a, int b) {
        String sheet = a + ",0," + b + ",16", back = (16 - b) + ",0," + (16 - a) + ",16", rail = "7," + a + ",9," + b;
        String sep = out.length() > 0 ? "," : "";
        if (alongZ) {
            out.append(sep).append(box("8,0," + a, "8,16," + b, "", quad("west", sheet, "bars", ""), quad("east", back, "bars", "")));
            out.append(',').append(box("7,0.005," + a, "9,15.995," + b, "", quad("down", rail, "edge", ""), quad("up", rail, "edge", "")));
            if (a == 0) out.append(',').append(box("7,0,0", "9,16,0", "", quad("north", "7,0,9,16", "edge", ",\"cullface\":\"north\"")));
            if (b == 16) out.append(',').append(box("7,0,16", "9,16,16", "", quad("south", "7,0,9,16", "edge", ",\"cullface\":\"south\"")));
        } else {
            out.append(sep).append(box(a + ",0,8", b + ",16,8", "", quad("north", back, "bars", ""), quad("south", sheet, "bars", "")));
            out.append(',').append(box(a + ",0.005,7", b + ",15.995,9", "", quad("down", rail, "edge", ",\"rotation\":90"), quad("up", rail, "edge", ",\"rotation\":90")));
            if (a == 0) out.append(',').append(box("0,0,7", "0,16,9", "", quad("west", "7,0,9,16", "edge", ",\"cullface\":\"west\"")));
            if (b == 16) out.append(',').append(box("16,0,7", "16,16,9", "", quad("east", "7,0,9,16", "edge", ",\"cullface\":\"east\"")));
        }
    }

    /** 1.8's fire on the walls around the block ({@code fire_nse}) and under the block above ({@code u1}, {@code u2}: its two directions). Slot "fire". */
    private static String fire(boolean n, boolean s, boolean e, boolean w, String up, boolean flip) {
        java.util.List<String> parts = new java.util.ArrayList<>();
        String uv = flip ? "16,0,0,16" : "0,0,16,16", flat = "\"shade\":false,";
        if (n) parts.add(box("0,1,0.01", "16,23.4,0.01", flat, quad("south", uv, "fire", ""), quad("north", uv, "fire", "")));
        if (s) parts.add(box("0,1,15.99", "16,23.4,15.99", flat, quad("south", uv, "fire", ""), quad("north", uv, "fire", "")));
        if (e) parts.add(box("15.99,1,0", "15.99,23.4,16", flat, quad("east", uv, "fire", ""), quad("west", uv, "fire", "")));
        if (w) parts.add(box("0.01,1,0", "0.01,23.4,16", flat, quad("east", uv, "fire", ""), quad("west", uv, "fire", "")));
        if (up != null) {
            boolean x = up.equals("u1");
            parts.add(box("0,16,0", "16,16,16", flat + tilt(x ? "16,16,8" : "8,16,16", x ? "z" : "x", x ? "22.5" : "-22.5"),
                    quad("down", "0,0,16,16", "fire", x ? ",\"rotation\":270" : ",\"rotation\":180")));
            parts.add(box("0,16,0", "16,16,16", flat + tilt(x ? "0,16,8" : "8,16,0", x ? "z" : "x", x ? "-22.5" : "22.5"),
                    quad("down", "0,0,16,16", "fire", x ? ",\"rotation\":90" : "")));
        }
        return "{\"ambientocclusion\":false,\"elements\":[" + String.join(",", parts) + "]}";
    }

    /**
     * 1.8's redstone wire: a letter per connected side, with a {@code u} in front where it climbs the block there ({@code redstone_nue}). A straight wire is
     * the line texture, any other the part of the cross that reaches its sides; each is drawn tinted, with an untinted overlay on it.
     */
    private static String redstone(String sides) {
        boolean n = sides.contains("n") && !sides.equals("none"), s = sides.contains("s"), e = sides.contains("e") && !sides.equals("none"), w = sides.contains("w");
        java.util.List<String> parts = new java.util.ArrayList<>();
        boolean alongZ = (n || s) && !e && !w, alongX = (e || w) && !n && !s;
        if (alongZ || alongX) {
            wire(parts, "0,0.25,0", "16,0.25,16", "up", "line", "0,0,16,16", alongZ);
        } else {
            int x0 = w ? 0 : 5, z0 = n ? 0 : 5, x1 = e ? 16 : 11, z1 = s ? 16 : 11;
            wire(parts, x0 + ",0.25," + z0, x1 + ",0.25," + z1, "up", "cross", x0 + "," + z0 + "," + x1 + "," + z1, false);
        }
        if (sides.contains("un")) wire(parts, "0,0,0.25", "16,16,0.25", "south", "line", "0,0,16,16", true);
        if (sides.contains("us")) wire(parts, "0,0,15.75", "16,16,15.75", "north", "line", "0,0,16,16", true);
        if (sides.contains("ue")) wire(parts, "15.75,0,0", "15.75,16,16", "west", "line", "0,0,16,16", true);
        if (sides.contains("uw")) wire(parts, "0.25,0,0", "0.25,16,16", "east", "line", "0,0,16,16", true);
        String m = "\"minecraft:block/redstone_dust_";
        return "{\"ambientocclusion\":false,\"textures\":{\"particle\":" + m + "dot\",\"cross\":" + m + "dot\",\"crossoverlay\":" + m + "overlay\",\"line\":" + m
                + "line0\",\"lineoverlay\":" + m + "overlay\"},\"elements\":[" + String.join(",", parts) + "]}";
    }

    private static void wire(java.util.List<String> parts, String from, String to, String side, String slot, String uv, boolean turned) {
        String extra = turned ? ",\"rotation\":90" : "";
        parts.add(box(from, to, "\"shade\":false,", quad(side, uv, slot, extra + ",\"tintindex\":0")));
        parts.add(box(from, to, "\"shade\":false,", quad(side, uv, slot + "overlay", extra)));
    }

    /** 1.8's tripwire with no block below it, two pixels higher than the other: 4 pixels of string a piece, two pieces per side (three for a lone end). */
    private static String tripwire(boolean attached, boolean n, boolean s, boolean e, boolean w) {
        java.util.List<String> parts = new java.util.ArrayList<>();
        int v = attached ? 2 : 0;
        String down = "0," + (v + 2) + ",16," + v, up = "0," + v + ",16," + (v + 2), flat = "\"shade\":false,", turn = ",\"rotation\":90";
        for (int at = 0; at < 16; at += 4) {
            boolean first = at < 8, end = at == 8 && !s && !e && !w;
            if (first ? n : s || end) parts.add(box("7.75,3.5," + at, "8.25,3.5," + (at + 4), flat, quad("down", down, "texture", turn), quad("up", up, "texture", turn)));
            if (first ? w : e) parts.add(box(at + ",3.5,7.75", at + 4 + ",3.5,8.25", flat, quad("down", down, "texture", ""), quad("up", up, "texture", "")));
        }
        return "{\"ambientocclusion\":false,\"textures\":{\"particle\":\"minecraft:block/tripwire\",\"texture\":\"minecraft:block/tripwire\"},\"elements\":["
                + String.join(",", parts) + "]}";
    }

    /** 1.8's brewing stand in one model: the rod, the three feet and an arm per slot, which shows the half of the texture with a bottle when it holds one. */
    private static String brewingStand(String bottles) {
        java.util.List<String> parts = new java.util.ArrayList<>();
        String all = "down up north south west east", stand = "minecraft:block/brewing_stand";
        parts.add(box("7,0,7", "9,14,9", "", quad("down", "7,7,9,9", "stand", ""), quad("up", "7,7,9,9", "stand", ""), quad("north", "7,2,9,16", "stand", ""),
                quad("south", "7,2,9,16", "stand", ""), quad("west", "7,2,9,16", "stand", ""), quad("east", "7,2,9,16", "stand", "")));
        parts.add(plain("9,0,5", "15,2,11", "base", all));
        parts.add(plain("2,0,1", "8,2,7", "base", all));
        parts.add(plain("2,0,9", "8,2,15", "base", all));
        for (int slot = 1; slot <= 3; slot++) {
            boolean full = bottles.indexOf('0' + slot) >= 0;
            // the arm to the east, and the two to the west turned by 45 degrees; the outer edge is the texture's border
            String outer = full ? "0" : "16";
            String near = "8,0," + outer + ",16", far = outer + ",0,8,16";
            if (slot == 1) parts.add(box("8,0,8", "16,16,8", "", quad("north", far, "stand", ""), quad("south", near, "stand", "")));
            else parts.add(box("0,0,8", "8,16,8", tilt("8,8,8", "y", slot == 2 ? "-45" : "45"), quad("north", near, "stand", ""), quad("south", far, "stand", "")));
        }
        return "{\"textures\":{\"particle\":\"" + stand + "\",\"base\":\"" + stand + "_base\",\"stand\":\"" + stand + "\"},\"elements\":[" + String.join(",", parts) + "]}";
    }

    /** A half of a bed (the top nine pixels high, the planks at three), without the end that touches the other half. */
    private static String bed(String end) {
        String side = "minecraft:block/white_wool", wood = "minecraft:block/oak_planks";
        return "{\"parent\":\"minecraft:block/block\",\"textures\":{\"particle\":\"#top\",\"top\":\"" + side + "\",\"end\":\"" + side + "\",\"side\":\"" + side + "\",\"bottom\":\"" + wood
                + "\"},\"elements\":[" + box("0,0,0", "16,9,16", "", quad("up", "0,16,16,0", "top", ",\"rotation\":90"), "" + end + ":{\"uv\":[0,7,16,16],\"texture\":\"#end\"}",
                quad("west", "0,7,16,16", "side", ""), quad("east", "16,7,0,16", "side", "")) + "," + box("0,3,0", "16,3,16", "", quad("down", "0,0,16,16", "bottom", "")) + "]}";
    }

    private static String tilt(String origin, String axis, String angle) {
        return "\"rotation\":{\"origin\":[" + origin + "],\"axis\":\"" + axis + "\",\"angle\":" + angle + ",\"rescale\":true},";
    }

    private static String box(String from, String to, String extra, String... faces) {
        return "{\"from\":[" + from + "],\"to\":[" + to + "]," + extra + "\"faces\":{" + String.join(",", faces) + "}}";
    }

    private static String quad(String side, String uv, String slot, String extra) {
        return "\"" + side + "\":{\"uv\":[" + uv + "],\"texture\":\"#" + slot + "\"" + extra + "}";
    }

    /** A box whose faces show the part of the texture they cover (the game's own choice when a face has no uv). */
    private static String plain(String from, String to, String slot, String sides) {
        java.util.List<String> faces = new java.util.ArrayList<>();
        for (String side : sides.split(" ")) faces.add("\"" + side + "\":{\"texture\":\"#" + slot + "\"}");
        return box(from, to, "", faces.toArray(String[]::new));
    }

    private static void element(StringBuilder out, int x0, int y0, int z0, int x1, int y1, int z1, String extra) {
        if (out.length() > 0) out.append(',');
        out.append("{\"from\":[" + x0 + "," + y0 + "," + z0 + "],\"to\":[" + x1 + "," + y1 + "," + z1 + "]," + extra + "\"faces\":{");
    }

    private static String face(String side, String extra, String uv, String slot, boolean border) {
        return "\"" + side + "\":{" + extra + "\"uv\":[" + uv + "],\"texture\":\"#" + slot + "\"" + (border ? ",\"cullface\":\"" + side + "\"" : "") + "}";
    }
}
