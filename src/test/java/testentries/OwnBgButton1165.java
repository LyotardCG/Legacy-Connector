package testentries;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.List;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

/** A mod's button (outside the layer's packages) with 1.16's protected {@code renderBg} hook, as translated code keeps it. */
public class OwnBgButton1165 extends Button {
    public int backgrounds;
    public int lastMouseX;

    public OwnBgButton1165() {
        super(0, 0, 20, 20, Component.empty(), b -> {}, DEFAULT_NARRATION);
    }

    protected void renderBg(PoseStack pose, Minecraft minecraft, int mouseX, int mouseY) {
        backgrounds++;
        lastMouseX = mouseX;
    }

    /** A subclass that inherits the hook. */
    public static final class Plain extends OwnBgButton1165 {}

    /** A mod's own {@code TooltipAccessor}: 1.16's {@code getTooltip()} returning an Optional. */
    public static final class Tipped {
        public final List<FormattedCharSequence> lines = List.of(FormattedCharSequence.EMPTY);

        public Optional<List<FormattedCharSequence>> getTooltip() {
            return Optional.of(lines);
        }
    }
}
