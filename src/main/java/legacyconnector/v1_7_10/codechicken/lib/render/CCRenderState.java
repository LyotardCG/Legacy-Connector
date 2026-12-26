package legacyconnector.v1_7_10.codechicken.lib.render;

import legacyconnector.v1_7_10.codechicken.lib.colour.ColourRGBA;
import legacyconnector.v1_7_10.codechicken.lib.lighting.LC;
import legacyconnector.v1_7_10.codechicken.lib.lighting.LightMatrix;
import legacyconnector.v1_7_10.codechicken.lib.vec.Rotation;
import legacyconnector.v1_7_10.codechicken.lib.vec.Transformation;
import legacyconnector.v1_7_10.codechicken.lib.vec.Vector3;
import legacyconnector.v1_7_10.net.minecraft.client.Minecraft;
import legacyconnector.v1_7_10.net.minecraft.client.renderer.OpenGlHelper;
import legacyconnector.v1_7_10.net.minecraft.client.renderer.Tessellator;
import legacyconnector.v1_7_10.net.minecraft.util.ResourceLocation;
import legacyconnector.v1_7_10.net.minecraft.world.IBlockAccess;

/**
 * CodeChickenLib's render state: the vertex being drawn (position, texture coordinate, colour, brightness, normal) and the pipeline
 * of operations that fills it from a model. Vertices go to the legacy Tessellator, which the layer turns into modern geometry.
 */
public class CCRenderState {
    /** Where a model's vertices and per-vertex data come from. */
    public interface IVertexSource {
        Vertex5[] getVertices();

        <T> T getAttributes(VertexAttribute<T> attr);

        boolean hasAttribute(VertexAttribute<?> attr);

        /**
         * Called for each vertex before the pipeline runs; sets the per-vertex data the source computes itself. The two forms call each other as in
         * CodeChickenLib's later API (CodeChickenCore 1.4.x): a source implements either one.
         */
        default void prepareVertex() {
            prepareVertex(CCRenderState.instance());
        }

        default void prepareVertex(CCRenderState state) {
            prepareVertex();
        }
    }

    /** One step of the pipeline, run for every vertex. */
    public interface IVertexOperation {
        /**
         * Called when the pipeline is built: false drops the operation (nothing to do for this model). Both forms here and of {@link #operate()}
         * call each other as in CodeChickenLib's later API (CodeChickenCore 1.4.x passes the state): an operation implements either one.
         */
        default boolean load() {
            return load(CCRenderState.instance());
        }

        default boolean load(CCRenderState state) {
            return load();
        }

        default void operate() {
            operate(CCRenderState.instance());
        }

        default void operate(CCRenderState state) {
            operate();
        }

        /** Operations run in the order of their ids; ids come from {@link CCRenderState#registerOperation()}. */
        int operationID();
    }

    /** A per-vertex data channel of a model (colours, normals, light coordinates, sides) and the operation that applies it. */
    public abstract static class VertexAttribute<T> implements IVertexOperation {
        /** The place of the data in {@link CCModel#attributes}. */
        public final int attributeIndex = registerVertexAttribute(this);
        private final int operationIndex = registerOperation();
        /** Whether the pipeline that runs applies it. */
        public boolean active;

        public abstract T newArray(int length);

        public int operationID() {
            return operationIndex;
        }
    }

    private static final java.util.List<VertexAttribute<?>> ATTRIBUTES = new java.util.ArrayList<>();
    private static int operationCount;

    public static synchronized int registerOperation() {
        return operationCount++;
    }

    public static int operationCount() {
        return operationCount;
    }

    private static synchronized int registerVertexAttribute(VertexAttribute<?> attribute) {
        ATTRIBUTES.add(attribute);
        return ATTRIBUTES.size() - 1;
    }

    public static VertexAttribute<?> getAttribute(int index) {
        return ATTRIBUTES.get(index);
    }

    /** Copies a stretch of an attribute's array; vectors and light coordinates are copied themselves. */
    public static void arrayCopy(Object src, int srcPos, Object dst, int destPos, int length) {
        System.arraycopy(src, srcPos, dst, destPos, length);
        for (int i = destPos; i < destPos + length; i++) {
            if (dst instanceof Vector3[] v && v[i] != null) v[i] = v[i].copy();
            else if (dst instanceof LC[] l && l[i] != null) l[i] = l[i].copy();
        }
    }

    /** The array with another length. */
    public static <T> T copyOf(VertexAttribute<T> attribute, T src, int length) {
        T dst = attribute.newArray(length);
        arrayCopy(src, 0, dst, 0, Math.min(length, java.lang.reflect.Array.getLength(src)));
        return dst;
    }

