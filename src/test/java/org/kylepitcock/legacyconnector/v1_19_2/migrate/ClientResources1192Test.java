package org.kylepitcock.legacyconnector.v1_19_2.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.mojang.datafixers.util.Pair;
import java.util.List;
import net.minecraft.client.resources.metadata.animation.AnimationMetadataSection;
import org.junit.jupiter.api.Test;

/** The 1.16-1.19.2 client resource members {@link ClientResources1192} answers, on the 1.21.1 classes. */
class ClientResources1192Test {
    @Test
    void frameSizeIsAPairAs1192ComputedIt() {
        AnimationMetadataSection free = new AnimationMetadataSection(List.of(), -1, -1, 1, false);
        assertEquals(Pair.of(16, 16), ClientResources1192.frameSize(free, 16, 64), "square frames of the smaller side");
        AnimationMetadataSection wide = new AnimationMetadataSection(List.of(), 32, -1, 1, false);
        assertEquals(Pair.of(32, 64), ClientResources1192.frameSize(wide, 16, 64));
        assertEquals(Pair.of(16, 64), ClientResources1192.frameSize(AnimationMetadataSection.EMPTY, 16, 64), "no metadata: the whole image");
    }
}
