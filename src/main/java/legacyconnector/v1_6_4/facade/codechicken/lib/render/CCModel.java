package legacyconnector.v1_6_4.facade.codechicken.lib.render;

import legacyconnector.v1_6_4.codechicken.lib.render.ColourModifier;
import legacyconnector.v1_6_4.codechicken.lib.render.IUVTransformation;
import legacyconnector.v1_6_4.codechicken.lib.render.IVertexModifier;
import legacyconnector.v1_6_4.codechicken.lib.render.UVTranslation;
import legacyconnector.v1_7_10.codechicken.lib.lighting.LightModel;
import legacyconnector.v1_7_10.codechicken.lib.render.Vertex5;
import legacyconnector.v1_7_10.codechicken.lib.render.uv.UV;
import legacyconnector.v1_7_10.codechicken.lib.vec.Transformation;
import legacyconnector.v1_7_10.codechicken.lib.vec.Translation;
import legacyconnector.v1_7_10.codechicken.lib.vec.Vector3;
import legacyconnector.v1_7_10.net.minecraft.client.renderer.Tessellator;

/**
 * Facade of the 1.7.10 shim's {@code CCModel} for 1.6.4 mods: drawing without the pipeline 1.7.10's library has, each vertex moved, given its texture
 * coordinate and handed to the modifier. See {@code Hierarchy.facadeOf}. Never instantiated.
 */
public final class CCModel {
    private CCModel() {}

    public static Vector3[] mcc$get$normals(legacyconnector.v1_7_10.codechicken.lib.render.CCModel self) {
        return self.normals();
    }

    public static void mcc$set$normals(legacyconnector.v1_7_10.codechicken.lib.render.CCModel self, Vector3[] normals) {
        System.arraycopy(normals, 0, self.getOrAllocate(legacyconnector.v1_7_10.codechicken.lib.render.CCRenderState.normalAttrib), 0, normals.length);
    }

    /** 0xRRGGBBAA for each vertex, or null. */
    public static int[] mcc$get$colours(legacyconnector.v1_7_10.codechicken.lib.render.CCModel self) {
        return self.getAttributes(legacyconnector.v1_7_10.codechicken.lib.render.CCRenderState.colourAttrib);
    }

    public static void mcc$set$colours(legacyconnector.v1_7_10.codechicken.lib.render.CCModel self, int[] colours) {
        System.arraycopy(colours, 0, self.getOrAllocate(legacyconnector.v1_7_10.codechicken.lib.render.CCRenderState.colourAttrib), 0, colours.length);
    }

    public static legacyconnector.v1_7_10.codechicken.lib.render.CCModel apply(legacyconnector.v1_7_10.codechicken.lib.render.CCModel self, IUVTransformation t) {
        for (Vertex5 v : self.verts) t.transform(v.uv);
        return self;
    }

    public static void render(legacyconnector.v1_7_10.codechicken.lib.render.CCModel self) {
        render(self, 0, self.verts.length, null, null, null);
    }

    public static void mcc$legacy$render(legacyconnector.v1_7_10.codechicken.lib.render.CCModel self, double x, double y, double z, double u, double v) {
        render(self, new Translation(x, y, z), new UVTranslation(u, v));
    }

    public static void render(legacyconnector.v1_7_10.codechicken.lib.render.CCModel self, double x, double y, double z, IUVTransformation u) {
        render(self, new Translation(x, y, z), u);
    }

    public static void mcc$legacy$render(legacyconnector.v1_7_10.codechicken.lib.render.CCModel self, Transformation t, double u, double v) {
        render(self, t, new UVTranslation(u, v));
    }

    public static void render(legacyconnector.v1_7_10.codechicken.lib.render.CCModel self, Transformation t, IUVTransformation u) {
        render(self, t, u, ColourModifier.instance);
    }

    public static void render(legacyconnector.v1_7_10.codechicken.lib.render.CCModel self, Transformation t, IUVTransformation u, IVertexModifier m) {
        render(self, 0, self.verts.length, t, u, m);
    }

    public static void render(legacyconnector.v1_7_10.codechicken.lib.render.CCModel self, int start, int length, Transformation t, IUVTransformation u, IVertexModifier m) {
        Vector3[] normals = self.normals();
        for (int i = start; i < start + length; i++) vertex(self, self.verts[i], normals == null ? null : normals[i], t, u, m, i);
    }

    /** Adds one vertex to the Tessellator; the vertex itself stays as it is. */
    static void vertex(legacyconnector.v1_7_10.codechicken.lib.render.CCModel model, Vertex5 vert, Vector3 normal, Transformation t, IUVTransformation u, IVertexModifier m, int i) {
        Tessellator tess = Tessellator.mcc$get$instance();
        Vector3 vec = vert.vec.copy();
        UV uv = vert.uv.copy();
        // the verifier lets any object pass as an interface: the library's light model was a modifier in 1.6.4, here it is not
        LightModel light = (Object) m instanceof LightModel l ? l : null;
        if (normal != null && (CCRenderState.useNormals() || light != null || m != null && m.needsNormals())) {
            normal = normal.copy();
            if (t != null) t.applyN(normal);
            if (CCRenderState.useNormals()) tess.setNormal((float) normal.x, (float) normal.y, (float) normal.z);
        }
        if (t != null) t.apply(vec);
        if (u != null) u.transform(uv);
        if (light != null) {
            int[] colours = model == null ? null : mcc$get$colours(model);
            CCRenderState.mcc$legacy$setColour(light.apply(colours == null ? -1 : colours[i], normal == null ? new Vector3() : normal));
        } else if (m != null) {
            m.applyModifiers(model, tess, vec, uv, normal == null ? new Vector3() : normal, i);
        }
        tess.addVertexWithUV(vec.x, vec.y, vec.z, uv.u, uv.v);
    }
}
