package legacyconnector.v1_12_2.net.minecraftforge.client.model.b3d;

import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableMap;
import com.google.common.collect.ImmutableSet;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import javax.vecmath.Matrix4f;
import javax.vecmath.Vector3f;
import javax.vecmath.Vector4f;
import legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState;
import legacyconnector.v1_12_2.net.minecraft.client.Minecraft;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.block.model.BakedQuad;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.block.model.IBakedModel;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.block.model.ItemCameraTransforms.TransformType;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.texture.TextureAtlasSprite;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.vertex.VertexFormat;
import legacyconnector.v1_12_2.net.minecraft.client.resources.IResource;
import legacyconnector.v1_12_2.net.minecraft.client.resources.IResourceManager;
import legacyconnector.v1_12_2.net.minecraft.util.EnumFacing;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;
import legacyconnector.v1_12_2.net.minecraftforge.client.model.ICustomModelLoader;
import legacyconnector.v1_12_2.net.minecraftforge.client.model.IModel;
import legacyconnector.v1_12_2.net.minecraftforge.client.model.ModelLoader;
import legacyconnector.v1_12_2.net.minecraftforge.client.model.ModelLoaderRegistry;
import legacyconnector.v1_12_2.net.minecraftforge.client.model.ModelStateComposition;
import legacyconnector.v1_12_2.net.minecraftforge.client.model.PerspectiveMapWrapper;
import legacyconnector.v1_12_2.net.minecraftforge.client.model.pipeline.LightUtil;
import legacyconnector.v1_12_2.net.minecraftforge.client.model.pipeline.UnpackedBakedQuad;
import legacyconnector.v1_12_2.net.minecraftforge.common.model.IModelPart;
import legacyconnector.v1_12_2.net.minecraftforge.common.model.IModelState;
import legacyconnector.v1_12_2.net.minecraftforge.common.model.Models;
import legacyconnector.v1_12_2.net.minecraftforge.common.model.TRSRTransformation;
import legacyconnector.v1_12_2.net.minecraftforge.common.property.IExtendedBlockState;
import legacyconnector.v1_12_2.net.minecraftforge.common.property.Properties;
import org.apache.commons.lang3.tuple.Pair;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Forge's loader of Blitz3D models ({@code .b3d}), for the domains a mod enabled with {@link #addDomain}. A model shows the pose of one of its
 * key frames (the first, or the one its {@code key} says); Forge's moving clips of such a model are not played.
 */
public enum B3DLoader implements ICustomModelLoader {
    INSTANCE;

    private static final Logger LOGGER = LogManager.getLogger("B3DLoader");
    private final Set<String> enabledDomains = new HashSet<>();
    /** The files read so far, null for one that could not be. */
    private final Map<ResourceLocation, B3DModel> cache = new HashMap<>();
    /** Domains of mods for 1.8: Forge then wrote the shade of a face into its colours, later the renderer of blocks does it. */
    private final Set<String> shadedDomains = new HashSet<>();
    private boolean registered;

    /** Forge registered its loader by itself; here that waits for the first mod that wants it. */
    public synchronized void addDomain(String domain) {
        String name = domain.toLowerCase(java.util.Locale.ROOT);
        enabledDomains.add(name);
        if (org.kylebeep.legacyconnector.util.LegacyCallers.callerWrittenFor().startsWith("1.8")) shadedDomains.add(name);
        if (!registered) {
            registered = true;
            ModelLoaderRegistry.registerLoader(this);
        }
    }

    @Override
    public synchronized void onResourceManagerReload(IResourceManager resourceManager) {
        cache.clear();
    }

    @Override
    public synchronized boolean accepts(ResourceLocation modelLocation) {
        return enabledDomains.contains(modelLocation.getNamespace()) && modelLocation.getPath().endsWith(".b3d");
    }

    @Override
    public synchronized IModel loadModel(ResourceLocation modelLocation) throws Exception {
        ResourceLocation file = new ResourceLocation(modelLocation.getNamespace(), modelLocation.getPath());
        if (!cache.containsKey(file)) {
            cache.put(file, null);
            try (IResource resource = open(Minecraft.getMinecraft().getResourceManager(), file)) {
                cache.put(file, new B3DModel.Parser(resource.getInputStream()).parse());
            }
        }
        B3DModel model = cache.get(file);
        if (model == null) return ModelLoaderRegistry.getMissingModel();
        B3DModel.Node root = model.getRoot();
        ImmutableSet<String> meshes = root.getKind() instanceof B3DModel.Mesh ? ImmutableSet.of(root.getName()) : ImmutableSet.of();
        return new ModelWrapper(modelLocation, model, meshes, true, true, 1);
    }

