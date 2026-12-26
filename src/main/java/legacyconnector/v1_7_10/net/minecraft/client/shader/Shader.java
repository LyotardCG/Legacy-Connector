package legacyconnector.v1_7_10.net.minecraft.client.shader;

import net.minecraft.client.renderer.PostPass;

/** 1.7.10 pass of a post-processing chain (a modern {@link PostPass}): its program and its in and out framebuffers. */
public class Shader {
    private final ShaderManager manager;
    public final Framebuffer framebufferIn;
    public final Framebuffer framebufferOut;
    private final PostPass mcc$pass;

    /** A pass of the named program (a post-processing shader of the game's resource manager) from one framebuffer into another. */
    public Shader(legacyconnector.v1_7_10.net.minecraft.client.resources.IResourceManager resourceManager, String programName, Framebuffer in, Framebuffer out)
            throws java.io.IOException {
        this(programName, in, out, false);
    }

    /** A pass of a legacy group: the chain runs it through {@link #loadShader}, which a mod's pass overrides to set its uniforms. */
    @net.minecraftforge.api.distmarker.OnlyIn(net.minecraftforge.api.distmarker.Dist.CLIENT)
    private final class Pass extends PostPass {
        Pass(String program, Framebuffer in, Framebuffer out, boolean linear) throws java.io.IOException {
            super(net.minecraft.client.Minecraft.getInstance().getResourceManager(), program, in.mcc$target(), out.mcc$target(), linear);
        }

        @Override
        public void process(float time) {
            Shader.this.loadShader(time);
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

    /** Draws the pass; the argument is the chain's clock in seconds. */
    public void loadShader(float time) {
        ((Pass) mcc$pass).draw(time);
    }
}
