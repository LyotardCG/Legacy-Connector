package legacyconnector.v1_20_1.net.minecraftforge.client.model;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Modifier;
import org.junit.jupiter.api.Test;

/** The bakery shim keeps its static shape (jars link against it); a 1.18.2 jar's instance call of getSpecialModels goes to ClientHooks1182. */
class ForgeModelBakeryShapeTest {
    @Test
    void theShimsMembersStayStaticAndTheInstanceFormHasAHelper() throws Exception {
        assertTrue(Modifier.isStatic(ForgeModelBakery.class.getMethod("getSpecialModels").getModifiers()));
        assertTrue(Modifier.isStatic(org.kylepitcock.legacyconnector.v1_18_2.client.ClientHooks1182.class.getMethod("specialModels", ForgeModelBakery.class).getModifiers()));
        assertTrue(Modifier.isStatic(ForgeModelBakery.class.getMethod("addSpecialModel", net.minecraft.resources.ResourceLocation.class).getModifiers()));
        assertTrue(Modifier.isStatic(ForgeModelBakery.class.getMethod("specialModels").getModifiers()));
    }
}
