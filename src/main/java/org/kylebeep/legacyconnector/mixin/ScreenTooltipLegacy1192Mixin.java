package org.kylebeep.legacyconnector.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.List;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import org.joml.Matrix4f;
import org.kylebeep.legacyconnector.v1_19_2.migrate.Tooltip1192;
import org.kylebeep.legacyconnector.v1_20_1.migrate.CompatBufferBuilder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/** Puts back the calls of 1.18.2/1.19.2 {@code Screen.renderTooltipInternal} that 1.20 dropped ({@link Tooltip1192}, E row of mixin-targets.tsv). */
@Mixin(value = Screen.class, priority = 100)
public abstract class ScreenTooltipLegacy1192Mixin implements Tooltip1192.Host {
    /** Handed to hooks in place of the shared builder the old method had begun; nothing in it is drawn. */
    @Unique
    private static CompatBufferBuilder legacyconnector$builder;

    @Override
    public void renderTooltipInternal(PoseStack pose, List<ClientTooltipComponent> components, int mouseX, int mouseY) {
        List<Tooltip1192.Rect> r = Tooltip1192.box;
        if (r != null) {
            if (legacyconnector$builder == null) legacyconnector$builder = new CompatBufferBuilder(256);
            CompatBufferBuilder b = legacyconnector$builder;
            Matrix4f m = pose.last().pose();
            // nine calls, not a loop: hooks name them by ordinal
            Tooltip1192.fillGradient(m, b, r.get(0).x1(), r.get(0).y1(), r.get(0).x2(), r.get(0).y2(), r.get(0).z(), r.get(0).from(), r.get(0).to());
            Tooltip1192.fillGradient(m, b, r.get(1).x1(), r.get(1).y1(), r.get(1).x2(), r.get(1).y2(), r.get(1).z(), r.get(1).from(), r.get(1).to());
            Tooltip1192.fillGradient(m, b, r.get(2).x1(), r.get(2).y1(), r.get(2).x2(), r.get(2).y2(), r.get(2).z(), r.get(2).from(), r.get(2).to());
            Tooltip1192.fillGradient(m, b, r.get(3).x1(), r.get(3).y1(), r.get(3).x2(), r.get(3).y2(), r.get(3).z(), r.get(3).from(), r.get(3).to());
            Tooltip1192.fillGradient(m, b, r.get(4).x1(), r.get(4).y1(), r.get(4).x2(), r.get(4).y2(), r.get(4).z(), r.get(4).from(), r.get(4).to());
            Tooltip1192.fillGradient(m, b, r.get(5).x1(), r.get(5).y1(), r.get(5).x2(), r.get(5).y2(), r.get(5).z(), r.get(5).from(), r.get(5).to());
            Tooltip1192.fillGradient(m, b, r.get(6).x1(), r.get(6).y1(), r.get(6).x2(), r.get(6).y2(), r.get(6).z(), r.get(6).from(), r.get(6).to());
            Tooltip1192.fillGradient(m, b, r.get(7).x1(), r.get(7).y1(), r.get(7).x2(), r.get(7).y2(), r.get(7).z(), r.get(7).from(), r.get(7).to());
            Tooltip1192.fillGradient(m, b, r.get(8).x1(), r.get(8).y1(), r.get(8).x2(), r.get(8).y2(), r.get(8).z(), r.get(8).from(), r.get(8).to());
            return;
        }
        ClientTooltipComponent component = Tooltip1192.component;
        if (component != null) component.renderImage(Tooltip1192.font, Tooltip1192.x, Tooltip1192.y, Tooltip1192.graphics);
    }
}
