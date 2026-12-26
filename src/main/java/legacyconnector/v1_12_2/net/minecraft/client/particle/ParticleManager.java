package legacyconnector.v1_12_2.net.minecraft.client.particle;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState;
import legacyconnector.v1_12_2.net.minecraft.util.EnumFacing;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.world.World;

/**
 * {@code Minecraft.effectRenderer}: the mods' particles, ticked with the client and drawn after the vanilla ones (see
 * {@code LegacyParticles1122}). Vanilla particles a mod spawns by id become modern particles; block break and hit effects are the modern
 * particle engine's.
 */
public class ParticleManager {
    public static final ResourceLocation PARTICLE_TEXTURES = new ResourceLocation("textures/particle/particles.png");
    private static final int MAX_PARTICLES = 16384;

    /**
     * Draws a particle that overrides {@code renderParticle} (its own BufferBuilder geometry), for the rendering shim to set: arguments are
     * the particle, partial ticks and 1.12's five camera rotation values in renderParticle's order. Unset, such particles are not drawn.
     */
    public interface CustomRenderer {
        void render(Particle particle, float partialTicks, float rotationX, float rotationZ, float rotationYZ, float rotationXY, float rotationXZ);
    }

    public static volatile CustomRenderer mcc$customRenderer;

    protected World world;

    /** Phantom: redirected to {@link #mcc$get$fxLayers}: 1.12's per-layer particle queues; the modern engine keeps its own, so a fresh empty set. */
    @Deprecated
    public ArrayDeque<Particle>[][] fxLayers;

    @SuppressWarnings("unchecked")
    public static ArrayDeque<Particle>[][] mcc$get$fxLayers(ParticleManager m) {
        ArrayDeque<Particle>[][] layers = new ArrayDeque[4][];
        for (int i = 0; i < layers.length; i++) {
            layers[i] = new ArrayDeque[2];
            for (int j = 0; j < 2; j++) layers[i][j] = new ArrayDeque<>();
        }
        return layers;
    }

    public static void mcc$set$fxLayers(ParticleManager m, ArrayDeque<Particle>[][] v) {
    }

    /** Phantom: what the particles' textures are bound with ({@link #mcc$get$renderer}). */
    @Deprecated
    public legacyconnector.v1_12_2.net.minecraft.client.renderer.texture.TextureManager renderer;
    private legacyconnector.v1_12_2.net.minecraft.client.renderer.texture.TextureManager mcc$renderer;

    /** The game's own manager is made before the texture manager is, so it is asked for when read. */
    public static legacyconnector.v1_12_2.net.minecraft.client.renderer.texture.TextureManager mcc$get$renderer(ParticleManager m) {
        return m.mcc$renderer != null ? m.mcc$renderer : legacyconnector.v1_12_2.net.minecraft.client.Minecraft.getMinecraft().getTextureManager();
    }

    public static void mcc$set$renderer(ParticleManager m, legacyconnector.v1_12_2.net.minecraft.client.renderer.texture.TextureManager value) {
        m.mcc$renderer = value;
    }
    private final ArrayDeque<Particle> particles = new ArrayDeque<>();
    private final ArrayDeque<Particle> queue = new ArrayDeque<>();
    /**
     * The emitters mods put here themselves; {@link #emitParticleAtEntity} uses the modern engine's. The field was a Queue in 1.12.2 and a List in 1.8.9:
     * the object is both.
     */
    private final java.util.Queue<ParticleEmitter> particleEmitters = new java.util.LinkedList<>();
    private final Random rand = new Random();

    public ParticleManager() {
    }

    /** 1.12's constructor: a separate manager (mods draw particles of their own GUIs or worlds with one); textures are the shared ones. */
    public ParticleManager(World worldIn, legacyconnector.v1_12_2.net.minecraft.client.renderer.texture.TextureManager rendererIn) {
        this.world = worldIn;
        this.mcc$renderer = rendererIn;
    }

    public void addEffect(Particle effect) {
        // a tile entity or entity renderer that spawns particles while it draws runs a second time in Iris's shadow pass
        if (effect == null || org.kylebeep.legacyconnector.compat.IrisState.compatShadowPass()) return;
        if (effect.mcc$putBack() && mcc$holds(effect)) return;
        synchronized (queue) {
            queue.add(effect);
        }
    }

    /** 1.8.9's particle lists as handed out since the last update: every read of the field gave the same ones, so what a mod changed in one is seen in the next. */
    public Object mcc$layers;

    /** 1.8.9's view of the emitters. */
    @SuppressWarnings("unchecked")
    public List<ParticleEmitter> mcc$emitters() {
        return (List<ParticleEmitter>) particleEmitters;
    }

    private void mcc$updateEmitters() {
        if (particleEmitters.isEmpty()) return;
        List<ParticleEmitter> ended = new ArrayList<>();
        for (ParticleEmitter emitter : particleEmitters) {
            emitter.onUpdate();
            if (!emitter.isAlive()) ended.add(emitter);
        }
        particleEmitters.removeAll(ended);
    }

    public void updateEffects() {
        var it = particles.iterator();
        while (it.hasNext()) {
            Particle p = it.next();
            try {
                p.onUpdate();
            } catch (RuntimeException | LinkageError e) {
                org.slf4j.LoggerFactory.getLogger("LegacyConnector/Particles").debug("Legacy particle {} failed: {}", p.getClass().getName(), e.toString());
                p.setExpired();
            }
            if (!p.isAlive()) it.remove();
        }
        try {
            mcc$updateEmitters();
        } catch (RuntimeException | LinkageError e) {
            org.kylebeep.legacyconnector.v1_12_2.client.RenderErrors1122.report("running a particle emitter", e);
            particleEmitters.clear();
        }
        // what was spawned since the last tick is ticked from the next one on, as in both games
        synchronized (queue) {
            while (!queue.isEmpty()) {
                if (particles.size() >= MAX_PARTICLES) particles.removeFirst();
                particles.add(queue.removeFirst());
            }
        }
        mcc$layers = null;
    }

