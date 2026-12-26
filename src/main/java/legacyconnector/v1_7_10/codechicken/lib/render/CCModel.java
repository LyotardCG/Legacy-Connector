package legacyconnector.v1_7_10.codechicken.lib.render;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import legacyconnector.v1_7_10.codechicken.lib.lighting.LC;
import legacyconnector.v1_7_10.codechicken.lib.lighting.LightModel;
import legacyconnector.v1_7_10.codechicken.lib.render.uv.UV;
import legacyconnector.v1_7_10.codechicken.lib.render.uv.UVTransformation;
import legacyconnector.v1_7_10.codechicken.lib.render.uv.UVTranslation;
import legacyconnector.v1_7_10.codechicken.lib.vec.Cuboid6;
import legacyconnector.v1_7_10.codechicken.lib.vec.Rotation;
import legacyconnector.v1_7_10.codechicken.lib.vec.Transformation;
import legacyconnector.v1_7_10.codechicken.lib.vec.TransformationList;
import legacyconnector.v1_7_10.codechicken.lib.vec.Vector3;
import legacyconnector.v1_7_10.net.minecraft.client.Minecraft;
import legacyconnector.v1_7_10.net.minecraft.util.ResourceLocation;

/** A model: vertices drawn as quads (vertexMode 7) or triangles (4), with optional normals, light coordinates and colours. */
public class CCModel implements CCRenderState.IVertexSource {
    public int vertexMode;
    public int vp;
    public Vertex5[] verts;
    /** The per-vertex data, by {@link CCRenderState.VertexAttribute#attributeIndex} (null or missing: the model has none). */
    public ArrayList<Object> attributes = new ArrayList<>();

    public CCModel(int vertexMode) {
        this.vertexMode = vertexMode;
        this.vp = vertexMode == 7 ? 4 : 3;
        this.verts = new Vertex5[0];
    }

    /** A model of {@code numVerts} empty vertices. */
    public static CCModel newModel(int vertexMode, int numVerts) {
        CCModel m = new CCModel(vertexMode);
        m.verts = new Vertex5[numVerts];
        for (int i = 0; i < numVerts; i++) m.verts[i] = new Vertex5();
        return m;
    }

    public static CCModel quadModel(int numVerts) {
        return newModel(7, numVerts);
    }

    public static CCModel triModel(int numVerts) {
        return newModel(4, numVerts);
    }

    // ---- the vertex source

    public Vertex5[] getVertices() {
        return verts;
    }

    @SuppressWarnings("unchecked")
    public <T> T getAttributes(CCRenderState.VertexAttribute<T> attr) {
        return attr.attributeIndex < attributes.size() ? (T) attributes.get(attr.attributeIndex) : null;
    }

    public boolean hasAttribute(CCRenderState.VertexAttribute<?> attr) {
        return getAttributes(attr) != null;
    }

    /** The data for the attribute, new and empty if the model has none yet. */
    public <T> T getOrAllocate(CCRenderState.VertexAttribute<T> attr) {
        T data = getAttributes(attr);
        if (data != null) return data;
        while (attributes.size() <= attr.attributeIndex) attributes.add(null);
        data = attr.newArray(verts.length);
        attributes.set(attr.attributeIndex, data);
        return data;
    }

    public void prepareVertex() {
    }

    /** The normals, or null before {@link #computeNormals()}. */
    public Vector3[] normals() {
        return getAttributes(CCRenderState.normalAttrib);
    }

    public CCModel setVertex(int i, Vector3 vec, UV uv, Vector3 normal) {
        verts[i] = new Vertex5(vec.copy(), uv.copy());
        if (normal != null) getOrAllocate(CCRenderState.normalAttrib)[i] = normal.copy();
        return this;
    }

    public CCModel setVertex(int i, double x, double y, double z, double u, double v) {
        verts[i] = new Vertex5(x, y, z, u, v);
        return this;
    }

    // ---- copies and transformations

    public CCModel copy() {
        CCModel m = newModel(vertexMode, verts.length);
        copy(this, 0, m, 0, verts.length);
        return m;
    }

    /** Copies a stretch of vertices with their data. */
    public static void copy(CCModel src, int srcpos, CCModel dst, int destpos, int length) {
        for (int i = 0; i < length; i++) dst.verts[destpos + i] = src.verts[srcpos + i].copy();
        copyAttributes(src, srcpos, dst, destpos, length);
    }

