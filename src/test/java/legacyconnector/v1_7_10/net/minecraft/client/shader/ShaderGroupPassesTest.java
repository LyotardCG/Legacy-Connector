package legacyconnector.v1_7_10.net.minecraft.client.shader;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.client.renderer.PostPass;
import org.junit.jupiter.api.Test;

/** #659's gap in the shim: a group's own {@code addShader} makes the passes while the chain reads its file, and a pass's own loadShader runs them. */
class ShaderGroupPassesTest {
    // objects without their constructors, which need OpenGL
    private static <T> T bare(Class<T> type) throws Exception {
        Field f = sun.misc.Unsafe.class.getDeclaredField("theUnsafe");
        f.setAccessible(true);
        return type.cast(((sun.misc.Unsafe) f.get(null)).allocateInstance(type));
    }

    private static void set(Class<?> owner, Object target, String name, Object value) throws Exception {
        Field f = owner.getDeclaredField(name);
        f.setAccessible(true);
        f.set(target, value);
    }

    private static Class<?> nested(Class<?> owner, String name) throws Exception {
        return Class.forName(owner.getName() + "$" + name);
    }

    static class OwnGroup extends ShaderGroup {
        String asked;
        Shader mine;

        OwnGroup() {
            super(null, null, null, null);
        }

        @Override
        public Shader addShader(String program, Framebuffer in, Framebuffer out) {
            asked = program;
            listShaders.add(mine);
            return mine;
        }
    }

    static class OwnShader extends Shader {
        float time;

        OwnShader() throws java.io.IOException {
            super(null, null, null, null);
        }

        @Override
        public void loadShader(float t) {
            time = t;
        }
    }

    @Test
    void theModsPassIsMadeAndRun() throws Exception {
        OwnShader shader = bare(OwnShader.class);
        PostPass pass = (PostPass) bare(nested(Shader.class, "Pass"));
        set(pass.getClass(), pass, "this$0", shader);
        set(Shader.class, shader, "mcc$pass", pass);
        OwnGroup group = bare(OwnGroup.class);
        set(ShaderGroup.class, group, "listShaders", new ArrayList<>());
        group.mine = shader;
        PostChain chain = (PostChain) bare(nested(ShaderGroup.class, "Chain"));
        set(chain.getClass(), chain, "this$0", group);
        List<PostPass> passes = new ArrayList<>();
        set(PostChain.class, chain, "passes", passes);

        assertSame(pass, chain.addPass("mod:own", null, null, false));
        assertEquals("mod:own", group.asked);
        assertEquals(List.of(pass), passes);
        passes.get(0).process(0.25F);
        assertEquals(0.25F, shader.time);
    }
}