    public void clearEffects(World worldIn) {
        this.world = worldIn;
        particleEmitters.clear();
        particles.clear();
        mcc$layers = null;
        synchronized (queue) {
            queue.clear();
        }
    }

    /** Whether the particle is drawn or waits to be. */
    public boolean mcc$holds(Particle particle) {
        for (Particle p : particles) if (p == particle) return true;
        synchronized (queue) {
            for (Particle p : queue) if (p == particle) return true;
        }
        return false;
    }

    public List<Particle> mcc$particles() {
        return new ArrayList<>(particles);
    }

    public String getStatistics() {
        return String.valueOf(particles.size());
    }

    /** A vanilla particle by its 1.12 id ({@code EnumParticleTypes.getParticleID()}); returns null as the modern particle has no legacy object. */
    public Particle spawnEffectParticle(int particleId, double xCoord, double yCoord, double zCoord, double xSpeed, double ySpeed, double zSpeed, int... parameters) {
        IParticleFactory factory = particleTypes.get(particleId);
        if (factory != null) {
            Particle particle = factory.createParticle(particleId, world != null ? world : mcc$clientWorld(), xCoord, yCoord, zCoord, xSpeed, ySpeed, zSpeed, parameters);
            if (particle != null) {
                addEffect(particle);
                return particle;
            }
        }
        org.kylebeep.legacyconnector.v1_12_2.client.LegacyParticles1122.spawnVanilla(particleId, xCoord, yCoord, zCoord, xSpeed, ySpeed, zSpeed, parameters);
        return null;
    }

    public void addBlockDestroyEffects(BlockPos pos, IBlockState state) {
        var modern = org.kylebeep.legacyconnector.v1_12_2.bridge.StatesBridge1122.toModern(state);
        if (modern != null) net.minecraft.client.Minecraft.getInstance().particleEngine.destroy(new net.minecraft.core.BlockPos(pos.getX(), pos.getY(), pos.getZ()), modern);
    }

    public void addBlockHitEffects(BlockPos pos, EnumFacing side) {
        if (side != null) net.minecraft.client.Minecraft.getInstance().particleEngine.crack(new net.minecraft.core.BlockPos(pos.getX(), pos.getY(), pos.getZ()), side.mcc$modern());
    }

    // ------------------------------------------------------------------ particle factories (area R1)

    /** Factories mods registered by id (registerParticle); they take precedence over the vanilla particle of that id. */
    private final java.util.Map<Integer, IParticleFactory> particleTypes = new java.util.concurrent.ConcurrentHashMap<>();

    /** Forge: the block's own hit effects (IBlock addHitEffects) are the modern engine's; the crack particles of the side that was hit. */
    public void addBlockHitEffects(BlockPos pos, legacyconnector.v1_12_2.net.minecraft.util.math.RayTraceResult target) {
        if (pos != null && target != null) addBlockHitEffects(pos, target.sideHit);
    }

    /** 1.12's particle emitter (crits, enchanted hits): the modern tracking emitter, 16 particles around the entity over three ticks. */
    public void emitParticleAtEntity(legacyconnector.v1_12_2.net.minecraft.entity.Entity entityIn, legacyconnector.v1_12_2.net.minecraft.util.EnumParticleTypes particleTypes) {
        if (entityIn == null || particleTypes == null || entityIn.mcc$entity == null) return;
        var options = org.kylebeep.legacyconnector.v1_12_2.client.LegacyParticles1122.mcc$options(particleTypes.getParticleID());
        if (options != null) net.minecraft.client.Minecraft.getInstance().particleEngine.createTrackingEmitter(entityIn.mcc$entity, options);
    }

    /** The same for a number of ticks (a totem's particles). */
    public void emitParticleAtEntity(legacyconnector.v1_12_2.net.minecraft.entity.Entity entityIn, legacyconnector.v1_12_2.net.minecraft.util.EnumParticleTypes particleTypes,
            int lifetime) {
        if (entityIn == null || particleTypes == null || entityIn.mcc$entity == null) return;
        var options = org.kylebeep.legacyconnector.v1_12_2.client.LegacyParticles1122.mcc$options(particleTypes.getParticleID());
        if (options != null) net.minecraft.client.Minecraft.getInstance().particleEngine.createTrackingEmitter(entityIn.mcc$entity, options, lifetime);
    }

    /** The modern particle engine draws the particles with the world; a mod's own render pass has nothing to add. */
    public void renderParticles(legacyconnector.v1_12_2.net.minecraft.entity.Entity entityIn, float partialTick) {
    }

    /** Likewise for the light-emitting particles. */
    public void renderLitParticles(legacyconnector.v1_12_2.net.minecraft.entity.Entity entityIn, float partialTick) {
    }

    public void registerParticle(int id, IParticleFactory particleFactory) {
        if (particleFactory != null) particleTypes.put(id, particleFactory);
    }

    private static World mcc$clientWorld() {
        var level = net.minecraft.client.Minecraft.getInstance().level;
        return level == null ? null : org.kylebeep.legacyconnector.v1_12_2.bridge.WorldBridge1122.wrap(level);
    }
}