    synchronized boolean shadesColours(ResourceLocation modelLocation) {
        return shadedDomains.contains(modelLocation.getNamespace());
    }

    /** The file, or the one of its name in the other of models/block and models/item. */
    private static IResource open(IResourceManager manager, ResourceLocation file) throws IOException {
        try {
            return manager.getResource(file);
        } catch (FileNotFoundException e) {
            String path = file.getPath();
            if (path.startsWith("models/block/")) path = "models/item/" + path.substring("models/block/".length());
            else if (path.startsWith("models/item/")) path = "models/block/" + path.substring("models/item/".length());
            else throw e;
            return manager.getResource(new ResourceLocation(file.getNamespace(), path));
        }
    }

    /** A node as a part a model state can move. */
    public static class NodeJoint implements IModelPart {
        private final B3DModel.Node node;

        public NodeJoint(B3DModel.Node node) {
            this.node = node;
        }

        public B3DModel.Node getNode() {
            return node;
        }

        /** From the model's space into the node's own, as the file placed it. */
        public TRSRTransformation getInvBindPose() {
            Matrix4f inverse = place(node).getMatrix();
            inverse.invert();
            TRSRTransformation out = new TRSRTransformation(inverse);
            return node.getParent() == null ? out : out.compose(new NodeJoint(node.getParent()).getInvBindPose());
        }

        @Override
        public int hashCode() {
            return node.hashCode();
        }

        @Override
        public boolean equals(Object o) {
            return o instanceof NodeJoint other && other.node == node;
        }
    }

    private static TRSRTransformation place(B3DModel.Node node) {
        return new TRSRTransformation(node.getPos(), node.getRot(), node.getScale(), null);
    }

    /** The pose of an animation between two of its frames, on top of another state. */
    public static final class B3DState implements IModelState {
        private record Pose(B3DModel.Animation animation, B3DModel.Node node, int frame) {
        }

        /** As many as Forge kept: a mod that plays an animation asks for the same frames again and again. */
        private static final com.google.common.cache.Cache<Pose, TRSRTransformation> POSES = com.google.common.cache.CacheBuilder.newBuilder().maximumSize(16384)
                .expireAfterAccess(java.time.Duration.ofMinutes(2)).build();
        private final B3DModel.Animation animation;
        private final int frame;
        private final int nextFrame;
        private final float progress;
        private final IModelState parent;

        public B3DState(B3DModel.Animation animation, int frame) {
            this(animation, frame, frame, 0.0F);
        }

        public B3DState(B3DModel.Animation animation, int frame, IModelState parent) {
            this(animation, frame, frame, 0.0F, parent);
        }

        public B3DState(B3DModel.Animation animation, int frame, int nextFrame, float progress) {
            this(animation, frame, nextFrame, progress, null);
        }

        public B3DState(B3DModel.Animation animation, int frame, int nextFrame, float progress, IModelState parent) {
            this.animation = animation;
            this.frame = frame;
            this.nextFrame = nextFrame;
            this.progress = Math.max(0.0F, Math.min(1.0F, progress));
            this.parent = parent instanceof B3DState state ? state.parent : parent;
        }

        public B3DModel.Animation getAnimation() {
            return animation;
        }

        public int getFrame() {
            return frame;
        }

        public int getNextFrame() {
            return nextFrame;
        }

        public float getProgress() {
            return progress;
        }

        public IModelState getParent() {
            return parent;
        }

        @Override
        public Optional<TRSRTransformation> apply(Optional<? extends IModelPart> part) {
            // a state without a parent has no transform for the whole model (Forge failed here)
            if (!part.isPresent()) return parent == null ? Optional.empty() : parent.apply(part);
            if (!(part.get() instanceof NodeJoint joint)) return Optional.empty();
            B3DModel.Node node = joint.getNode();
            TRSRTransformation pose;
            if (progress < 1.0E-5F || frame == nextFrame) pose = getNodeMatrix(node, frame);
            else if (progress > 0.99999F) pose = getNodeMatrix(node, nextFrame);
            else pose = getNodeMatrix(node, frame).slerp(getNodeMatrix(node, nextFrame), progress);
            if (parent == null || node.getParent() != null) return Optional.of(pose);
            return Optional.of(parent.apply(part).orElse(TRSRTransformation.identity()).compose(pose));
        }

