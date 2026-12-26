package org.kylebeep.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.List;
import java.util.Map;
import legacyconnector.v1_20_1.ForgeApiTailClient1201;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** What 1.20.1 handed out and 1.21.1 answers null or leaves out: a mesh without vertices, and the camera's rotation after the level. */
class EmptyMeshAndLevelPose1201Test {
    @BeforeAll
    static void boot() throws ReflectiveOperationException {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        if (dist.get(null) == null) dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        if (net.neoforged.fml.loading.LoadingModList.get() == null) {
            net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        }
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    /** Another test of the same JVM may have named its own thread the render thread. */
    private static java.lang.reflect.Field renderThread() throws ReflectiveOperationException {
        var field = com.mojang.blaze3d.systems.RenderSystem.class.getDeclaredField("renderThread");
        field.setAccessible(true);
        return field;
    }

    private Object otherRenderThread;

    @BeforeEach
    void thisIsTheRenderThread() throws ReflectiveOperationException {
        otherRenderThread = renderThread().get(null);
        renderThread().set(null, Thread.currentThread());
    }

    @AfterEach
    void theOtherRenderThreadAgain() throws ReflectiveOperationException {
        renderThread().set(null, otherRenderThread);
    }

    @Test
    void aMeshWithoutVerticesCanBeRead() {
        CompatBufferBuilder builder = new CompatBufferBuilder(256);
        builder.begin(VertexFormat.Mode.LINES, DefaultVertexFormat.POSITION_COLOR);
        MeshData mesh = builder.end();
        assertNull(mesh);
        assertTrue(MixinTargetCompat.meshIsEmpty(mesh));
        assertEquals(0, MixinTargetCompat.meshVertexBuffer(mesh).remaining());
        assertEquals(0, MixinTargetCompat.meshIndexBuffer(mesh).remaining());
        MeshData.DrawState state = MixinTargetCompat.meshDrawState(mesh);
        assertEquals(0, state.vertexCount());
        assertSame(DefaultVertexFormat.POSITION_COLOR, state.format());
        assertSame(VertexFormat.Mode.LINES, state.mode());
        MixinTargetCompat.meshClose(mesh);
    }

    static class Uploads extends com.mojang.blaze3d.vertex.VertexBuffer {
        MeshData last;

        Uploads() {
            super(Usage.STATIC);
        }

        @Override
        public void upload(MeshData mesh) {
            last = mesh;
        }
    }

    /** 1.20.1 uploaded the empty mesh: the buffer drew nothing from then on, whatever it held before. */
    @Test
    void anEmptyMeshEmptiesTheVertexBuffer() throws Exception {
        var unsafe = sun.misc.Unsafe.class.getDeclaredField("theUnsafe");
        unsafe.setAccessible(true);
        Uploads buffer = (Uploads) ((sun.misc.Unsafe) unsafe.get(null)).allocateInstance(Uploads.class);
        MixinTargetCompat.uploadMesh(buffer, null);
        assertNull(buffer.last);
        assertEquals(0, buffer.indexCount);
        assertSame(VertexFormat.Mode.QUADS, buffer.mode, "drawing a buffer that never held anything asks for its mode");

        buffer.indexCount = 36;
        buffer.mode = VertexFormat.Mode.LINES;
        CompatBufferBuilder builder = new CompatBufferBuilder(256);
        builder.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION);
        for (int i = 0; i < 4; i++) {
            builder.vertex(i, 0, 0);
            builder.endVertex();
        }
        try (MeshData mesh = builder.end()) {
            MixinTargetCompat.uploadMesh(buffer, mesh);
            assertSame(mesh, buffer.last);
            assertEquals(36, buffer.indexCount);
        }
        MixinTargetCompat.uploadMesh(buffer, null);
        assertEquals(0, buffer.indexCount);
        assertSame(VertexFormat.Mode.LINES, buffer.mode);
    }

    @Test
    void theStageAfterTheLevelHasTheCamerasRotation() {
        // looking south: what is in front of the player (+Z) lies along -Z of the view
        Matrix4f view = new Matrix4f().rotationY((float) Math.PI);
        RenderLevelStageEvent event = event(RenderLevelStageEvent.Stage.AFTER_LEVEL, null, view);
        PoseStack pose = ForgeApiTailClient1201.levelStagePose(event);
        assertEquals(-5, pose.last().pose().transformPosition(new Vector3f(0, 0, 5)).z, 1.0E-4);
        // push and pop of one listener meet the same stack; the event's own is not changed for native mods
        assertSame(pose, ForgeApiTailClient1201.levelStagePose(event));
        assertEquals(new Matrix4f(), event.getPoseStack().last().pose());
        assertNotSame(pose, ForgeApiTailClient1201.levelStagePose(event(RenderLevelStageEvent.Stage.AFTER_LEVEL, null, view)));
    }

    /** The sky and the first block layers come before the level turns RenderSystem's model view; the entities, particles and weather after it. */
    @Test
    void aStageHasTheRotationExactlyOnce() {
        Matrix4f view = new Matrix4f().rotationX(0.4F).rotateY(2);
        Vector3f place = new Vector3f(3, -1, 7), seen = view.transformPosition(new Vector3f(place));
        var system = com.mojang.blaze3d.systems.RenderSystem.getModelViewStack();
        for (var stage : List.of(RenderLevelStageEvent.Stage.AFTER_SKY, RenderLevelStageEvent.Stage.AFTER_SOLID_BLOCKS, RenderLevelStageEvent.Stage.AFTER_CUTOUT_MIPPED_BLOCKS_BLOCKS,
                RenderLevelStageEvent.Stage.AFTER_CUTOUT_BLOCKS, RenderLevelStageEvent.Stage.AFTER_PARTICLES)) {
            for (boolean turned : new boolean[] {false, true}) {
                system.pushMatrix();
                if (turned) system.mul(view);
                com.mojang.blaze3d.systems.RenderSystem.applyModelViewMatrix();
                try {
                    RenderLevelStageEvent event = event(stage, null, view);
                    PoseStack pose = ForgeApiTailClient1201.levelStagePose(event);
                    assertEquals(turned, pose == event.getPoseStack());
                    Vector3f drawn = system.transformPosition(pose.last().pose().transformPosition(new Vector3f(place)));
                    assertTrue(drawn.distance(seen) < 1.0E-3, stage + " " + drawn);
                    // a listener that turns the model view itself does not change what the next one gets
                    system.rotateZ(1);
                    com.mojang.blaze3d.systems.RenderSystem.applyModelViewMatrix();
                    assertSame(pose, ForgeApiTailClient1201.levelStagePose(event));
                } finally {
                    system.popMatrix();
                    com.mojang.blaze3d.systems.RenderSystem.applyModelViewMatrix();
                }
            }
        }
    }

    @Test
    void aPoseAModFilledStays() {
        Matrix4f view = new Matrix4f().rotationY(1);
        PoseStack filled = new PoseStack();
        filled.mulPose(view);
        assertSame(filled, ForgeApiTailClient1201.levelStagePose(event(RenderLevelStageEvent.Stage.AFTER_LEVEL, filled, view)));
    }

    private static RenderLevelStageEvent event(RenderLevelStageEvent.Stage stage, PoseStack pose, Matrix4f view) {
        return new RenderLevelStageEvent(stage, null, pose, view, new Matrix4f(), 0, null, null, null);
    }
}