    public static IVertexSource model;
    public static int firstVertexIndex;
    public static int lastVertexIndex;
    public static int vertexIndex;
    public static CCRenderPipeline pipeline = new CCRenderPipeline();

    public static Vertex5 vert = new Vertex5();
    public static boolean hasNormal;
    public static Vector3 normal = new Vector3();
    public static boolean hasColour;
    /** The vertex colour as 0xRRGGBBAA. */
    public static int colour;
    public static boolean hasBrightness;
    public static int brightness;
    public static int side;
    public static LC lc = new LC();

    /** The colour of the model before any operation changes it. */
    public static int baseColour = 0xFFFFFFFF;
    /** Alpha (0 to 255) forced onto every vertex, or -1 to keep the vertex's own. */
    public static int alphaOverride = -1;
    public static boolean useNormals;
    public static boolean computeLighting = true;

    /** The 1.6.4 library's switch for the normals a model carries (the field of the same name). */
    public static void useNormals(boolean b) {
        useNormals = b;
    }

    /** The 1.6.4 library's switch for the colours a model carries (the colour the renderer writes otherwise). */
    public static void useModelColours(boolean b) {
        useColour = b;
    }

    public static boolean useColour = true;

    /** The model's normals, or the direction of its sides. */
    public static VertexAttribute<Vector3[]> normalAttrib = new VertexAttribute<>() {
        private Vector3[] normals;

        public Vector3[] newArray(int length) {
            return new Vector3[length];
        }

        public boolean load() {
            normals = model.getAttributes(this);
            if (model.hasAttribute(this)) return normals != null;
            if (!model.hasAttribute(sideAttrib)) throw new IllegalStateException("Normals requested but the model provides neither normals nor sides");
            pipeline.addDependency(sideAttrib);
            return true;
        }

        public void operate() {
            setNormal(normals != null ? normals[vertexIndex] : Rotation.axes[side]);
        }
    };

    /** The base colour, times the colours of the model if it has any. */
    public static VertexAttribute<int[]> colourAttrib = new VertexAttribute<>() {
        private int[] colours;

        public int[] newArray(int length) {
            return new int[length];
        }

        public boolean load() {
            colours = model.getAttributes(this);
            return colours != null || !model.hasAttribute(this);
        }

        public void operate() {
            setColour(colours == null ? baseColour : ColourRGBA.multiply(baseColour, colours[vertexIndex]));
        }
    };

    /** The shading {@link CCModel#computeLighting} stored in the model. */
    public static VertexAttribute<int[]> lightingAttrib = new VertexAttribute<>() {
        private int[] shades;

        public int[] newArray(int length) {
            return new int[length];
        }

        public boolean load() {
            shades = computeLighting && useColour && model.hasAttribute(this) ? model.getAttributes(this) : null;
            if (shades == null) return false;
            pipeline.addDependency(colourAttrib);
            return true;
        }

        public void operate() {
            setColour(ColourRGBA.multiply(colour, shades[vertexIndex]));
        }
    };

    /** The side of the block a vertex belongs to: the model's (or one it sets itself), or the one its normal points to. */
    public static VertexAttribute<int[]> sideAttrib = new VertexAttribute<>() {
        private int[] sides;

        public int[] newArray(int length) {
            return new int[length];
        }

        public boolean load() {
            sides = model.getAttributes(this);
            if (model.hasAttribute(this)) return sides != null;
            pipeline.addDependency(normalAttrib);
            return true;
        }

        public void operate() {
            side = sides != null ? sides[vertexIndex] : CCModel.findSide(normal);
        }
    };

    /** The model's light coordinates, or those of the vertices where they are in the block {@link #lightMatrix} looks at. */
    public static VertexAttribute<LC[]> lightCoordAttrib = new VertexAttribute<>() {
        private LC[] coords;

        public LC[] newArray(int length) {
            return new LC[length];
        }

        public boolean load() {
            coords = model.getAttributes(this);
            if (model.hasAttribute(this)) return coords != null;
            pipeline.addDependency(sideAttrib);
            pipeline.addRequirement(Transformation.operationIndex);
            return true;
        }

        public void operate() {
            if (coords != null) {
                lc.set(coords[vertexIndex]);
            } else if (side < 0) {
                lc.set(12, 1, 0, 0, 0); // a slanted face
            } else {
                lc.compute(new Vector3(vert.vec.x - lightMatrix.pos.x, vert.vec.y - lightMatrix.pos.y, vert.vec.z - lightMatrix.pos.z), side);
            }
        }
    };

    /** The light around a block, for operations and faces drawn in the world ({@code lightMatrix.locate(world, x, y, z)} first). */
    public static LightMatrix lightMatrix = new LightMatrix();