        public TRSRTransformation getNodeMatrix(B3DModel.Node node) {
            return getNodeMatrix(node, frame);
        }

        public TRSRTransformation getNodeMatrix(B3DModel.Node node, int frame) {
            return cached(animation, node, frame);
        }

        private static TRSRTransformation cached(B3DModel.Animation animation, B3DModel.Node node, int frame) {
            Pose key = new Pose(animation, node, frame);
            TRSRTransformation known = POSES.getIfPresent(key);
            if (known == null) POSES.put(key, known = getNodeMatrix(animation, node, frame));
            return known;
        }

        /** How a node's vertices move from the file's pose to that of a frame: through its parents, by its own key if it has one there. */
        public static TRSRTransformation getNodeMatrix(B3DModel.Animation animation, B3DModel.Node node, int frame) {
            B3DModel.Animation played = animation != null ? animation : node.getAnimation();
            B3DModel.Key key = played == null ? null : played.getKeys().get(frame, node);
            TRSRTransformation out = TRSRTransformation.identity();
            B3DModel.Node parent = node.getParent();
            if (parent != null) out = cached(animation, parent, frame).compose(place(parent));
            out = out.compose(key != null ? new TRSRTransformation(key.getPos(), key.getRot(), key.getScale(), null) : place(node));
            return out.compose(new NodeJoint(node).getInvBindPose());
        }
    }

    /** The model with its textures by the names the file gives them, of which a block state file sets the locations. */
    private static final class ModelWrapper implements IModel {
        private final ResourceLocation modelLocation;
        private final B3DModel model;
        private final ImmutableSet<String> meshes;
        private final ImmutableMap<String, ResourceLocation> textures;
        private final boolean smooth;
        private final boolean gui3d;
        private final int defaultKey;

        ModelWrapper(ResourceLocation modelLocation, B3DModel model, ImmutableSet<String> meshes, boolean smooth, boolean gui3d, int defaultKey) {
            this(modelLocation, model, meshes, smooth, gui3d, defaultKey, named(model.getTextures()));
        }

        ModelWrapper(ResourceLocation modelLocation, B3DModel model, ImmutableSet<String> meshes, boolean smooth, boolean gui3d, int defaultKey,
                ImmutableMap<String, ResourceLocation> textures) {
            this.modelLocation = modelLocation;
            this.model = model;
            this.meshes = meshes;
            this.smooth = smooth;
            this.gui3d = gui3d;
            this.defaultKey = defaultKey;
            this.textures = textures;
        }

        private static ImmutableMap<String, ResourceLocation> named(List<B3DModel.Texture> textures) {
            ImmutableMap.Builder<String, ResourceLocation> out = ImmutableMap.builder();
            for (B3DModel.Texture texture : textures) {
                String name = name(texture.getPath());
                out.put(texture.getPath(), new ResourceLocation(name.startsWith("#") ? name : "#" + name));
            }
            return out.buildKeepingLast(); // Forge refused a file that names a texture twice
        }

        private static String name(String path) {
            return path.endsWith(".png") ? path.substring(0, path.length() - 4) : path;
        }

        @Override
        public Collection<ResourceLocation> getTextures() {
            List<ResourceLocation> out = new ArrayList<>();
            for (ResourceLocation texture : textures.values()) if (!texture.getPath().startsWith("#")) out.add(texture);
            return out;
        }

        @Override
        public IBakedModel bake(IModelState state, VertexFormat format, Function<ResourceLocation, TextureAtlasSprite> bakedTextureGetter) {
            Map<String, TextureAtlasSprite> sprites = new java.util.LinkedHashMap<>();
            TextureAtlasSprite missing = bakedTextureGetter.apply(new ResourceLocation("missingno"));
            for (Map.Entry<String, ResourceLocation> e : textures.entrySet()) {
                if (e.getValue().getPath().startsWith("#")) {
                    LOGGER.error("unresolved texture '{}' for b3d model '{}'", e.getValue().getPath(), modelLocation);
                    sprites.put(e.getKey(), missing);
                } else {
                    sprites.put(e.getKey(), bakedTextureGetter.apply(e.getValue()));
                }
            }
            sprites.put("missingno", missing);
            return new BakedWrapper(model.getRoot(), state, smooth, gui3d, format, meshes, sprites, INSTANCE.shadesColours(modelLocation));
        }

        @Override
        public IModelState getDefaultState() {
            return new B3DState(model.getRoot().getAnimation(), defaultKey);
        }

