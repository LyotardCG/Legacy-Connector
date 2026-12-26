package legacyconnector.v1_7_10.codechicken.lib;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_7_10.codechicken.lib.lighting.LC;
import legacyconnector.v1_7_10.codechicken.lib.lighting.LightMatrix;
import legacyconnector.v1_7_10.codechicken.lib.lighting.LightModel;
import legacyconnector.v1_7_10.codechicken.lib.lighting.PlanarLightModel;
import legacyconnector.v1_7_10.codechicken.lib.render.BlockRenderer;
import legacyconnector.v1_7_10.codechicken.lib.render.CCModel;
import legacyconnector.v1_7_10.codechicken.lib.render.CCRenderState;
import legacyconnector.v1_7_10.codechicken.lib.render.ColourMultiplier;
import legacyconnector.v1_7_10.codechicken.lib.render.uv.UVTranslation;
import legacyconnector.v1_7_10.codechicken.lib.vec.Cuboid6;
import legacyconnector.v1_7_10.codechicken.lib.vec.Rotation;
import legacyconnector.v1_7_10.codechicken.lib.vec.Translation;
import legacyconnector.v1_7_10.codechicken.lib.vec.Vector3;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** CodeChickenLib's render pipeline: which operations run on a vertex, in which order, and what the models hold. */
class RenderPipelineTest {
    private static boolean same(Vector3 a, Vector3 b) {
        return a.copy().subtract(b).mag() < 1e-6;
    }

    @BeforeEach
    void reset() {
        CCRenderState.reset();
    }

    /** Runs the pipeline on one vertex without a Tessellator. */
    private static void vertex(CCRenderState.IVertexSource model, int i, CCRenderState.IVertexOperation... ops) {
        CCRenderState.setPipeline(model, 0, model.getVertices().length, ops);
        CCRenderState.vertexIndex = i;
        model.prepareVertex();
        CCRenderState.vert.set(model.getVertices()[i]);
        CCRenderState.runPipeline();
    }

    private static CCModel cube() {
        return CCModel.quadModel(24).generateBlock(0, Cuboid6.full);
    }

    @Test
    void transformationsOfBothKindsAreOperations() {
        CCModel m = cube();
        double u = m.verts[0].uv.u;
        vertex(m, 0, new Translation(10, 20, 30), new UVTranslation(0.5, 0));
        assertTrue(same(CCRenderState.vert.vec, m.verts[0].vec.copy().add(10, 20, 30)), CCRenderState.vert.vec.toString());
        assertEquals(u + 0.5, CCRenderState.vert.uv.u, 1e-9);
    }

    @Test
    void lightingAttributesAndColoursMultiply() {
        CCModel m = cube().computeNormals().setColour(0x80FF80FF);
        m.computeLighting(new LightModel().setAmbient(new Vector3(0.5, 0.5, 0.5)));
        vertex(m, 0, new ColourMultiplier(0xFFFFFF80));
        int c = CCRenderState.colour;
        assertEquals(0x40, c >>> 24, 2);
        assertEquals(0x80, c >> 16 & 0xFF, 2);
        assertEquals(0x40, c >> 8 & 0xFF, 2);
        assertEquals(0x80, c & 0xFF, 2);
    }

    @Test
    void aFaceWithoutNormalsTakesThemFromItsSide() {
        BlockRenderer.BlockFace face = new BlockRenderer.BlockFace().loadCuboidFace(Cuboid6.full, 3);
        List<Vector3> seen = new ArrayList<>();
        CCRenderState.IVertexOperation spy = new CCRenderState.IVertexOperation() {
            private final int id = CCRenderState.registerOperation();

            public boolean load() {
                CCRenderState.pipeline.addDependency(CCRenderState.normalAttrib);
                return true;
            }

            public void operate() {
                seen.add(CCRenderState.normal.copy());
            }

            public int operationID() {
                return id;
            }
        };
        vertex(face, 0, spy);
        assertEquals(1, seen.size());
        assertTrue(same(seen.get(0), Rotation.axes[3]));
    }

    @Test
    void theLastOfTwoOperationsOfOneKindCounts() {
        CCModel m = cube();
        vertex(m, 0, new Translation(1, 0, 0), new Translation(0, 5, 0));
        assertTrue(same(CCRenderState.vert.vec, m.verts[0].vec.copy().add(0, 5, 0)));
    }

