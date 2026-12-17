package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Supplier;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;

/**
 * Render types a 1.16 mod builds itself. 1.16 drew them with the fixed-function pipeline: a {@code CompositeState} had no shader, the draw mode was a
 * GL constant, and alpha test, shade model, diffuse lighting and fog were state shards. 1.17 draws everything with a shader and dropped those shards.
 * <ul>
 *   <li>Every {@code CompositeState} a 1.16 mod builds ({@link #composite}) gets a shader shard whose shader is chosen once the state meets its vertex
 *       format in {@link #create}: the core shader 1.17's own code uses with that format (entity and block formats: the translucent entity and block
 *       shaders, which also cut out transparent pixels).</li>
 *   <li>The draw mode is converted to {@code VertexFormat.Mode} ({@link #create}, {@link #modeOf} for {@code new RenderType(...)}); {@link #glMode}
 *       answers 1.16's {@code mode()}.</li>
 *   <li>The four removed shards stand in as shards that do nothing ({@code AlphaStateShard1165}, ...); setting them on a builder is ignored.</li>
 * </ul>
 */
public final class RenderTypes1165 {
    private RenderTypes1165() {}

    /** The shader of a legacy state, filled in when the state meets its format. */
    static final class Holder {
        volatile Supplier<ShaderInstance> shader;
    }

    static final class LegacyShader extends RenderStateShard.ShaderStateShard {
        final Holder holder;

        LegacyShader(Holder holder) {
            super(() -> {
                Supplier<ShaderInstance> s = holder.shader;
                return s != null ? s.get() : GameRenderer.getPositionTexColorShader();
            });
            this.holder = holder;
        }
    }

    private static final Map<RenderType.CompositeState, Holder> SHADERS = Collections.synchronizedMap(new WeakHashMap<>());

    public static RenderType.CompositeState composite(RenderType.CompositeState.CompositeStateBuilder builder, boolean outline) {
        Holder holder = new Holder();
        RenderType.CompositeState state = builder.setShaderState(new LegacyShader(holder)).createCompositeState(outline);
        SHADERS.put(state, holder);
        return state;
    }

    public static RenderType.CompositeState composite(RenderType.CompositeState.CompositeStateBuilder builder, RenderType.OutlineProperty outline) {
        Holder holder = new Holder();
        RenderType.CompositeState state = builder.setShaderState(new LegacyShader(holder)).createCompositeState(outline);
        SHADERS.put(state, holder);
        return state;
    }

    public static RenderType create(String name, VertexFormat format, int glMode, int bufferSize, RenderType.CompositeState state) {
        bind(state, format);
        return RenderType.create(name, format, modeOf(glMode, format), bufferSize, state);
    }

    public static RenderType create(String name, VertexFormat format, int glMode, int bufferSize, boolean crumbling, boolean sort,
            RenderType.CompositeState state) {
        bind(state, format);
        return RenderType.create(name, format, modeOf(glMode, format), bufferSize, crumbling, sort, state);
    }

    // (typed RenderType: 1.21.1's CompositeRenderType is package-private; the rows name this return type, so no cast is inserted)

    private static void bind(RenderType.CompositeState state, VertexFormat format) {
        Holder holder = SHADERS.get(state);
        if (holder != null && holder.shader == null) holder.shader = shaderFor(format);
    }

    static Supplier<ShaderInstance> shaderFor(VertexFormat format) {
        if (format == DefaultVertexFormat.NEW_ENTITY) return GameRenderer::getRendertypeEntityTranslucentShader;
        if (format == DefaultVertexFormat.BLOCK) return GameRenderer::getRendertypeTranslucentShader;
        if (format == DefaultVertexFormat.PARTICLE) return GameRenderer::getParticleShader;
        Supplier<ShaderInstance> core = Render1165.shaderFor(format);
        return core != null ? core : GameRenderer::getPositionTexColorShader;
    }

    /** 1.16's GL draw mode as 1.17's mode (old arguments: the mode, the format). */
    public static VertexFormat.Mode modeOf(int glMode, VertexFormat format) {
        return Render1165.mode(glMode, format);
    }

    /** 1.16 {@code RenderType.mode()}: the GL constant. */
    public static int glMode(RenderType type) {
        return switch (type.mode()) {
            case LINES, DEBUG_LINES -> 1;
            case LINE_STRIP, DEBUG_LINE_STRIP -> 3;
            case TRIANGLES -> 4;
            case TRIANGLE_STRIP -> 5;
            case TRIANGLE_FAN -> 6;
            case QUADS -> 7;
        };
    }

    /** Setting one of the removed shards on a builder: nothing to set. */
    public static RenderType.CompositeState.CompositeStateBuilder ignore(RenderType.CompositeState.CompositeStateBuilder builder, Object shard) {
        return builder;
    }

    // the removed shards' constants
    private static final AlphaStateShard1165 NO_ALPHA = new AlphaStateShard1165(0.0F);
    private static final AlphaStateShard1165 DEFAULT_ALPHA = new AlphaStateShard1165(0.003921569F);
    private static final AlphaStateShard1165 MIDWAY_ALPHA = new AlphaStateShard1165(0.5F);
    private static final ShadeModelStateShard1165 FLAT_SHADE = new ShadeModelStateShard1165(false);
    private static final ShadeModelStateShard1165 SMOOTH_SHADE = new ShadeModelStateShard1165(true);
    private static final DiffuseLightingStateShard1165 DIFFUSE_LIGHTING = new DiffuseLightingStateShard1165(true);
    private static final DiffuseLightingStateShard1165 NO_DIFFUSE_LIGHTING = new DiffuseLightingStateShard1165(false);
    private static final FogStateShard1165 NO_FOG = new FogStateShard1165("no_fog", () -> {}, () -> {});
    private static final FogStateShard1165 FOG = new FogStateShard1165("fog", () -> {}, () -> {});
    private static final FogStateShard1165 BLACK_FOG = new FogStateShard1165("black_fog", () -> {}, () -> {});

    public static AlphaStateShard1165 noAlpha() { return NO_ALPHA; }
    public static AlphaStateShard1165 defaultAlpha() { return DEFAULT_ALPHA; }
    public static AlphaStateShard1165 midwayAlpha() { return MIDWAY_ALPHA; }
    public static ShadeModelStateShard1165 flatShade() { return FLAT_SHADE; }
    public static ShadeModelStateShard1165 smoothShade() { return SMOOTH_SHADE; }
    public static DiffuseLightingStateShard1165 diffuseLighting() { return DIFFUSE_LIGHTING; }
    public static DiffuseLightingStateShard1165 noDiffuseLighting() { return NO_DIFFUSE_LIGHTING; }
    public static FogStateShard1165 noFog() { return NO_FOG; }
    public static FogStateShard1165 fog() { return FOG; }
    public static FogStateShard1165 blackFog() { return BLACK_FOG; }
}