        @Override
        public IModel retexture(ImmutableMap<String, String> replacements) {
            ImmutableMap.Builder<String, ResourceLocation> out = ImmutableMap.builder();
            for (Map.Entry<String, ResourceLocation> e : textures.entrySet()) {
                String replacement = replacements.get(name(e.getKey()));
                out.put(e.getKey(), replacement == null ? e.getValue() : new ResourceLocation(replacement));
            }
            return new ModelWrapper(modelLocation, model, meshes, smooth, gui3d, defaultKey, out.build());
        }

        /** {@code mesh}: the name of the meshes shown, one or a list; {@code key}: the frame shown (Forge left it out beside a single name). */
        @Override
        public IModel process(ImmutableMap<String, String> customData) {
            if (!customData.containsKey("mesh") && !customData.containsKey("key")) return this;
            ImmutableSet<String> shown = meshes;
            int key = defaultKey;
            if (customData.containsKey("mesh")) {
                JsonElement mesh = JsonParser.parseString(customData.get("mesh"));
                ImmutableSet.Builder<String> names = ImmutableSet.builder();
                for (JsonElement e : mesh.isJsonArray() ? mesh.getAsJsonArray() : Collections.singletonList(mesh)) {
                    if (!e.isJsonPrimitive() || !e.getAsJsonPrimitive().isString()) {
                        LOGGER.error("unknown mesh definition '{}' for b3d model '{}'", mesh, modelLocation);
                        return this;
                    }
                    names.add(e.getAsString());
                }
                shown = names.build();
                if (!mesh.isJsonArray()) return new ModelWrapper(modelLocation, model, shown, smooth, gui3d, defaultKey, textures);
            }
            if (customData.containsKey("key")) {
                JsonElement frame = JsonParser.parseString(customData.get("key"));
                if (!frame.isJsonPrimitive() || !frame.getAsJsonPrimitive().isNumber()) {
                    LOGGER.error("unknown keyframe definition '{}' for b3d model '{}'", frame, modelLocation);
                    return this;
                }
                key = frame.getAsNumber().intValue();
            }
            return new ModelWrapper(modelLocation, model, shown, smooth, gui3d, key, textures);
        }

        @Override
        public IModel smoothLighting(boolean value) {
            return value == smooth ? this : new ModelWrapper(modelLocation, model, meshes, value, gui3d, defaultKey, textures);
        }

        @Override
        public IModel gui3d(boolean value) {
            return value == gui3d ? this : new ModelWrapper(modelLocation, model, meshes, smooth, value, defaultKey, textures);
        }
    }

    @net.minecraftforge.api.distmarker.OnlyIn(net.minecraftforge.api.distmarker.Dist.CLIENT)
    private static final class BakedWrapper implements IBakedModel {
        private final B3DModel.Node root;
        private final IModelState state;
        private final boolean smooth;
        private final boolean gui3d;
        private final VertexFormat format;
        private final Set<String> meshes;
        private final Map<String, TextureAtlasSprite> textures;
        private final boolean shaded;
        private List<BakedQuad> quads;

        BakedWrapper(B3DModel.Node root, IModelState state, boolean smooth, boolean gui3d, VertexFormat format, Set<String> meshes,
                Map<String, TextureAtlasSprite> textures, boolean shaded) {
            this.shaded = shaded;
            this.root = root;
            this.state = state;
            this.smooth = smooth;
            this.gui3d = gui3d;
            this.format = format;
            this.meshes = meshes;
            this.textures = textures;
        }

        @Override
        public synchronized List<BakedQuad> getQuads(IBlockState blockState, EnumFacing side, long rand) {
            if (side != null) return ImmutableList.of();
            IModelState animated = animation(blockState);
            if (animated != null) return quads(animated);
            if (quads == null) quads = quads(state);
            return quads;
        }

        /** The state an animated block gives with itself, on top of the one the model was baked with; null without one. */
        private IModelState animation(IBlockState blockState) {
            if (!(blockState instanceof IExtendedBlockState extended) || !extended.getUnlistedNames().contains(Properties.AnimationProperty)) return null;
            IModelState given = extended.getValue(Properties.AnimationProperty);
            IModelState below = state instanceof B3DState own ? own.getParent() : state;
            return given == null || below == null ? given : new ModelStateComposition(below, given);
        }