    @Test
    void afterAResetNothingIsApplied() {
        CCRenderState.setPipeline(cube(), 0, 24, new Translation(1, 1, 1));
        CCRenderState.reset();
        CCRenderState.setModel(cube());
        CCRenderState.vertexIndex = 0;
        CCRenderState.vert.set(cube().verts[0]);
        CCRenderState.runPipeline();
        assertTrue(same(CCRenderState.vert.vec, cube().verts[0].vec));
    }

    @Test
    void lightCoordinatesFollowTheMovedVertex() {
        BlockRenderer.BlockFace face = new BlockRenderer.BlockFace().loadCuboidFace(Cuboid6.full, 1);
        CCRenderState.lightMatrix = new LightMatrix();
        CCRenderState.lightMatrix.pos.set(100, 60, -20);
        CCRenderState.IVertexOperation wantsLight = new CCRenderState.IVertexOperation() {
            private final int id = CCRenderState.registerOperation();

            public boolean load() {
                CCRenderState.pipeline.addDependency(CCRenderState.lightCoordAttrib);
                return true;
            }

            public void operate() {
            }

            public int operationID() {
                return id;
            }
        };
        vertex(face, 0, wantsLight, new Translation(100, 60, -20));
        LC expected = new LC().compute(face.verts[0].vec, 1);
        assertEquals(expected.side, CCRenderState.lc.side);
        assertArrayEquals(new float[] {expected.fa, expected.fb, expected.fc, expected.fd},
                new float[] {CCRenderState.lc.fa, CCRenderState.lc.fb, CCRenderState.lc.fc, CCRenderState.lc.fd}, 1e-5F);
    }

    @Test
    void facesPointOutwards() {
        CCModel m = cube().computeNormals();
        for (int i = 0; i < 24; i++) assertEquals(i / 4, CCModel.findSide(m.normals()[i]), "vertex " + i);
        m = CCModel.quadModel(24).generateBox(0, -8, 0, -8, 16, 16, 16, 0, 0, 64, 32, 16).computeNormals();
        for (int i = 0; i < 24; i++) assertEquals(i / 4, CCModel.findSide(m.normals()[i]), "box vertex " + i);
        assertNull(cube().normals());
    }

    @Test
    void sidedCopiesFaceTheirSide() {
        CCModel[] models = new CCModel[6];
        models[0] = CCModel.quadModel(4);
        CCModel.face(models[0].verts, 0, new Cuboid6(0.25, 0, 0.25, 0.75, 0.125, 0.75), 0);
        models[0].computeNormals();
        CCModel.generateSidedModels(models, 0, new Vector3(0.5, 0.5, 0.5));
        for (int s = 0; s < 6; s++) {
            assertEquals(s, CCModel.findSide(models[s].normals()[0]));
            assertEquals(s % 2, models[s].verts[0].vec.getSide(s), 1e-9, "side " + s);
        }
    }

    @Test
    void theBackOfAFaceLooksTheOtherWay() {
        CCModel front = CCModel.quadModel(4);
        CCModel.face(front.verts, 0, Cuboid6.full, 2);
        front.computeNormals();
        CCModel both = front.twoFacedCopy();
        assertEquals(8, both.verts.length);
        assertEquals(3, CCModel.findSide(both.normals()[4]));
        assertEquals(3, CCModel.findSide(both.computeNormals().normals()[4]));
        assertEquals(12, CCModel.combine(List.of(front, both)).verts.length);
    }

    @Test
    void objGroupsBecomeModels() throws Exception {
        String obj = "v 0 0 0\nv 0 1 0\nv 1 1 0\nv 1 0 0\nvt 0 0\nvn 0 0 2\n# c\nf 1/1/1 2/1/1 3/1/1 4/1/1\ng a part\nf 1 2 3\n";
        var tri = CCModel.parseObjModels(new ByteArrayInputStream(obj.getBytes(StandardCharsets.UTF_8)), 4, null);
        assertEquals(6, tri.get("unnamed").verts.length);
        assertEquals(1, tri.get("unnamed").normals()[0].z, 1e-9);
        assertEquals(1, tri.get("unnamed").verts[0].uv.v, 1e-9);
        assertNull(tri.get("a part").normals());
        assertEquals(4, CCModel.parseObjModels(new ByteArrayInputStream(obj.getBytes(StandardCharsets.UTF_8)), 7, null).get("a part").verts.length);
    }

    @Test
    void lightOfDarkNeighboursIsTheBlocksOwn() {
        assertEquals(0xF00000, LightMatrix.interpBrightness(0, 0, 0xF00000, 0xF00000));
        assertEquals(0.75F, LightMatrix.interpAO(1, 1, 1, 0));
        assertEquals(6, PlanarLightModel.standardLightModel.colours.length);
    }
}
