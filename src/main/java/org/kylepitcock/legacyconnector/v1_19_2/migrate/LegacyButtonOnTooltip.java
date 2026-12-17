package org.kylepitcock.legacyconnector.v1_19_2.migrate;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.function.Consumer;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;

/**
 * Minecraft 1.19.2's {@code Button.OnTooltip} (removed in 1.19.3, when widgets got {@code Tooltip} objects): the class row of the 1.19.2 stage renames
 * {@code Button$OnTooltip} to this interface, so mods' lambdas and implementations keep linking; {@link LegacyButton1192} calls it while hovered, as
 * the 1.19.2 button did from {@code renderButton}.
 */
@FunctionalInterface
public interface LegacyButtonOnTooltip {
    /** {@code Button.NO_TOOLTIP}. */
    LegacyButtonOnTooltip NO_TOOLTIP = (button, poseStack, mouseX, mouseY) -> {};

    void onTooltip(Button button, PoseStack poseStack, int mouseX, int mouseY);

    default void narrateTooltip(Consumer<Component> consumer) {}
}
