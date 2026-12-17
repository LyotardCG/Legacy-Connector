package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.core.Direction;

/**
 * 1.16's {@code ModelRenderer} (Mojang: {@code ModelPart}) was built in code: {@code new ModelRenderer(model, u, v)}, then {@code addBox}, {@code texOffs},
 * {@code addChild}, {@code mirror}. 1.17 bakes parts from layer definitions; 1.21.1's {@code ModelPart} is final and takes its cubes and children in the
 * constructor, but keeps the list and the map it is given. A legacy part is a {@code ModelPart} built with a mutable list and map; the 1.16 builder
 * calls add cubes and children to them, the texture offset, size and mirror flag the next cube uses live here. 1.16's {@code Model.texWidth/texHeight}
 * (gone in 1.17) are kept per model and give a new part its texture size.
 */
public final class Parts1165 {
    private Parts1165() {}

    /** What a 1.16 part knew besides its cubes: where the next cube's texture starts, the texture size, the mirror flag. */
    static final class Data {
        final List<ModelPart.Cube> cubes;
        final Map<String, ModelPart> children;
        int u;
        int v;
        float texWidth = 64.0F;
        float texHeight = 32.0F;
        boolean mirror;

        Data(List<ModelPart.Cube> cubes, Map<String, ModelPart> children) {
            this.cubes = cubes;
            this.children = children;
        }
    }

    private static final Map<ModelPart, Data> PARTS = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<Model, int[]> TEXTURE_SIZES = Collections.synchronizedMap(new WeakHashMap<>());
    private static final java.util.Set<Direction> ALL_FACES = EnumSet.allOf(Direction.class);

    private static ModelPart make(float texWidth, float texHeight, int u, int v) {
        List<ModelPart.Cube> cubes = new ArrayList<>();
        Map<String, ModelPart> children = new LinkedHashMap<>();
        ModelPart part = new ModelPart(cubes, children);
        Data data = new Data(cubes, children);
        data.texWidth = texWidth;
        data.texHeight = texHeight;
        data.u = u;
        data.v = v;
        PARTS.put(part, data);
        return part;
    }

    private static Data data(ModelPart part) {
        Data d = PARTS.get(part);
        if (d == null) throw new IllegalStateException("A baked 1.17+ model part cannot take 1.16 boxes");
        return d;
    }

    // ---- constructors

    /** {@code new ModelRenderer(model)}: the model's texture size, texture offset 0, 0. */
    public static ModelPart create(Model model) {
        return create(model, 0, 0);
    }

    /** {@code new ModelRenderer(model, u, v)}. */
    public static ModelPart create(Model model, int u, int v) {
        int[] size = model == null ? null : TEXTURE_SIZES.get(model);
        return make(size != null ? size[0] : 64, size != null ? size[1] : 32, u, v);
    }

    /** {@code new ModelRenderer(texWidth, texHeight, u, v)}. */
    public static ModelPart create(int texWidth, int texHeight, int u, int v) {
        return make(texWidth, texHeight, u, v);
    }

    // ---- builder

    public static ModelPart setTexSize(ModelPart part, int width, int height) {
        Data d = data(part);
        d.texWidth = width;
        d.texHeight = height;
        return part;
    }

    public static ModelPart texOffs(ModelPart part, int u, int v) {
        Data d = data(part);
        d.u = u;
        d.v = v;
        return part;
    }

    public static boolean getMirror(ModelPart part) {
        Data d = PARTS.get(part);
        return d != null && d.mirror;
    }

    public static void setMirror(ModelPart part, boolean mirror) {
        Data d = PARTS.get(part);
        if (d != null) d.mirror = mirror;
    }

    public static ModelPart addBox(ModelPart part, float x, float y, float z, float w, float h, float d) {
        return box(part, x, y, z, w, h, d, 0.0F, 0.0F, 0.0F, data(part).mirror);
    }

    /** {@code addBox(x, y, z, w, h, d, grow)}: 1.16's seven-float overload is void. */
    public static void addBox(ModelPart part, float x, float y, float z, float w, float h, float d, float grow) {
        box(part, x, y, z, w, h, d, grow, grow, grow, data(part).mirror);
    }

    /** {@code addBox(x, y, z, w, h, d, growX, growY, growZ)}. */
    public static void addBox(ModelPart part, float x, float y, float z, float w, float h, float d, float gx, float gy, float gz) {
        box(part, x, y, z, w, h, d, gx, gy, gz, data(part).mirror);
    }

    public static ModelPart addBox(ModelPart part, float x, float y, float z, float w, float h, float d, boolean mirror) {
        return box(part, x, y, z, w, h, d, 0.0F, 0.0F, 0.0F, mirror);
    }

    public static void addBox(ModelPart part, float x, float y, float z, float w, float h, float d, float grow, boolean mirror) {
        box(part, x, y, z, w, h, d, grow, grow, grow, mirror);
    }

    /** {@code addBox(name, x, y, z, w, h, d, grow, u, v)}: a named box with its own texture offset. */
    public static ModelPart addBox(ModelPart part, String name, float x, float y, float z, int w, int h, int d, float grow, int u, int v) {
        Data data = data(part);
        int ou = data.u;
        int ov = data.v;
        data.u = u;
        data.v = v;
        box(part, x, y, z, w, h, d, grow, grow, grow, data.mirror);
        data.u = ou;
        data.v = ov;
        return part;
    }

    private static ModelPart box(ModelPart part, float x, float y, float z, float w, float h, float d, float gx, float gy, float gz, boolean mirror) {
        Data data = data(part);
        data.cubes.add(new ModelPart.Cube(data.u, data.v, x, y, z, w, h, d, gx, gy, gz, mirror, data.texWidth, data.texHeight, ALL_FACES));
        return part;
    }

    public static void addChild(ModelPart part, ModelPart child) {
        Data d = data(part);
        d.children.put("legacy_" + d.children.size(), child);
    }

    // ---- Model.texWidth / texHeight (gone in 1.17)

    public static int texWidth(Model model) {
        int[] s = TEXTURE_SIZES.get(model);
        return s != null ? s[0] : 64;
    }

    public static int texHeight(Model model) {
        int[] s = TEXTURE_SIZES.get(model);
        return s != null ? s[1] : 32;
    }

    public static void setTexWidth(Model model, int width) {
        TEXTURE_SIZES.computeIfAbsent(model, m -> new int[] {64, 32})[0] = width;
    }

    public static void setTexHeight(Model model, int height) {
        TEXTURE_SIZES.computeIfAbsent(model, m -> new int[] {64, 32})[1] = height;
    }

    /** {@code Model.accept(part)}: 1.16 models were part consumers that ignored the parts (vanilla's accept did nothing). */
    public static void accept(Object model, Object part) {
    }
}
