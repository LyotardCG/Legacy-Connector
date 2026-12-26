package org.kylebeep.legacyconnector.v1_16_5.migrate;

import it.unimi.dsi.fastutil.objects.AbstractObjectList;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import it.unimi.dsi.fastutil.objects.ObjectList;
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
 * constructor, but draws from the list and the map it holds (both fields are opened by the access transformer). Every part a 1.16 mod builds or touches
 * holds a mutable cube list ({@code ObjectArrayList}, 1.16's {@code ObjectList}) and child map ({@code LinkedHashMap}, in insertion order): a part built
 * here gets them at once, a part 1.21.1 baked (whose cube list is immutable) gets copies the first time a 1.16 call reaches it ({@link #own}). The 1.16
 * builder calls and the {@code cubes}/{@code children} field reads then work on the part's own storage, so every change reaches what it draws. The texture
 * offset, size and mirror flag the next cube uses live beside the part; 1.16's {@code Model.texWidth/texHeight} (gone in 1.17) are kept per model and
 * give a new part its texture size. A model whose 1.16 constructor set the size ({@code new BipedModel(0, 0, 64, 64)} as a subclass's super call, a
 * vanilla model's own 64 x 64) has its root baked here ({@link #bake}) at that size, and the size is read back from its parts ({@link #size}).
 */
public final class Parts1165 {
    private Parts1165() {}

    /** What a 1.16 part knew besides its cubes: where the next cube's texture starts, the texture size, the mirror flag. */
    static final class Data {
        int u;
        int v;
        float texWidth = 64.0F;
        float texHeight = 32.0F;
        boolean mirror;
    }

    private static final Map<ModelPart, Data> PARTS = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<Model, int[]> TEXTURE_SIZES = Collections.synchronizedMap(new WeakHashMap<>());
    /** The texture size every part of a root baked by {@link #bake} has: what the 1.16 constructor that stands behind the root set on its model. */
    private static final Map<ModelPart, int[]> BAKED_SIZES = Collections.synchronizedMap(new WeakHashMap<>());
    /** Built on first use: a Minecraft class loaded by this helper's own initialiser could not be mixed into any more (HelperStaticInitTest). */
    private static final class Faces {
        static final java.util.Set<Direction> ALL_FACES = EnumSet.allOf(Direction.class);
    }

    private static ModelPart make(float texWidth, float texHeight, int u, int v) {
        ModelPart part = new ModelPart(new ObjectArrayList<>(), new LinkedHashMap<>());
        Data data = new Data();
        data.texWidth = texWidth;
        data.texHeight = texHeight;
        data.u = u;
        data.v = v;
        PARTS.put(part, data);
        return part;
    }

    /**
     * Gives the part a mutable cube list and child map of its own, once: a part 1.21.1 baked from a layer definition holds an immutable cube list (and an
     * array map), so a 1.16 mod that edits a vanilla part's boxes or children (an armor model that empties the humanoid head and hangs its own boxes
     * under it) gets copies with the same entries in the same order. Safe to call on every access.
     */
    static synchronized ModelPart own(ModelPart part) {
        if (!(part.cubes instanceof ObjectArrayList<ModelPart.Cube>)) part.cubes = new ObjectArrayList<>(part.cubes);
        if (!(part.children instanceof LinkedHashMap<String, ModelPart>)) part.children = new LinkedHashMap<>(part.children);
        return part;
    }

    /** The builder state of a part; a part 1.21.1 baked gets 1.16's defaults (texture 64 x 32, offset 0, 0). */
    private static Data data(ModelPart part) {
        own(part);
        Data d = PARTS.get(part);
        if (d != null) return d;
        synchronized (PARTS) {
            return PARTS.computeIfAbsent(part, p -> new Data());
        }
    }

    // ---- constructors

    /** {@code new ModelRenderer(model)}: the model's texture size, texture offset 0, 0. */
    public static ModelPart create(Model model) {
        return create(model, 0, 0);
    }

    /** {@code new ModelRenderer(model, u, v)}. */
    public static ModelPart create(Model model, int u, int v) {
        int[] size = size(model);
        return listed(model, make(size[0], size[1], u, v));
    }

    /** The parts made for each model of a mod's own class, in the order they were made; 1.14 models kept that list. Weak: a part can hold its model. */
    private static final Map<Model, List<java.lang.ref.WeakReference<ModelPart>>> MADE = Collections.synchronizedMap(new WeakHashMap<>());

    private static ModelPart listed(Model model, ModelPart part) {
        if (model != null) MADE.computeIfAbsent(model, m -> new ArrayList<>()).add(new java.lang.ref.WeakReference<>(part));
        return part;
    }

    /** 1.14's {@code model.cubes}: the parts made for the model; for one of the game's own the parts in its fields. */
    public static List<ModelPart> partsOf(Model model) {
        List<ModelPart> parts = new ArrayList<>();
        List<java.lang.ref.WeakReference<ModelPart>> made = MADE.get(model);
        if (made != null) {
            for (var ref : made) {
                ModelPart part = ref.get();
                if (part != null) parts.add(part);
            }
            return parts;
        }
        for (Class<?> c = model.getClass(); c != null && c != Object.class; c = c.getSuperclass()) {
            for (java.lang.reflect.Field f : c.getDeclaredFields()) {
                if (f.getType() != ModelPart.class || java.lang.reflect.Modifier.isStatic(f.getModifiers()) || !f.trySetAccessible()) continue;
                try {
                    if (f.get(model) instanceof ModelPart part && !parts.contains(part)) parts.add(part);
                } catch (IllegalAccessException ignored) {
                    // not readable: the next field
                }
            }
        }
        return parts;
    }

    /**
     * The root of a 1.16 model constructor's replacement, baked from {@code layer} at its texture size, which every part of it remembers. 1.16 set
     * {@code textureWidth/textureHeight} in those constructors; a subclass's {@code new ModelRenderer(this, u, v)} then cut its boxes for that size.
     */
    public static ModelPart bake(net.minecraft.client.model.geom.builders.LayerDefinition layer) {
        int[] size = {layer.material.xTexSize, layer.material.yTexSize};
        ModelPart root = layer.bakeRoot();
        remember(root, size);
        return root;
    }

    private static void remember(ModelPart part, int[] size) {
        BAKED_SIZES.put(part, size);
        for (ModelPart child : part.children.values()) remember(child, size);
    }

    /**
     * 1.16's {@code model.textureWidth/textureHeight}: set by the mod ({@link #setTexWidth}), or else what the model's constructor set, read from a part
     * of the root {@link #bake} made for it (a field of the model holding one), or else 1.16's default 64 x 32. Read once per model.
     */
    static int[] size(Model model) {
        if (model == null) return new int[] {64, 32};
        int[] s = TEXTURE_SIZES.get(model);
        if (s != null) return s;
        int[] found = bakedSize(model);
        synchronized (TEXTURE_SIZES) {
            return TEXTURE_SIZES.computeIfAbsent(model, m -> found != null ? found.clone() : new int[] {64, 32});
        }
    }

    private static int[] bakedSize(Model model) {
        for (Class<?> c = model.getClass(); c != null && c != Object.class; c = c.getSuperclass()) {
            for (java.lang.reflect.Field f : c.getDeclaredFields()) {
                if (f.getType() != ModelPart.class || java.lang.reflect.Modifier.isStatic(f.getModifiers()) || !f.trySetAccessible()) continue;
                try {
                    Object part = f.get(model);
                    int[] s = part == null ? null : BAKED_SIZES.get(part);
                    if (s != null) return s;
                } catch (IllegalAccessException ignored) {
                    // not readable: the next field
                }
            }
        }
        return null;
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
        data(part).mirror = mirror;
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
        part.cubes.add(new ModelPart.Cube(data.u, data.v, x, y, z, w, h, d, gx, gy, gz, mirror, data.texWidth, data.texHeight, Faces.ALL_FACES));
        return part;
    }

    /**
     * 1.14's {@code new ModelBox(part, u, v, x, y, z, w, h, d, grow[, mirror])}: a cube sized by the part's texture (1.15 passes the texture size itself).
     * The cube is only built: the caller adds it to {@code part.cubes} as 1.14 code did.
     */
    public static ModelPart.Cube cubeOf(ModelPart part, int u, int v, float x, float y, float z, float w, float h, float d, float grow, boolean mirror) {
        Data data = data(part);
        return new ModelPart.Cube(u, v, x, y, z, w, h, d, grow, grow, grow, mirror, data.texWidth, data.texHeight, Faces.ALL_FACES);
    }

    /** {@code addChild(child)}: 1.16 appended to the part's child list; the child gets a name of its own ({@link #freeName}). */
    public static void addChild(ModelPart part, ModelPart child) {
        own(part);
        part.children.put(freeName(part.children), child);
    }

    /** A name for a child added by a 1.16 call ({@code legacy_N}) that no child of the map has yet, so it never replaces one. */
    static String freeName(Map<String, ModelPart> children) {
        String key = "legacy_" + children.size();
        for (int n = children.size() + 1; children.containsKey(key); n++) key = "legacy_" + n;
        return key;
    }

    // ---- Model.texWidth / texHeight (gone in 1.17)

    public static int texWidth(Model model) {
        return size(model)[0];
    }

    public static int texHeight(Model model) {
        return size(model)[1];
    }

    public static void setTexWidth(Model model, int width) {
        size(model)[0] = width;
    }

    public static void setTexHeight(Model model, int height) {
        size(model)[1] = height;
    }

    /** {@code Model.accept(part)}: 1.16 models were part consumers that ignored the parts (vanilla's accept did nothing). */
    public static void accept(Object model, Object part) {
    }

    // ---- mod classes that extend 1.16's ModelRenderer (rendering leftovers, 2026-12-17)
    // super(model[, u, v]) / super(texWidth, texHeight, u, v) of a subclass becomes 1.21.1's super(cubes, children) (the loader opens the final class
    // for it): the =args tokens make the mutable list and map, and the post hook registers the new part's builder state (texture size and offset).

    /** {@code =args} token: the cube list the subclass hands to ModelPart's constructor. */
    public static List<ModelPart.Cube> pendingCubes() {
        return new ObjectArrayList<>();
    }

    /** {@code =args} token: the child map, after {@link #pendingCubes()}. */
    public static Map<String, ModelPart> pendingChildren() {
        return new LinkedHashMap<>();
    }

    private static void adopt(Object part, float texWidth, float texHeight, int u, int v) {
        if (!(part instanceof ModelPart mp)) return;
        Data data = new Data();
        data.texWidth = texWidth;
        data.texHeight = texHeight;
        data.u = u;
        data.v = v;
        PARTS.put(mp, data);
    }

    /** Post hook of {@code super(model)}. */
    public static void adoptSubclass(Object part, Object model) {
        adoptSubclass(part, model, 0, 0);
    }

    /** Post hook of {@code super(model, u, v)}. */
    public static void adoptSubclass(Object part, Object model, int u, int v) {
        int[] size = size(model instanceof Model m ? m : null);
        adopt(part, size[0], size[1], u, v);
        if (model instanceof Model m) listed(m, (ModelPart) part);
    }

    /** Post hook of {@code super(texWidth, texHeight, u, v)}. */
    public static void adoptSubclass(Object part, int texWidth, int texHeight, int u, int v) {
        adopt(part, texWidth, texHeight, u, v);
    }

    /** {@code =args} token of 1.16's {@code new ModelBox(...)}: 1.17's cube also takes the faces it draws; 1.16 drew all six. */
    public static java.util.Set<Direction> allFaces() {
        return Faces.ALL_FACES;
    }

    /** {@code part.createShallowCopy()} of 1.16: a part with the same pose, texture size, offset and mirror flag, without cubes or children. */
    public static ModelPart createShallowCopy(ModelPart part) {
        Data d = data(part);
        ModelPart copy = make(d.texWidth, d.texHeight, d.u, d.v);
        PARTS.get(copy).mirror = d.mirror;
        copy.copyFrom(part);
        return copy;
    }

    // ---- ModelRenderer.cubes / children (round 3): 1.16 kept two ObjectLists; 1.21.1 keeps a cube List and a name -> part Map. The legacy field reads
    // answer the part's own (mutable, see own) list and a live list view of its map, so a mod that walks or changes them changes the real part.

    /** {@code part.cubes} of 1.16: the part's own cube list, live. */
    public static ObjectList<ModelPart.Cube> cubes(ModelPart part) {
        return (ObjectList<ModelPart.Cube>) own(part).cubes;
    }

    /** {@code part.children} of 1.16: the child parts in order; a child added through the list gets a name of its own ({@link #freeName}). */
    public static ObjectList<ModelPart> children(ModelPart part) {
        return new ChildView(own(part).children);
    }

    /** A list view of a part's child map in its order: reads, replacement and removal by index, and insertion at any index. */
    static final class ChildView extends AbstractObjectList<ModelPart> {
        private final Map<String, ModelPart> map;

        ChildView(Map<String, ModelPart> map) {
            this.map = map;
        }

        private String keyAt(int index) {
            if (index < 0 || index >= map.size()) throw new IndexOutOfBoundsException(index);
            java.util.Iterator<String> it = map.keySet().iterator();
            for (int i = 0; i < index; i++) it.next();
            return it.next();
        }

        @Override public ModelPart get(int index) { return map.get(keyAt(index)); }
        @Override public int size() { return map.size(); }
        @Override public ModelPart set(int index, ModelPart value) { return map.put(keyAt(index), value); }
        @Override public ModelPart remove(int index) { return map.remove(keyAt(index)); }
        @Override public void clear() { map.clear(); }

        /** Insertion at {@code index}: the map is filled again in the new order (a {@code LinkedHashMap} keeps insertion order), the same map object. */
        @Override
        public void add(int index, ModelPart value) {
            if (index < 0 || index > map.size()) throw new IndexOutOfBoundsException(index);
            String key = freeName(map);
            if (index == map.size()) {
                map.put(key, value);
                return;
            }
            List<Map.Entry<String, ModelPart>> entries = new ArrayList<>(map.entrySet().stream().map(e -> Map.entry(e.getKey(), e.getValue())).toList());
            entries.add(index, Map.entry(key, value));
            map.clear();
            for (Map.Entry<String, ModelPart> e : entries) map.put(e.getKey(), e.getValue());
        }
    }
}
