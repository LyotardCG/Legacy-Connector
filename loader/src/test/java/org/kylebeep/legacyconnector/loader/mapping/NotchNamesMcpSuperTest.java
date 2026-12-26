package org.kylebeep.legacyconnector.loader.mapping;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * A notch-named jar (a universal ModLoader/Forge build such as Smart Moving 14.6) reads a field of another mod's class whose superclass that
 * jar names in MCP names (Render Player API's {@code api/player/model/ModelPlayer extends net/minecraft/client/model/ModelBiped}): the walk
 * must look at {@code ModelBiped}'s own fields (notch {@code bbj}), not skip straight to its superclass.
 */
class NotchNamesMcpSuperTest {
    private static final String MODEL_PLAYER = "api/player/model/ModelPlayer";

    @Test
    void anMcpNamedVanillaSuperclassIsLookedUpUnderItsNotchName() {
        NotchNames notch = NotchNames.get("1.6.4");
        Map<String, String[]> locals = Map.of(MODEL_PLAYER, new String[] {"net/minecraft/client/model/ModelBiped"});
        assertEquals("field_78115_e", notch.field(MODEL_PLAYER, "e", locals), "bipedBody");
        assertEquals("field_78116_c", notch.field(MODEL_PLAYER, "c", locals), "bipedHead");
        // the notch-named path still works, and a name the class does not have stays unmapped
        assertEquals("field_78115_e", notch.field("bbj", "e", null));
        assertNull(notch.field(MODEL_PLAYER, "zz", locals));
    }

    /** Twilight Forest 1.3.2's hydra: after the first stage it extends the layer's EntityDragonBase and overrides getMaxHealth as 1.4.7's {@code md.aT()}. */
    @Test
    void overridesInASubclassOfALayerClassFindTheGameMethods() {
        NotchNames notch = NotchNames.get("1.4.7");
        Map<String, String[]> locals = Map.of("mod/Hydra", new String[] {"net/minecraft/src/EntityDragonBase"});
        String direct = notch.method("md", "aT", "()I", null);
        assertNotNull(direct, "EntityLiving.getMaxHealth");
        assertEquals(direct, notch.method("mod/Hydra", "aT", "()I", locals));
        assertNull(notch.method("mod/Hydra", "zz", "()I", locals));
    }

    /** A reobfuscated jar names ModLoader's EntityRendererProxy in the default package: its subclass still finds the renderer's members. */
    @Test
    void aSubclassOfModLoadersRendererFindsTheRenderersMembers() {
        Map<String, String[]> locals = Map.of("mod/Rain", new String[] {"EntityRendererProxy"});
        for (String version : new String[] {"1.4.7", "1.5.2"}) {
            NotchNames notch = NotchNames.get(version);
            assertEquals("func_78483_a", notch.method("mod/Rain", "a", "(D)V", locals), version + " disableLightmap");
            assertEquals("func_78463_b", notch.method("mod/Rain", "b", "(D)V", locals), version + " enableLightmap");
            assertEquals("func_78480_b", notch.method("mod/Rain", "b", "(F)V", locals), version + " updateCameraAndRender");
            assertEquals("field_78513_d", notch.field("mod/Rain", "d", locals), version + " lightmapTexture");
            assertNull(notch.field("mod/Rain", "zz", locals));
            assertNull(notch.apiSupertypes("ItemFood"), "any other name without a package stays unknown");
        }
    }
}
