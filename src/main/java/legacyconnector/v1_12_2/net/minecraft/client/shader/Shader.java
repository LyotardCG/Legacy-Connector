package legacyconnector.v1_12_2.net.minecraft.client.shader;

import net.minecraft.client.renderer.PostPass;

/** 1.12.2 pass of a post-processing chain (a modern {@link PostPass}): its program and its in and out framebuffers. */
public class Shader {
    private final ShaderManager manager;
    public final Framebuffer framebufferIn;
    public final Framebuffer framebufferOut;
    private final PostPass mcc$pass;

    Shader(PostPass pass) {
        this.mcc$pass = pass;
        this.manager = new ShaderManager(pass.getEffect());
        this.framebufferIn = Framebuffer.mcc$wrap(pass.inTarget);
        this.framebufferOut = Framebuffer.mcc$wrap(pass.outTarget);
    }

    /** A pass of the named program (a post-processing shader of the game's resource manager) from one framebuffer into another. */
    public Shader(legacyconnector.v1_12_2.net.minecraft.client.resources.IResourceManager resourceManager, String programName, Framebuffer in, Framebuffer out)
            throws java.io.IOException {
        this(programName, in, out, false);
    }

    /** A pass of a legacy group: the chain runs it through {@link #render}, which a mod's pass overrides to set its uniforms. */
    @net.minecraftforge.api.distmarker.OnlyIn(net.minecraftforge.api.distmarker.Dist.CLIENT)
    private final class Pass extends PostPass {
        Pass(String program, Framebuffer in, Framebuffer out, boolean linear) throws java.io.IOException {
            super(net.minecraft.client.Minecraft.getInstance().getResourceManager(), program, in.mcc$target(), out.mcc$target(), linear);
        }

        @Override
        public void process(float time) {
            Shader.this.render(time);
        }

        void draw(float time) {
            super.process(time);
        }
    }

    Shader(String program, Framebuffer in, Framebuffer out, boolean linear) throws java.io.IOException {
        // through Object: the verifier would load both client classes to check the assignment (a dedicated server refuses that)
        this.mcc$pass = (PostPass) (Object) new Pass(program, in, out, linear);
        this.manager = new ShaderManager(mcc$pass.getEffect());
        this.framebufferIn = in;
        this.framebufferOut = out;
    }

    PostPass mcc$pass() {
        return mcc$pass;
    }

    /** The projection the pass is drawn with (the uniform ProjMat). */
    public void setProjectionMatrix(legacyconnector.v1_12_2.org.lwjgl.util.vector.Matrix4f projectionMatrixIn) {
        var m = projectionMatrixIn;
        mcc$pass.setOrthoMatrix(new org.joml.Matrix4f(m.m00, m.m01, m.m02, m.m03, m.m10, m.m11, m.m12, m.m13, m.m20, m.m21, m.m22, m.m23, m.m30, m.m31,
                m.m32, m.m33));
    }

    /** One more texture for the pass: a framebuffer (its colours) or a texture id. */
    public void addAuxFramebuffer(String name, Object texture, int width, int height) {
        if (texture instanceof Framebuffer fb) mcc$pass.addAuxAsset(name, () -> fb.mcc$target() == null ? fb.framebufferTexture : fb.mcc$target().getColorTextureId(), width, height);
        else if (texture instanceof Integer id) mcc$pass.addAuxAsset(name, () -> id, width, height);
    }

    public ShaderManager getShaderManager() {
        return manager;
    }

    public void deleteShader() {
        mcc$pass.close();
    }

    public void render(float partialTicks) {
        if (mcc$pass instanceof Pass own) own.draw(partialTicks);
        else mcc$pass.process(partialTicks);
    }
}