    private static void copyAttributes(CCModel src, int srcpos, CCModel dst, int destpos, int length) {
        for (int a = 0; a < src.attributes.size(); a++) {
            Object data = src.attributes.get(a);
            if (data != null) CCRenderState.arrayCopy(data, srcpos, dst.getOrAllocate(CCRenderState.getAttribute(a)), destpos, length);
        }
    }

    /** The model seen from behind: the order of each primitive's vertices reversed and the normals flipped. */
    public CCModel backfacedCopy() {
        return generateBackface(this, 0, copy(), 0, verts.length);
    }

    /** The model with its back. */
    public CCModel twoFacedCopy() {
        CCModel m = newModel(vertexMode, verts.length * 2);
        copy(this, 0, m, 0, verts.length);
        return generateBackface(m, 0, m, verts.length, verts.length);
    }

    /** Writes the back of a stretch of vertices: each primitive keeps its first vertex and goes around the other way. */
    public static CCModel generateBackface(CCModel src, int srcpos, CCModel dst, int destpos, int length) {
        int vp = src.vp;
        if (srcpos % vp != 0 || destpos % vp != 0 || length % vp != 0) throw new IllegalArgumentException("Vertices do not align with polygons");
        for (int i = 0; i < length; i++) {
            int corner = i % vp;
            int to = destpos + i - corner + (vp - corner) % vp;
            dst.verts[to] = src.verts[srcpos + i].copy();
            copyAttributes(src, srcpos + i, dst, to, 1);
            Vector3[] n = dst.normals();
            if (n != null && n[to] != null) n[to].negate();
        }
        return dst;
    }

    /** A copy turned from one side of the block to another around the point. */
    public CCModel sidedCopy(int side1, int side2, Vector3 point) {
        return copy().apply(sideToSide(side1, side2, point));
    }

    private static Transformation sideToSide(int side1, int side2, Vector3 point) {
        return new TransformationList(Rotation.sideRotations[side1].inverse(), Rotation.sideRotations[side2]).at(point);
    }

    /** Fills an array of six models with copies of the one for {@code side}, turned to the other sides. */
    public static void generateSidedModels(CCModel[] models, int side, Vector3 point) {
        for (int s = 0; s < 6; s++) if (s != side) models[s] = models[side].sidedCopy(side, s, point);
    }

    /** The same for the horizontal sides only (2 to 5). */
    public static void generateSidedModelsH(CCModel[] models, int side, Vector3 point) {
        for (int s = 2; s < 6; s++) if (s != side) models[s] = models[side].sidedCopy(side, s, point);
    }

    /** For a model with a sixth of its vertices per side: fills in the sides other than the given one by turning that. */
    public CCModel generateSidedParts(int side, Vector3 point) {
        if (verts.length % (6 * vp) != 0) throw new IllegalArgumentException("Invalid number of vertices for sided part generation");
        int length = verts.length / 6;
        for (int s = 0; s < 6; s++) if (s != side) generateSidedPart(side, s, point, length * side, length * s, length);
        return this;
    }

    /** The same for the horizontal sides only, a quarter of the vertices each. */
    public CCModel generateSidedPartsH(int side, Vector3 point) {
        if (verts.length % (4 * vp) != 0) throw new IllegalArgumentException("Invalid number of vertices for sided part generation");
        int length = verts.length / 4;
        for (int s = 2; s < 6; s++) if (s != side) generateSidedPart(side, s, point, length * (side - 2), length * (s - 2), length);
        return this;
    }

    /** Writes a stretch of vertices turned from one side to another. */
    public CCModel generateSidedPart(int side1, int side2, Vector3 point, int srcpos, int destpos, int length) {
        return apply(sideToSide(side1, side2, point), srcpos, destpos, length);
    }

    /** Writes the transformed vertices (and normals) of a stretch to another place of the model. */
    public CCModel apply(Transformation t, int srcpos, int destpos, int length) {
        Vector3[] n = normals();
        for (int i = 0; i < length; i++) {
            verts[destpos + i] = verts[srcpos + i].copy();
            verts[destpos + i].vec.apply(t);
            if (n == null) continue;
            n[destpos + i] = n[srcpos + i].copy();
            t.applyN(n[destpos + i]);
        }
        return this;
    }

