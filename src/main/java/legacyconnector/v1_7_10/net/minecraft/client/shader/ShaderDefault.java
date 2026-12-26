package legacyconnector.v1_7_10.net.minecraft.client.shader;

/** 1.7.10's stand-in uniform (what getShaderUniformOrDefault returned for a missing name): takes values and ignores them. */
public class ShaderDefault extends ShaderUniform {
    public ShaderDefault() {
        super("dummy", 4, 1, null);
    }
}
