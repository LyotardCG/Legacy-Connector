package legacyconnector.v1_12_2.net.minecraftforge.client.model.b3d;

import com.google.common.collect.HashBasedTable;
import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableMap;
import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.ImmutableSet;
import com.google.common.collect.ImmutableTable;
import com.google.common.collect.Table;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import javax.vecmath.Matrix3f;
import javax.vecmath.Matrix4f;
import javax.vecmath.Quat4f;
import javax.vecmath.Vector2f;
import javax.vecmath.Vector3f;
import javax.vecmath.Vector4f;
import org.apache.commons.lang3.tuple.Pair;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/** A Blitz3D file read into memory: its textures, brushes and tree of nodes (meshes, bones, pivots) with their key frames. */
public class B3DModel {
    private static final Logger LOGGER = LogManager.getLogger("B3DLoader");
    private final List<Texture> textures;
    private final List<Brush> brushes;
    private final Node root;
    private final ImmutableMap<String, Node> meshes;

    public B3DModel(List<Texture> textures, List<Brush> brushes, Node root, ImmutableMap<String, Node> meshes) {
        this.textures = textures;
        this.brushes = brushes;
        this.root = root;
        this.meshes = meshes;
    }

    public List<Texture> getTextures() {
        return textures;
    }

    public List<Brush> getBrushes() {
        return brushes;
    }

    public Node getRoot() {
        return root;
    }

    public ImmutableMap<String, Node> getMeshes() {
        return meshes;
    }

    /**
     * Reads the file: nested chunks of a four letter tag, a length and the contents. A node's keys belong to the animation of the nearest node
     * around it that has one.
     */
    public static class Parser {
        private static final int VERSION = 1;
        private final ByteBuffer buf;
        private final List<Texture> textures = new ArrayList<>();
        private final List<Brush> brushes = new ArrayList<>();
        /** The vertices of the mesh being read. */
        private List<Vertex> vertices = new ArrayList<>();
        private final Map<String, Node> meshes = new LinkedHashMap<>();
        /** Keys by frame and node; a node's own are under an empty name until the node is made. */
        private final Deque<Table<Integer, Optional<Node>, Key>> animations = new ArrayDeque<>();
        private B3DModel result;

        public Parser(InputStream in) throws IOException {
            byte[] head = in.readNBytes(8);
            if (head.length < 8) throw new java.io.EOFException("No b3d header");
            int length = ByteBuffer.wrap(head).order(ByteOrder.LITTLE_ENDIAN).getInt(4);
            if (length < 0 || length + 8 < 0) throw new IOException("File is too large");
            byte[] body = in.readNBytes(length);
            if (body.length < length) throw new java.io.EOFException("Expected " + length + " bytes, got " + body.length);
            buf = ByteBuffer.allocate(length + 8).order(ByteOrder.LITTLE_ENDIAN).put(head).put(body).flip();
        }

        public B3DModel parse() throws IOException {
            if (result != null) return result;
            String tag = tag();
            if (!tag.equals("BB3D")) throw new IOException("Expected chunk BB3D, got " + tag);
            Node[] root = new Node[1];
            chunk(() -> {
                int version = buf.getInt();
                if (version / 100 > 0) throw new IOException("Unsupported major model version: " + version / 100.0F);
                if (version % 100 > VERSION) LOGGER.warn("Minor version difference in model: {}", version / 100.0F);
                while (buf.hasRemaining()) {
                    switch (tag()) {
                        case "TEXS" -> chunk(this::readTextures);
                        case "BRUS" -> chunk(this::readBrushes);
                        case "NODE" -> root[0] = readNode();
                        default -> chunk(this::skip);
                    }
                }
            });
            return result = new B3DModel(textures, brushes, root[0], ImmutableMap.copyOf(meshes));
        }

        private interface Reader {
            void read() throws IOException;
        }

        private String tag() {
            byte[] tag = new byte[4];
            buf.get(tag);
            return new String(tag, StandardCharsets.US_ASCII);
        }

        /** Reads a chunk whose tag was read, with the buffer ending where the chunk does. */
        private void chunk(Reader contents) throws IOException {
            int length = buf.getInt();
            int outer = buf.limit();
            buf.limit(buf.position() + length);
            contents.read();
            buf.limit(outer);
        }

