package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import java.util.function.Supplier;
import net.minecraft.client.renderer.ShaderInstance;
import org.kylepitcock.legacyconnector.compat.IrisState;

/**
 * Which program a removed 1.17-1.20.1 core shader getter answers: the layer's own program, or a vanilla getter of the same vertex format. The
 * vanilla getter answers when the layer's program did not load and while an Iris shader pack replaces the core shaders: Iris (1.8,
 * {@code MixinShaderInstance.iris$shouldSkipThis} with unknown shaders not allowed, the default) skips every draw whose program it did not make
 * there, and answers its own program for vanilla's getters ({@code MixinGameRenderer.iris$override...}), as it did for these getters in 1.20.1.
 */
public final class LayerPrograms1201 {
    private LayerPrograms1201() {}

    public static ShaderInstance pick(ShaderInstance own, Supplier<ShaderInstance> vanilla) {
        return choose(own, IrisState.overridingShaders(), vanilla);
    }

    static ShaderInstance choose(ShaderInstance own, boolean packOverrides, Supplier<ShaderInstance> vanilla) {
        return own != null && !packOverrides ? own : vanilla.get();
    }
}