        private List<BakedQuad> quads(IModelState state) {
            TRSRTransformation global = state.apply(Optional.empty()).orElse(TRSRTransformation.identity());
            Map<B3DModel.Node, Matrix4f> poses = new java.util.IdentityHashMap<>();
            ImmutableList.Builder<BakedQuad> out = ImmutableList.builder();
            addQuads(root, state, ImmutableList.of(), node -> new Matrix4f(poses.computeIfAbsent(node,
                    n -> global.compose(state.apply(Optional.of(new NodeJoint(n))).orElse(TRSRTransformation.identity())).getMatrix())), out);
            return out.build();
        }

        private void addQuads(B3DModel.Node node, IModelState state, ImmutableList<String> above, Function<B3DModel.Node, Matrix4f> poses,
                ImmutableList.Builder<BakedQuad> out) {
            ImmutableList<String> path = ImmutableList.<String>builder().addAll(above).add(node.getName()).build();
            for (B3DModel.Node child : node.getNodes().values()) addQuads(child, state, path, poses, out);
            if (!(node.getKind() instanceof B3DModel.Mesh mesh) || !meshes.contains(node.getName())) return;
            if (state.apply(Optional.of(Models.getHiddenModelPart(path))).isPresent()) return; // hidden by the state
            for (B3DModel.Face face : mesh.bake(poses)) {
                Vector3f normal = face.getNormal();
                TextureAtlasSprite sprite = sprite(face.getBrush());
                UnpackedBakedQuad.Builder quad = new UnpackedBakedQuad.Builder(format);
                quad.setQuadOrientation(EnumFacing.getFacingFromVector(normal.x, normal.y, normal.z));
                quad.setTexture(sprite);
                if (shaded) quad.setApplyDiffuseLighting(false); // it is in the colours
                else quad.setContractUVs(true);
                put(quad, face.getV1(), normal, sprite);
                put(quad, face.getV2(), normal, sprite);
                put(quad, face.getV3(), normal, sprite);
                put(quad, face.getV3(), normal, sprite);
                out.add(quad.build());
            }
        }

        private TextureAtlasSprite sprite(B3DModel.Brush brush) {
            if (brush == null || brush.getTextures().isEmpty() || brush.getTextures().get(0) == null) return textures.get("missingno");
            B3DModel.Texture first = brush.getTextures().get(0);
            return first == B3DModel.Texture.WHITE ? ModelLoader.White.INSTANCE : textures.get(first.getPath());
        }

        private void put(UnpackedBakedQuad.Builder quad, B3DModel.Vertex vertex, Vector3f faceNormal, TextureAtlasSprite sprite) {
            for (int e = 0; e < format.getElementCount(); e++) {
                switch (format.getElement(e).getUsage()) {
                    case POSITION -> quad.put(e, vertex.getPos().x, vertex.getPos().y, vertex.getPos().z, 1.0F);
                    case COLOR -> {
                        float light = shaded ? LightUtil.diffuseLight(faceNormal.x, faceNormal.y, faceNormal.z) : 1.0F;
                        Vector4f color = vertex.getColor();
                        if (color == null) quad.put(e, light, light, light, 1.0F);
                        else quad.put(e, light * color.x, light * color.y, light * color.z, color.w);
                    }
                    case UV -> {
                        if (format.getElement(e).getIndex() < vertex.getTexCoords().length) {
                            Vector4f uv = vertex.getTexCoords()[0];
                            quad.put(e, sprite.getInterpolatedU(uv.x * 16.0F), sprite.getInterpolatedV(uv.y * 16.0F), 0.0F, 1.0F);
                        } else {
                            quad.put(e, 0.0F, 0.0F, 0.0F, 1.0F);
                        }
                    }
                    case NORMAL -> {
                        Vector3f normal = vertex.getNormal() != null ? vertex.getNormal() : faceNormal;
                        quad.put(e, normal.x, normal.y, normal.z, 0.0F);
                    }
                    default -> quad.put(e);
                }
            }
        }

        @Override
        public boolean isAmbientOcclusion() {
            return smooth;
        }

        @Override
        public boolean isGui3d() {
            return gui3d;
        }

        @Override
        public boolean isBuiltInRenderer() {
            return false;
        }

        @Override
        public TextureAtlasSprite getParticleTexture() {
            return textures.values().iterator().next();
        }

        @Override
        public Pair<? extends IBakedModel, Matrix4f> handlePerspective(TransformType cameraTransformType) {
            return PerspectiveMapWrapper.handlePerspective(this, state, cameraTransformType);
        }
    }
}