    /** One model with the vertices of all of them, or null for none. */
    public static CCModel combine(Collection<CCModel> models) {
        if (models.isEmpty()) return null;
        int mode = models.iterator().next().vertexMode;
        int length = 0;
        for (CCModel m : models) {
            if (m.vertexMode != mode) throw new IllegalArgumentException("Cannot combine models with different vertex modes");
            length += m.verts.length;
        }
        CCModel out = newModel(mode, length);
        int at = 0;
        for (CCModel m : models) {
            copy(m, 0, out, at, m.verts.length);
            at += m.verts.length;
        }
        return out;
    }

    /** Adds empty places for more vertices at the end. */
    public CCModel expand(int extraVerts) {
        int length = verts.length + extraVerts;
        verts = Arrays.copyOf(verts, length);
        for (int a = 0; a < attributes.size(); a++) if (attributes.get(a) != null) attributes.set(a, resized(CCRenderState.getAttribute(a), length));
        return this;
    }

    private <T> T resized(CCRenderState.VertexAttribute<T> attr, int length) {
        return CCRenderState.copyOf(attr, getAttributes(attr), length);
    }

    /** Moves the texture coordinates of each primitive towards its middle, so neighbours on the atlas do not bleed in. */
    public CCModel shrinkUVs(double d) {
        for (int p = 0; p < verts.length; p += vp) {
            UV middle = new UV();
            for (int i = 0; i < vp; i++) middle.add(verts[p + i].uv);
            middle.multiply(1.0 / vp);
            for (int i = 0; i < vp; i++) {
                UV uv = verts[p + i].uv;
                uv.u += uv.u < middle.u ? d : -d;
                uv.v += uv.v < middle.v ? d : -d;
            }
        }
        return this;
    }

    /** The middle of all the vertices. */
    public Vector3 collapse() {
        Vector3 v = new Vector3();
        for (Vertex5 vert : verts) v.add(vert.vec);
        return v.multiply(1.0 / verts.length);
    }

    /** Moves the vertices of each side outwards by the offset for that side (min: the negative directions). */
    public CCModel zOffset(Cuboid6 offsets) {
        for (int i = 0; i < verts.length; i++) {
            int side = findSide(normals()[i]);
            if (side < 0) continue;
            Vector3 v = verts[i].vec;
            v.setSide(side, v.getSide(side) + (side % 2 == 0 ? offsets.min : offsets.max).getSide(side));
        }
        return this;
    }

    public CCModel apply(Transformation t) {
        for (Vertex5 v : verts) v.vec.apply(t);
        if (normals() != null) for (Vector3 n : normals()) if (n != null) t.applyN(n);
        return this;
    }

    public CCModel apply(UVTransformation t) {
        for (Vertex5 v : verts) v.uv.apply(t);
        return this;
    }

    public Cuboid6 bounds() {
        Cuboid6 c = new Cuboid6(new Vector3(Double.MAX_VALUE, Double.MAX_VALUE, Double.MAX_VALUE), new Vector3(-Double.MAX_VALUE, -Double.MAX_VALUE, -Double.MAX_VALUE));
        for (Vertex5 v : verts) c.enclose(v.vec);
        return c;
    }

    // ---- lighting

    /** Face normals for all the vertices. */
    public CCModel computeNormals() {
        return computeNormals(0, verts.length);
    }

    public CCModel computeNormals(int start, int length) {
        if (length % vp != 0 || start % vp != 0) throw new IllegalArgumentException("Cannot generate normals across polygons");
        Vector3[] n = getOrAllocate(CCRenderState.normalAttrib);
        for (int p = start; p < start + length; p += vp) {
            Vector3 origin = verts[p].vec;
            Vector3 normal = verts[p + 1].vec.copy().subtract(origin).crossProduct(verts[p + vp - 1].vec.copy().subtract(origin)).normalize();
            for (int j = 0; j < vp; j++) n[p + j] = normal.copy();
        }
        return this;
    }

