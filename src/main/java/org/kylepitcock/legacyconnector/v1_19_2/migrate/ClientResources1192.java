package org.kylepitcock.legacyconnector.v1_19_2.migrate;

import com.mojang.datafixers.util.Pair;
import net.minecraft.client.resources.metadata.animation.AnimationMetadataSection;
import net.minecraft.client.resources.metadata.animation.FrameSize;

/**
 * Client resource API that Minecraft kept from 1.16 through 1.19.2 and 1.19.3 reshaped ({@code forward/1.19.2/mc-calls.tsv}, stage C). Each helper
 * answers what the 1.19.2 member answered, on the 1.21.1 classes.
 */
public final class ClientResources1192 {
    private ClientResources1192() {}

    /** {@code AnimationMetadataSection.getFrameSize(width, height)}: the frame size as a (width, height) pair (1.19.3: the {@code FrameSize} record). */
    public static Pair<Integer, Integer> frameSize(AnimationMetadataSection section, int width, int height) {
        FrameSize size = section.calculateFrameSize(width, height);
        return Pair.of(size.width(), size.height());
    }
}
