package org.kylepitcock.legacyconnector.v1_16_5.client;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Modifier;
import net.neoforged.neoforge.client.event.RenderTooltipEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import org.junit.jupiter.api.Test;

/**
 * Forge 36's subevents extended their base event; a 1.16 jar's base is NeoForge's, so the layer's subevent stand-ins extend it too, and mod code
 * that hands a subevent to a method taking the base event verifies. The bases are abstract, which NeoForge's bus does not let anyone listen to.
 */
class SubEventSupers1165Test {
    @Test
    void theLayersSubeventsExtendTheBaseA116JarReads() {
        assertTrue(RenderTooltipEvent.class.isAssignableFrom(TooltipPostText1165.class));
        assertTrue(RenderTooltipEvent.class.isAssignableFrom(TooltipPostBackground1165.class));
        assertTrue(ViewportEvent.class.isAssignableFrom(FogDensity1165.class));
        assertTrue(ViewportEvent.class.isAssignableFrom(RenderFogEvent1165.class));
        assertTrue(Modifier.isAbstract(RenderTooltipEvent.class.getModifiers()) && Modifier.isAbstract(ViewportEvent.class.getModifiers()),
                "abstract bases: native listeners cannot see the layer's events");
    }

    @Test
    void modsPostThePostEventsWithForge36sConstructor() throws NoSuchMethodException {
        // a mod drawing its own tooltip posts new PostBackground/PostText(stack, lines, matrixStack, x, y, font, width, height)
        Class<?>[] forge36 = {net.minecraft.world.item.ItemStack.class, java.util.List.class, com.mojang.blaze3d.vertex.PoseStack.class, int.class, int.class,
                net.minecraft.client.gui.Font.class, int.class, int.class};
        TooltipPostBackground1165.class.getConstructor(forge36);
        TooltipPostText1165.class.getConstructor(forge36);
    }
}