    /** Gives the vertices at one place the average of their normals. */
    public CCModel smoothNormals() {
        Map<Vector3, Vector3> sums = new HashMap<>();
        Vector3[] n = normals();
        // adding 0 makes -0 and 0 the same place
        for (int i = 0; i < verts.length; i++) sums.computeIfAbsent(verts[i].vec.copy().add(0), v -> new Vector3()).add(n[i]);
        for (Vector3 sum : sums.values()) sum.normalize();
        for (int i = 0; i < verts.length; i++) n[i].set(sums.get(verts[i].vec.copy().add(0)));
        return this;
    }

    /** Stores the shading of a light model for the normals in the model (computes the normals when missing). */
    public CCModel computeLighting(LightModel light) {
        if (normals() == null) computeNormals();
        boolean fresh = !hasAttribute(CCRenderState.lightingAttrib);
        int[] shades = getOrAllocate(CCRenderState.lightingAttrib);
        for (int i = 0; i < verts.length; i++) shades[i] = light.apply(fresh ? -1 : shades[i], normals()[i]);
        return this;
    }

    /** Colours the whole model (0xRRGGBBAA). */
    public CCModel setColour(int c) {
        Arrays.fill(getOrAllocate(CCRenderState.colourAttrib), c);
        return this;
    }

    /** Light coordinates for the vertices, taking each one's side from its normal. */
    public CCModel computeLightCoords() {
        if (normals() == null) computeNormals();
        LC[] coords = getOrAllocate(CCRenderState.lightCoordAttrib);
        for (int i = 0; i < verts.length; i++) coords[i] = new LC().compute(verts[i].vec, normals()[i]);
        return this;
    }

    /** The side of a block the normal points to, or -1 for a slanted one. */
    public static int findSide(Vector3 normal) {
        for (int s = 0; s < 6; s++) if (normal.getSide(s) * (s % 2 == 0 ? -1 : 1) >= 0.99) return s;
        return -1;
    }

    // ---- rendering

    /** Draws the whole model through the pipeline of operations into the started Tessellator. */
    public void render(CCRenderState.IVertexOperation... ops) {
        render(0, verts.length, ops);
    }

    public void render(int start, int end, CCRenderState.IVertexOperation... ops) {
        CCRenderState.setPipeline(this, start, end, ops);
        CCRenderState.render();
    }

    /** Moved to the position, with the texture coordinates moved too. */
    public void render(double x, double y, double z, double u, double v) {
        render(new Vector3(x, y, z).translation(), new UVTranslation(u, v));
    }

    public void render(double x, double y, double z, UVTransformation u) {
        render(new Vector3(x, y, z).translation(), u);
    }

    public void render(Transformation t, double u, double v) {
        render(t, new UVTranslation(u, v));
    }

    // ---- blocks

    /**
     * A box model of the cuboid starting at vertex {@code i} (the model has {@code i} empty vertices before it): six quads in side order
     * (down, up, north, south, west, east) with block-style texture coordinates and the side as texture index.
     */
    public CCModel generateBlock(int i, Cuboid6 bounds) {
        return generateBlock(i, bounds, 0);
    }

    public CCModel generateBlock(int i, double x1, double y1, double z1, double x2, double y2, double z2) {
        return generateBlock(i, new Cuboid6(x1, y1, z1, x2, y2, z2), 0);
    }

    public CCModel generateBlock(int i, double x1, double y1, double z1, double x2, double y2, double z2, int mask) {
        return generateBlock(i, new Cuboid6(x1, y1, z1, x2, y2, z2), mask);
    }

    /** As above, leaving out the sides whose bit is set in the mask (the model must have room for the vertices of the others). */
    public CCModel generateBlock(int i, Cuboid6 bounds, int mask) {
        int at = i;
        for (int s = 0; s < 6; s++) {
            if ((mask & 1 << s) != 0) continue;
            face(verts, at, bounds, s);
            at += 4;
        }
        return this;
    }

    /** A new quad model holding the cuboid (the faces whose bit is set in the mask are left out). */
    public static CCModel generateBlockModel(Cuboid6 bounds, int mask) {
        int faces = 0;
        for (int s = 0; s < 6; s++) if ((mask & 1 << s) == 0) faces++;
        return quadModel(faces * 4).generateBlock(0, bounds, mask);
    }

