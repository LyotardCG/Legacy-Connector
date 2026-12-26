package org.kylebeep.legacyconnector.v1_18_2.client.gui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.core.client.CameraOverlays.Part;
import org.kylebeep.legacyconnector.v1_18_2.client.gui.RenderGameOverlay1182.ElementType;

/** The five parts of the camera layer are elements of their own for Forge 40 mods, and three of them element types for Forge 36's. */
class CameraEvents1182Test {
    private static List<ElementType> types(boolean fancy, boolean nausea) {
        return Arrays.stream(Part.values()).map(p -> CameraEvents1182.type(p, fancy, nausea)).filter(Objects::nonNull).toList();
    }

    @Test
    void forge36PostedTheElementsItDrew() {
        assertEquals(List.of(ElementType.VIGNETTE, ElementType.HELMET, ElementType.PORTAL), types(true, false));
        assertEquals(List.of(ElementType.HELMET, ElementType.PORTAL), types(false, false), "no vignette with fast graphics");
        assertEquals(List.of(ElementType.VIGNETTE, ElementType.HELMET), types(true, true), "nausea has its own picture");
    }

    @Test
    void disablingOneElementLeavesTheOtherFour() {
        assertEquals(5, new HashSet<>(Arrays.stream(Part.values()).map(CameraEvents1182::element).toList()).size());
        assertNull(ForgeIngameGui1182.elementOf(VanillaGuiLayers.CAMERA_OVERLAYS), "the shared layer is none of its five");
        OverlayRegistry1182.enableOverlay(ForgeIngameGui1182.VIGNETTE_ELEMENT, false);
        try {
            assertTrue(OverlayRegistry1182.disabled(ForgeIngameGui1182.VIGNETTE_ELEMENT));
            assertFalse(OverlayRegistry1182.disabled(ForgeIngameGui1182.HELMET_ELEMENT));
            assertFalse(OverlayRegistry1182.disabled(VanillaGuiLayers.CAMERA_OVERLAYS), "the layer is drawn for the others");
        } finally {
            OverlayRegistry1182.enableOverlay(ForgeIngameGui1182.VIGNETTE_ELEMENT, true);
        }
    }
}