        private void skip() {
            buf.position(buf.limit());
        }

        private String string() {
            int start = buf.position();
            while (buf.get() != 0) {
            }
            byte[] bytes = new byte[buf.position() - start - 1];
            buf.get(start, bytes);
            return new String(bytes, StandardCharsets.UTF_8);
        }

        private Vector3f vector3() {
            return new Vector3f(buf.getFloat(), buf.getFloat(), buf.getFloat());
        }

        private Vector4f vector4() {
            return new Vector4f(buf.getFloat(), buf.getFloat(), buf.getFloat(), buf.getFloat());
        }

        /** The file has w first. */
        private Quat4f quaternion() {
            float w = buf.getFloat();
            return new Quat4f(buf.getFloat(), buf.getFloat(), buf.getFloat(), w);
        }

        private static <T> T at(List<T> list, int index, String what) {
            if (index >= 0 && index < list.size()) return list.get(index);
            LOGGER.error("{} {} is out of range", what, index);
            return null;
        }

        private Brush brush(int index) {
            return index == -1 ? null : at(brushes, index, "brush");
        }

        private void readTextures() {
            while (buf.hasRemaining()) {
                textures.add(new Texture(string(), buf.getInt(), buf.getInt(), new Vector2f(buf.getFloat(), buf.getFloat()),
                        new Vector2f(buf.getFloat(), buf.getFloat()), buf.getFloat()));
            }
        }

        private void readBrushes() {
            int count = buf.getInt();
            while (buf.hasRemaining()) {
                String name = string();
                Vector4f color = vector4();
                float shininess = buf.getFloat();
                int blend = buf.getInt(), fx = buf.getInt();
                List<Texture> used = new ArrayList<>();
                for (int i = 0; i < count; i++) {
                    int index = buf.getInt();
                    used.add(index == -1 ? Texture.WHITE : at(textures, index, "texture"));
                }
                brushes.add(new Brush(name, color, shininess, blend, fx, used));
            }
        }

        private void readVertices() {
            int flags = buf.getInt(), sets = buf.getInt(), size = buf.getInt();
            vertices = new ArrayList<>();
            while (buf.hasRemaining()) {
                Vector3f pos = vector3();
                Vector3f normal = (flags & 1) != 0 ? vector3() : null;
                Vector4f color = (flags & 2) != 0 ? vector4() : null;
                Vector4f[] uv = new Vector4f[sets];
                for (int i = 0; i < sets; i++) {
                    uv[i] = new Vector4f(0.0F, 0.0F, 0.0F, 1.0F);
                    if (size < 1 || size > 4) {
                        LOGGER.error("Unsupported number of texture coords: {}", size);
                        continue;
                    }
                    uv[i].x = buf.getFloat();
                    if (size > 1) uv[i].y = buf.getFloat();
                    if (size > 2) uv[i].z = buf.getFloat();
                    if (size > 3) uv[i].w = buf.getFloat();
                }
                vertices.add(new Vertex(pos, normal, color, uv));
            }
        }

        private Mesh readMesh() throws IOException {
            Mesh[] out = new Mesh[1];
            chunk(() -> {
                int brush = buf.getInt();
                expect("VRTS");
                chunk(this::readVertices);
                List<Face> faces = new ArrayList<>();
                while (buf.hasRemaining()) {
                    expect("TRIS");
                    chunk(() -> {
                        Brush own = brush(buf.getInt());
                        while (buf.hasRemaining()) {
                            faces.add(new Face(at(vertices, buf.getInt(), "vertex"), at(vertices, buf.getInt(), "vertex"),
                                    at(vertices, buf.getInt(), "vertex"), own));
                        }
                    });
                }
                out[0] = new Mesh(Pair.of(brush(brush), faces));
            });
            return out[0];
        }

        private void expect(String expected) throws IOException {
            String tag = tag();
            if (!tag.equals(expected)) throw new IOException("Expected chunk " + expected + ", got " + tag);
        }

        private void readKeys() {
            int flags = buf.getInt();
            Table<Integer, Optional<Node>, Key> keys = animations.peek();
            while (buf.hasRemaining()) {
                int frame = buf.getInt();
                Vector3f pos = (flags & 1) != 0 ? vector3() : null;
                Vector3f scale = (flags & 2) != 0 ? vector3() : null;
                Quat4f rot = (flags & 4) != 0 ? quaternion() : null;
                // a later chunk's key of the same frame takes the place of the one before, with what it leaves out: Forge meant to join them but never did
                keys.put(frame, Optional.empty(), new Key(pos, scale, rot));
            }
        }

