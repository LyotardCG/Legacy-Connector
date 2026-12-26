package legacyconnector.v1_12_2.net.minecraft.client.shader;

/** 1.12.2 program linker. Modern effect instances compile and link themselves; a mod gets programs for its own shaders here. */
public class ShaderLinkHelper {
    private static ShaderLinkHelper staticShaderLinkHelper;

    public static void setNewStaticShaderLinkHelper() {
        staticShaderLinkHelper = new ShaderLinkHelper();
    }

    public static ShaderLinkHelper getStaticShaderLinkHelper() {
        if (staticShaderLinkHelper == null) setNewStaticShaderLinkHelper();
        return staticShaderLinkHelper;
    }

    public int createProgram() throws legacyconnector.v1_12_2.net.minecraft.client.util.JsonException {
        int program = org.kylebeep.legacyconnector.compat.jdk.GlCompat.glCreateProgram();
        if (program <= 0) {
            throw new legacyconnector.v1_12_2.net.minecraft.client.util.JsonException("Could not create shader program (returned program ID " + program + ")");
        }
        return program;
    }

    public void deleteShader(ShaderManager manager) {
        if (manager != null) manager.deleteShader();
    }
}
