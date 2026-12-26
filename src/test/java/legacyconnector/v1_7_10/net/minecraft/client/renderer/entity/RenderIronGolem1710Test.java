package legacyconnector.v1_7_10.net.minecraft.client.renderer.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import legacyconnector.v1_7_10.net.minecraft.entity.monster.EntityIronGolem;
import org.junit.jupiter.api.Test;

/** RenderIronGolem of 1.7.10 (its bytecode): the lean of its walk, and the typed methods mod golems override. */
class RenderIronGolem1710Test {
    @Test
    void itLeansFromSideToSideOverThirteenUnitsOfTheWalk() {
        // (limbSwing + 6) mod 13: 6.5 is one end, 0 the other
        assertEquals(-6.5F, RenderIronGolem.mcc$sway(0.5F, 1.0F, 1.0F), 1e-5F);
        assertEquals(6.5F, RenderIronGolem.mcc$sway(7.0F, 1.0F, 1.0F), 1e-5F);
        assertEquals(0.0F, RenderIronGolem.mcc$sway(3.75F, 1.0F, 1.0F), 1e-5F);
        // between two ticks the walk is that much behind
        assertEquals(RenderIronGolem.mcc$sway(9.5F, 1.0F, 1.0F), RenderIronGolem.mcc$sway(10.0F, 1.0F, 0.5F), 1e-5F);
    }

    @Test
    void theTypedMethodsExist() throws Exception {
        // not private; whether it is protected cannot be read here, the build widens the classes
        assertFalse(java.lang.reflect.Modifier.isPrivate(
                RenderIronGolem.class.getDeclaredMethod("rotateCorpse", EntityIronGolem.class, float.class, float.class, float.class).getModifiers()));
        RenderIronGolem.class.getDeclaredMethod("renderEquippedItems", EntityIronGolem.class, float.class);
        RenderIronGolem.class.getDeclaredMethod("getEntityTexture", EntityIronGolem.class);
    }
}