        private Node readNode() throws IOException {
            Node[] out = new Node[1];
            animations.push(HashBasedTable.create());
            chunk(() -> {
                String name = string();
                Vector3f pos = vector3(), scale = vector3();
                Quat4f rot = quaternion();
                List<Node> children = new ArrayList<>();
                IKind<?>[] kinds = new IKind<?>[2];
                float[] animation = new float[4];
                while (buf.hasRemaining()) {
                    switch (tag()) {
                        case "MESH" -> kinds[0] = readMesh();
                        case "BONE" -> chunk(() -> {
                            List<Pair<Vertex, Float>> weights = new ArrayList<>();
                            while (buf.hasRemaining()) weights.add(Pair.of(at(vertices, buf.getInt(), "vertex"), buf.getFloat()));
                            kinds[1] = new Bone(weights);
                        });
                        case "KEYS" -> chunk(this::readKeys);
                        case "NODE" -> children.add(readNode());
                        case "ANIM" -> chunk(() -> {
                            animation[0] = 1.0F;
                            animation[1] = buf.getInt();
                            animation[2] = buf.getInt();
                            animation[3] = buf.getFloat();
                        });
                        default -> chunk(this::skip);
                    }
                }
                Table<Integer, Optional<Node>, Key> keys = animations.pop();
                IKind<?> kind = kinds[0] != null ? kinds[0] : kinds[1] != null ? kinds[1] : new Pivot();
                Node node = new Node(name, pos, scale, rot, children, kind);
                if (kind instanceof Mesh) meshes.put(name, node);
                if (animation[0] != 0.0F) {
                    ImmutableTable.Builder<Integer, Node, Key> own = ImmutableTable.builder();
                    for (var cell : keys.cellSet()) own.put(cell.getRowKey(), cell.getColumnKey().orElse(node), cell.getValue());
                    node.setAnimation(new Animation((int) animation[1], (int) animation[2], animation[3], own.build()));
                } else if (!animations.isEmpty()) { // keys without any animation around them move nothing (Forge failed on such a file)
                    for (var cell : keys.cellSet()) animations.peek().put(cell.getRowKey(), Optional.of(cell.getColumnKey().orElse(node)), cell.getValue());
                }
                out[0] = node;
            });
            return out[0];
        }
    }

    public static class Texture {
        public static final Texture WHITE = new Texture("builtin/white", 0, 0, new Vector2f(0, 0), new Vector2f(1, 1), 0);
        private final String path;
        private final int flags;
        private final int blend;
        private final Vector2f pos;
        private final Vector2f scale;
        private final float rot;

        public Texture(String path, int flags, int blend, Vector2f pos, Vector2f scale, float rot) {
            this.path = path;
            this.flags = flags;
            this.blend = blend;
            this.pos = pos;
            this.scale = scale;
            this.rot = rot;
        }

        public String getPath() {
            return path;
        }

        public int getFlags() {
            return flags;
        }

        public int getBlend() {
            return blend;
        }

        public Vector2f getPos() {
            return pos;
        }

        public Vector2f getScale() {
            return scale;
        }

        public float getRot() {
            return rot;
        }
    }

    public static class Brush {
        private final String name;
        private final Vector4f color;
        private final float shininess;
        private final int blend;
        private final int fx;
        private final List<Texture> textures;

        public Brush(String name, Vector4f color, float shininess, int blend, int fx, List<Texture> textures) {
            this.name = name;
            this.color = color;
            this.shininess = shininess;
            this.blend = blend;
            this.fx = fx;
            this.textures = textures;
        }

        public String getName() {
            return name;
        }

        public Vector4f getColor() {
            return color;
        }

        public float getShininess() {
            return shininess;
        }

        public int getBlend() {
            return blend;
        }

        public int getFx() {
            return fx;
        }

        public List<Texture> getTextures() {
            return textures;
        }
    }

    public static class Vertex {
        private final Vector3f pos;
        private final Vector3f normal;
        private final Vector4f color;
        private final Vector4f[] texCoords;

