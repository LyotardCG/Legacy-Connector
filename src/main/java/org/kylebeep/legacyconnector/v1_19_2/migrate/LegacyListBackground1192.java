package org.kylebeep.legacyconnector.v1_19_2.migrate;

import com.mojang.blaze3d.vertex.PoseStack;

/** A list with its own {@code renderBackground(pose)} (1.16 to 1.19.4): the first thing the list's render called, before the list's own background. */
public interface LegacyListBackground1192 {
    void renderBackground(PoseStack pose);
}
