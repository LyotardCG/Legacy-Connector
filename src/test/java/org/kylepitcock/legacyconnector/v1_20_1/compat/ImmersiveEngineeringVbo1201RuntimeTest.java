package org.kylepitcock.legacyconnector.v1_20_1.compat;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import org.junit.jupiter.api.Test;

/** The methods loader compat ImmersiveEngineeringIrisShadow1165 calls by name and descriptor: a rename here crashes the first frame with IE. */
class ImmersiveEngineeringVbo1201RuntimeTest {
    @Test
    void theMethodsThePassCallsExist() throws Exception {
        Class<?> c = ImmersiveEngineeringVbo1201Runtime.class;
        Method draw = c.getMethod("drawWithShader", com.mojang.blaze3d.vertex.VertexBuffer.class, org.joml.Matrix4f.class, org.joml.Matrix4f.class,
                net.minecraft.client.renderer.ShaderInstance.class);
        Method enter = c.getMethod("enter", net.neoforged.neoforge.client.event.RenderLevelStageEvent.class);
        Method leave = c.getMethod("leave");
        for (Method m : new Method[] {draw, enter, leave}) {
            assertTrue(Modifier.isStatic(m.getModifiers()) && m.getReturnType() == void.class, m.toString());
        }
    }
}