        public Vertex(Vector3f pos, Vector3f normal, Vector4f color, Vector4f[] texCoords) {
            this.pos = pos;
            this.normal = normal;
            this.color = color;
            this.texCoords = texCoords;
        }

        /** The vertex moved by the bones that hold it, each by its weight; one no bone holds stays. */
        public Vertex bake(Mesh mesh, Function<Node, Matrix4f> poses) {
            Matrix4f moved = new Matrix4f();
            float total = 0.0F;
            for (Pair<Float, Node> weight : mesh.getWeightMap().get(this)) {
                total += weight.getLeft();
                Matrix4f pose = poses.apply(weight.getRight());
                pose.mul(weight.getLeft());
                moved.add(pose);
            }
            if (Math.abs(total) > 1.0E-4F) moved.mul(1.0F / total);
            else moved.setIdentity();
            Vector4f at = new Vector4f(pos.x, pos.y, pos.z, 1.0F);
            moved.transform(at);
            Vector3f turned = null;
            if (normal != null) {
                Matrix3f forNormals = new Matrix3f();
                moved.getRotationScale(forNormals);
                forNormals.invert();
                forNormals.transpose();
                turned = new Vector3f(normal);
                forNormals.transform(turned);
                turned.normalize();
            }
            return new Vertex(new Vector3f(at.x / at.w, at.y / at.w, at.z / at.w), turned, color, texCoords);
        }

        public Vector3f getPos() {
            return pos;
        }

        public Vector3f getNormal() {
            return normal;
        }

        public Vector4f getColor() {
            return color;
        }

        public Vector4f[] getTexCoords() {
            return texCoords;
        }
    }

    public static class Face {
        private final Vertex v1;
        private final Vertex v2;
        private final Vertex v3;
        private final Brush brush;
        private final Vector3f normal;

        public Face(Vertex v1, Vertex v2, Vertex v3, Brush brush) {
            this(v1, v2, v3, brush, getNormal(v1, v2, v3));
        }

        public Face(Vertex v1, Vertex v2, Vertex v3, Brush brush, Vector3f normal) {
            this.v1 = v1;
            this.v2 = v2;
            this.v3 = v3;
            this.brush = brush;
            this.normal = normal;
        }

        public Vertex getV1() {
            return v1;
        }

        public Vertex getV2() {
            return v2;
        }

        public Vertex getV3() {
            return v3;
        }

        public Brush getBrush() {
            return brush;
        }

        public Vector3f getNormal() {
            return normal;
        }

        public static Vector3f getNormal(Vertex v1, Vertex v2, Vertex v3) {
            Vector3f a = new Vector3f(v2.getPos()), b = new Vector3f(v3.getPos()), out = new Vector3f();
            a.sub(v1.getPos());
            b.sub(v1.getPos());
            out.cross(a, b);
            out.normalize();
            return out;
        }
    }

    /** Where a node is in one frame; what is null is not moved by that key. */
    public static class Key {
        private final Vector3f pos;
        private final Vector3f scale;
        private final Quat4f rot;

        public Key(Vector3f pos, Vector3f scale, Quat4f rot) {
            this.pos = pos;
            this.scale = scale;
            this.rot = rot;
        }

        public Vector3f getPos() {
            return pos;
        }

        public Vector3f getScale() {
            return scale;
        }

        public Quat4f getRot() {
            return rot;
        }
    }

    public static class Animation {
        private final int flags;
        private final int frames;
        private final float fps;
        private final ImmutableTable<Integer, Node, Key> keys;

        public Animation(int flags, int frames, float fps, ImmutableTable<Integer, Node, Key> keys) {
            this.flags = flags;
            this.frames = frames;
            this.fps = fps;
            this.keys = keys;
        }

        public int getFlags() {
            return flags;
        }

        public int getFrames() {
            return frames;
        }

        public float getFps() {
            return fps;
        }

        public ImmutableTable<Integer, Node, Key> getKeys() {
            return keys;
        }
    }

    /** What a node is: a mesh, a bone or only a pivot for the nodes in it. */
    public interface IKind<K extends IKind<K>> {
        void setParent(Node parent);

        Node getParent();
    }

    public static class Node {
        private final String name;
        private final Vector3f pos;
        private final Vector3f scale;
        private final Quat4f rot;
        private final ImmutableMap<String, Node> nodes;
        private final IKind<?> kind;
        private Animation animation;
        private Node parent;

