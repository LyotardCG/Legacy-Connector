package org.kylepitcock.legacyconnector.core.glsl;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormatElement;
import java.nio.ByteBuffer;
import java.util.function.Predicate;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * The game's lights as legacy code recoloured or moved them ({@link GameLights}), for a lit legacy draw that a core shader draws instead of a
 * fixed-function program (under a shader pack, whose programs replace the core shaders, or with the programs switched off). A core shader, and a
 * pack's program in its place, lights with the game's lights or its own, never with GL's light state; the change a mod made reaches it through the
 * vertex colour: each vertex's colour is scaled by GL's lighting with the mod's lights over GL's lighting with the game's (1 when nothing changed),
 * per channel, by the vertex's normal. The pack still lights the draw its own way; the tint (IE's orange {@code GL_LIGHT1} layer, say) shows on top.
 * Armed by a legacy render state from its setup to its clear, with a test of whether the draw's format is drawn by a core shader. Render thread only.
 */
public final class LightTint {
    private LightTint() {}

    private static Predicate<VertexFormat> armed;

    public static void arm(Predicate<VertexFormat> coreShaderDraws) {
        armed = coreShaderDraws;
    }

    public static void disarm(Predicate<VertexFormat> coreShaderDraws) {
        if (armed == coreShaderDraws) armed = null;
    }

    /** The draw's mesh, its colours tinted when the armed state is lit, a core shader draws it and the lights differ from the game's. */
    public static MeshData prepare(MeshData mesh) {
        Predicate<VertexFormat> test = armed;
        if (test == null || mesh == null || GameLights.isDefault()) return mesh;
        if (test.test(mesh.drawState().format())) apply(mesh);
        return mesh;
    }

    /** Tints {@code mesh}'s vertex colours by the lights a mod changed (nothing when they are the game's, or the format has no colour or normal). */
    public static void apply(MeshData mesh) {
        if (mesh == null || GameLights.isDefault()) return;
        VertexFormat format = mesh.drawState().format();
        if (!format.contains(VertexFormatElement.COLOR) || !format.contains(VertexFormatElement.NORMAL)) return;
        Vector3f[] game = RenderSystem.shaderLightDirections;
        if (game == null || game[0] == null || game[1] == null) return;
        Matrix4f modelView = RenderSystem.getModelViewMatrix();
        GameLights.State s = GameLights.current();
        Vector3f d0 = s.direction(0, modelView), d1 = s.direction(1, modelView);
        scale(mesh.vertexBuffer(), mesh.drawState().vertexCount(), format.getVertexSize(), format.getOffset(VertexFormatElement.COLOR),
                format.getOffset(VertexFormatElement.NORMAL), game[0], game[1], d0 == null ? game[0] : d0, d1 == null ? game[1] : d1, s);
    }

    static void scale(ByteBuffer buf, int count, int stride, int color, int normal, Vector3f g0, Vector3f g1, Vector3f l0, Vector3f l1,
            GameLights.State s) {
        float[] f = new float[3];
        for (int v = 0; v < count; v++) {
            int base = v * stride;
            float nx = buf.get(base + normal) / 127.0F, ny = buf.get(base + normal + 1) / 127.0F, nz = buf.get(base + normal + 2) / 127.0F;
            factor(nx, ny, nz, g0, g1, l0, l1, s, f);
            for (int c = 0; c < 3; c++) {
                int i = base + color + c;
                buf.put(i, (byte) Math.min(255, Math.round((buf.get(i) & 0xFF) * f[c])));
            }
        }
    }

    /**
     * GL's lit colour factor per channel with the mod's lights {@code l0}/{@code l1} and {@code s}'s colours, over the game's
     * ({@code minecraft_mix_light}: 0.4 ambient, 0.6 per light at {@code g0}/{@code g1}), both capped at 1 as GL clamps the lit colour.
     */
    static void factor(float nx, float ny, float nz, Vector3f g0, Vector3f g1, Vector3f l0, Vector3f l1, GameLights.State s, float[] out) {
        float game = Math.min(1.0F, GameLights.MODEL_AMBIENT + GameLights.DIFFUSE * (lambert(g0, nx, ny, nz) + lambert(g1, nx, ny, nz)));
        float a0 = lambert(l0, nx, ny, nz), a1 = lambert(l1, nx, ny, nz);
        float[] amb = s.ambientSum(), d0 = s.diffuse(0), d1 = s.diffuse(1);
        for (int c = 0; c < 3; c++) out[c] = Math.min(1.0F, amb[c] + d0[c] * a0 + d1[c] * a1) / game;
    }

    private static float lambert(Vector3f l, float nx, float ny, float nz) {
        return Math.max(0.0F, l.x * nx + l.y * ny + l.z * nz);
    }
}