    private static final String[][] BOX_CORNERS = {{"00101", "00000", "10010", "10111"}, {"11111", "11010", "01000", "01101"},
        {"01010", "11000", "10001", "00011"}, {"01100", "00101", "10111", "11110"}, {"01110", "01000", "00001", "00111"},
        {"10101", "10011", "11010", "11100"}};

    /**
     * A box as 1.7.10's entity models have them, 24 vertices from {@code i} on: a corner, a size and the place of its unfolded texture (all in texture pixels),
     * the size of the texture, and the number of pixels to a block.
     */
    public CCModel generateBox(int i, double x1, double y1, double z1, double w, double h, double d, double tx, double ty, double tw, double th, double f) {
        double x = x1 / f, y = y1 / f, z = z1 / f, ex = (x1 + w) / f, ey = (y1 + h) / f, ez = (z1 + d) / f;
        // each side: its stretch of the texture (left, right, top, bottom), then for each corner x, y, z (0: the near end, 1: the far one) and the end of u and v
        double low = ty + d, foot = ty + d + h;
        double[][] texture = {{tx + d + w, tx + d * 2 + w, low, ty}, {tx + d, tx + d + w, low, ty}, {tx + d + w, tx + d, low, foot},
            {tx + d * 2 + w * 2, tx + d * 2 + w, low, foot}, {tx + d, tx, low, foot}, {tx + d * 2 + w, tx + d + w, low, foot}};
        for (int side = 0; side < 6; side++) {
            double[] t = texture[side];
            for (int c = 0; c < 4; c++) {
                String p = BOX_CORNERS[side][c];
                verts[i++] = new Vertex5(p.charAt(0) == '0' ? x : ex, p.charAt(1) == '0' ? y : ey, p.charAt(2) == '0' ? z : ez,
                        t[p.charAt(3) - '0'] / tw, t[p.charAt(4) - '0' + 2] / th);
            }
        }
        return this;
    }

    /** The four vertices of a cuboid's face, clockwise seen from inside, written at offset; texture coordinates as a block's side shows them. */
    public static void face(Vertex5[] out, int offset, Cuboid6 c, int side) {
        double x1 = c.min.x, y1 = c.min.y, z1 = c.min.z, x2 = c.max.x, y2 = c.max.y, z2 = c.max.z;
        double[][] p = switch (side) {
            case 0 -> new double[][] {{x1, y1, z2}, {x1, y1, z1}, {x2, y1, z1}, {x2, y1, z2}};
            case 1 -> new double[][] {{x2, y2, z2}, {x2, y2, z1}, {x1, y2, z1}, {x1, y2, z2}};
            case 2 -> new double[][] {{x1, y1, z1}, {x1, y2, z1}, {x2, y2, z1}, {x2, y1, z1}};
            case 3 -> new double[][] {{x2, y1, z2}, {x2, y2, z2}, {x1, y2, z2}, {x1, y1, z2}};
            case 4 -> new double[][] {{x1, y1, z2}, {x1, y2, z2}, {x1, y2, z1}, {x1, y1, z1}};
            default -> new double[][] {{x2, y1, z1}, {x2, y2, z1}, {x2, y2, z2}, {x2, y1, z2}};
        };
        for (int j = 0; j < 4; j++) {
            double x = p[j][0], y = p[j][1], z = p[j][2];
            double u = switch (side) {
                case 2 -> 1 - x;
                case 4 -> z;
                case 5 -> 1 - z;
                default -> x;
            };
            out[offset + j] = new Vertex5(x, y, z, u, side < 2 ? z : 1 - y, side);
        }
    }

    // ---- OBJ files

    public static Map<String, CCModel> parseObjModels(ResourceLocation res) {
        return parseObjModels(res, 4, null);
    }

    public static Map<String, CCModel> parseObjModels(ResourceLocation res, Transformation coordSystem) {
        return parseObjModels(res, 4, coordSystem);
    }

    public static Map<String, CCModel> parseObjModels(ResourceLocation res, int vertexMode, Transformation coordSystem) {
        try {
            return parseObjModels(Minecraft.getMinecraft().getResourceManager().getResource(res).getInputStream(), vertexMode, coordSystem);
        } catch (IOException | RuntimeException e) {
            throw new RuntimeException("failed to load model: " + res, e);
        }
    }