        public Node(String name, Vector3f pos, Vector3f scale, Quat4f rot, List<Node> nodes, IKind<?> kind) {
            this.name = name;
            this.pos = pos;
            this.scale = scale;
            this.rot = rot;
            ImmutableMap.Builder<String, Node> byName = ImmutableMap.builder();
            for (Node node : nodes) byName.put(node.getName(), node);
            this.nodes = byName.build();
            this.kind = kind;
            kind.setParent(this);
            for (Node node : nodes) node.setParent(this);
        }

        /** Also that of every node below without one of its own. */
        public void setAnimation(Animation animation) {
            this.animation = animation;
            for (Node node : nodes.values()) if (node.getAnimation() == null) node.setAnimation(animation);
        }

        public String getName() {
            return name;
        }

        public IKind<?> getKind() {
            return kind;
        }

        public Vector3f getPos() {
            return pos;
        }

        public Vector3f getScale() {
            return scale;
        }

        public Quat4f getRot() {
            return rot;
        }

        public ImmutableMap<String, Node> getNodes() {
            return nodes;
        }

        public Animation getAnimation() {
            return animation;
        }

        public Node getParent() {
            return parent;
        }

        public void setParent(Node parent) {
            this.parent = parent;
        }
    }

    public static class Pivot implements IKind<Pivot> {
        private Node parent;

        @Override
        public void setParent(Node parent) {
            this.parent = parent;
        }

        @Override
        public Node getParent() {
            return parent;
        }
    }

    public static class Bone implements IKind<Bone> {
        private Node parent;
        private final List<Pair<Vertex, Float>> data;

        public Bone(List<Pair<Vertex, Float>> data) {
            this.data = data;
        }

        public List<Pair<Vertex, Float>> getData() {
            return data;
        }

        @Override
        public void setParent(Node parent) {
            this.parent = parent;
        }

        @Override
        public Node getParent() {
            return parent;
        }
    }

    public static class Mesh implements IKind<Mesh> {
        private Node parent;
        private final Brush brush;
        private final ImmutableList<Face> faces;
        private Set<Node> bones = Collections.emptySet();
        private ImmutableMultimap<Vertex, Pair<Float, Node>> weightMap = ImmutableMultimap.of();

        public Mesh(Pair<Brush, ? extends Collection<Face>> data) {
            this.brush = data.getLeft();
            this.faces = ImmutableList.copyOf(data.getRight());
        }

        public ImmutableMultimap<Vertex, Pair<Float, Node>> getWeightMap() {
            return weightMap;
        }

        public ImmutableList<Face> bake(Function<Node, Matrix4f> poses) {
            Map<Vertex, Vertex> done = new HashMap<>();
            ImmutableList.Builder<Face> out = ImmutableList.builder();
            for (Face face : faces) {
                out.add(new Face(done.computeIfAbsent(face.getV1(), v -> v.bake(this, poses)), done.computeIfAbsent(face.getV2(), v -> v.bake(this, poses)),
                        done.computeIfAbsent(face.getV3(), v -> v.bake(this, poses)), face.getBrush()));
            }
            return out.build();
        }

        public Brush getBrush() {
            return brush;
        }

        public ImmutableList<Face> getFaces() {
            return faces;
        }

        public ImmutableSet<Node> getBones() {
            return ImmutableSet.copyOf(bones);
        }

        /** The bones are the bone nodes below the mesh's node that hang together with it. */
        @Override
        public void setParent(Node parent) {
            this.parent = parent;
            bones = new LinkedHashSet<>();
            Deque<Node> open = new ArrayDeque<>(parent.getNodes().values());
            ImmutableMultimap.Builder<Vertex, Pair<Float, Node>> weights = ImmutableMultimap.builder();
            while (!open.isEmpty()) {
                Node node = open.pop();
                if (!(node.getKind() instanceof Bone bone)) continue;
                bones.add(node);
                open.addAll(node.getNodes().values());
                for (Pair<Vertex, Float> weight : bone.getData()) {
                    if (weight.getLeft() != null) weights.put(weight.getLeft(), Pair.of(weight.getRight(), node));
                }
            }
            weightMap = weights.build();
        }

        @Override
        public Node getParent() {
            return parent;
        }
    }
}