    /** Back to the defaults: no model, an empty pipeline, white, no overrides. */
    public static void reset() {
        model = null;
        pipeline.reset();
        useNormals = false;
        hasNormal = false;
        hasColour = false;
        hasBrightness = false;
        useColour = true;
        computeLighting = true;
        baseColour = 0xFFFFFFFF;
        alphaOverride = -1;
    }

    public static void setNormal(double x, double y, double z) {
        normal.set(x, y, z);
        hasNormal = true;
    }

    public static void setNormal(Vector3 n) {
        setNormal(n.x, n.y, n.z);
    }

    public static void setColour(int c) {
        colour = c;
        hasColour = true;
    }

    /**
     * The instance of newer CodeChickenLib builds ({@code CCRenderState.instance().setBrightness(...)}): the state is static here, so the one instance
     * is only a receiver. The linker turns instance calls of the static methods and instance reads and writes of the static fields into static ones
     * (ShimLinker) and drops the receiver, so a mod that stores the handle sees the same state as one that uses the static API.
     */
    private static final CCRenderState INSTANCE = new CCRenderState();

    public static CCRenderState instance() {
        return INSTANCE;
    }

    public static void setBrightness(int b) {
        brightness = b;
        hasBrightness = true;
    }

    /** The brightness the block at the position receives. */
    public static void setBrightness(IBlockAccess world, int x, int y, int z) {
        setBrightness(world.getBlock(x, y, z).getMixedBrightnessForBlock(world, x, y, z));
    }

    /** Takes the brightness from the current light map coordinates (what the last lit entity or block set). */
    public static void pullLightmap() {
        setBrightness((int) OpenGlHelper.lastBrightnessY << 16 | (int) OpenGlHelper.lastBrightnessX);
    }

    /** The light map coordinates of what is drawn next without a brightness of its own. */
    public static void pushLightmap() {
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, brightness & 0xFFFF, brightness >>> 16);
    }

    /** For models in motion: OpenGL lights them by their normals, not by the shading stored in the model. */
    public static void setDynamic() {
        useNormals = true;
        computeLighting = false;
    }

    public static void setModel(IVertexSource source) {
        setModel(source, 0, source.getVertices().length);
    }

    public static void setModel(IVertexSource source, int start, int end) {
        bindModel(source);
        setVertexRange(start, end);
    }

    /** Draws from this model from now on, with the operations already set. */
    public static void bindModel(IVertexSource source) {
        if (model == source) return;
        model = source;
        pipeline.rebuild();
    }

    public static void setVertexRange(int start, int end) {
        firstVertexIndex = start;
        lastVertexIndex = end;
    }

    public static void setPipeline(IVertexOperation... ops) {
        pipeline.setPipeline(ops);
    }

    public static void setPipeline(IVertexSource source, int start, int end, IVertexOperation... ops) {
        pipeline.reset();
        setModel(source, start, end);
        pipeline.setPipeline(ops);
    }

    /** Runs the operations on every vertex of the model, drawing into the started Tessellator. */
    public static void render(IVertexOperation... ops) {
        setPipeline(ops);
        render();
    }

    public static void render() {
        Vertex5[] verts = model.getVertices();
        for (vertexIndex = firstVertexIndex; vertexIndex < lastVertexIndex; vertexIndex++) {
            model.prepareVertex();
            vert.set(verts[vertexIndex]);
            runPipeline();
            writeVert();
        }
    }

    /** Runs the operations on the current vertex. */
    public static void runPipeline() {
        pipeline.operate();
    }

    /** Adds the current vertex to the Tessellator. */
    public static void writeVert() {
        Tessellator tess = Tessellator.mcc$get$instance();
        if (hasNormal) tess.setNormal((float) normal.x, (float) normal.y, (float) normal.z);
        writeState(tess);
        tess.addVertexWithUV(vert.vec.x, vert.vec.y, vert.vec.z, vert.uv.u, vert.uv.v);
    }

    private static void writeState(Tessellator tess) {
        if (hasColour) tess.setColorRGBA(colour >>> 24, colour >> 16 & 0xFF, colour >> 8 & 0xFF, alphaOverride >= 0 ? alphaOverride : colour & 0xFF);
        if (hasBrightness) tess.setBrightness(brightness);
    }

    public static void startDrawing() {
        startDrawing(7);
    }

    public static void startDrawing(int mode) {
        Tessellator tess = Tessellator.mcc$get$instance();
        tess.startDrawing(mode);
        writeState(tess);
    }

    public static void draw() {
        Tessellator.mcc$get$instance().draw();
    }

    public static void changeTexture(ResourceLocation texture) {
        Minecraft.getMinecraft().renderEngine.bindTexture(texture);
    }

    public static void changeTexture(String texture) {
        changeTexture(new ResourceLocation(texture));
    }
}