    /** Reads the groups ("g") of a Wavefront OBJ file as models (quads or triangles per vertexMode), transformed by the given transformation. */
    public static Map<String, CCModel> parseObjModels(InputStream input, int vertexMode, Transformation coordSystem) throws IOException {
        List<Vector3> positions = new ArrayList<>();
        List<Vector3> uvs = new ArrayList<>();
        List<Vector3> norms = new ArrayList<>();
        Map<String, List<int[]>> groups = new java.util.LinkedHashMap<>();
        String group = "unnamed";
        try (BufferedReader r = new BufferedReader(new InputStreamReader(input, StandardCharsets.UTF_8))) {
            for (String line = r.readLine(); line != null; line = r.readLine()) {
                String[] t = line.trim().split("\\s+");
                switch (t[0]) {
                    case "v" -> {
                        Vector3 v = vector(t);
                        if (coordSystem != null) coordSystem.apply(v);
                        positions.add(v);
                    }
                    case "vt" -> uvs.add(new Vector3(Double.parseDouble(t[1]), 1 - Double.parseDouble(t[2]), 0));
                    case "vn" -> {
                        Vector3 n = vector(t).normalize();
                        if (coordSystem != null) coordSystem.applyN(n);
                        norms.add(n);
                    }
                    case "g" -> group = String.join(" ", Arrays.asList(t).subList(1, t.length));
                    case "f" -> {
                        int[][] corners = new int[t.length - 1][3];
                        for (int i = 1; i < t.length; i++) {
                            String[] idx = t[i].split("/");
                            for (int p = 0; p < idx.length; p++) if (!idx[p].isEmpty()) corners[i - 1][p] = Integer.parseInt(idx[p]);
                        }
                        List<int[]> polys = groups.computeIfAbsent(group, g -> new ArrayList<>());
                        if (vertexMode == 7) quadulate(polys, corners);
                        else triangulate(polys, corners);
                    }
                    default -> {
                    }
                }
            }
        }
        Map<String, CCModel> models = new HashMap<>();
        groups.forEach((name, polys) -> models.put(name, createModel(positions, uvs, norms, vertexMode, polys)));
        return models;
    }

    private static Vector3 vector(String[] line) {
        return new Vector3(Double.parseDouble(line[1]), Double.parseDouble(line[2]), Double.parseDouble(line[3]));
    }

    /** Adds a polygon as triangles, turned around: OBJ files count the corners the other way than the game draws them. */
    public static void triangulate(List<int[]> polys, int[][] corners) {
        for (int i = 2; i < corners.length; i++) polys.addAll(List.of(corners[0], corners[i], corners[i - 1]));
    }

    /** As {@link #triangulate} with quads; other polygons than those become triangles whose last corner counts twice. */
    public static void quadulate(List<int[]> polys, int[][] corners) {
        if (corners.length == 4) {
            polys.addAll(List.of(corners[0], corners[3], corners[2], corners[1]));
            return;
        }
        for (int i = 2; i < corners.length; i++) polys.addAll(List.of(corners[0], corners[i], corners[i - 1], corners[i - 1]));
    }

    /** A model from corners that name a position, a texture coordinate and a normal, counted from 1 (0: none). */
    public static CCModel createModel(List<Vector3> verts, List<Vector3> uvs, List<Vector3> normals, int vertexMode, List<int[]> polys) {
        int vp = vertexMode == 7 ? 4 : 3;
        if (polys.isEmpty() || polys.size() % vp != 0) throw new IllegalArgumentException("Invalid number of vertices for model: " + polys.size());
        boolean hasNormals = polys.get(0)[2] > 0;
        CCModel m = newModel(vertexMode, polys.size());
        for (int i = 0; i < polys.size(); i++) {
            int[] c = polys.get(i);
            if (c[2] > 0 != hasNormals) throw new IllegalArgumentException("Normals are an all or nothing deal here.");
            Vector3 uv = c[1] > 0 ? uvs.get(c[1] - 1) : new Vector3();
            m.verts[i] = new Vertex5(verts.get(c[0] - 1).copy(), uv.x, uv.y);
            if (hasNormals) m.getOrAllocate(CCRenderState.normalAttrib)[i] = normals.get(c[2] - 1).copy();
        }
        return m;
    }
}
