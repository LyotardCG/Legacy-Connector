package legacyconnector.v1_6_4.facade.net.minecraft.client.renderer.entity;

import legacyconnector.v1_7_10.net.minecraft.client.model.ModelBase;
import legacyconnector.v1_7_10.net.minecraft.client.model.ModelBiped;

/**
 * Facade of the 1.7.10 shim's {@code RenderPlayer} for 1.0 to 1.6.4 mods. See {@code Hierarchy.facadeOf}. Never instantiated.
 *
 * <p>The field accessors the player renderer had once the render hook API of 1.3.2 and 1.4.7 replaced it; the hooks themselves run through {@code RenderPlayerHooks}.
 */
public final class RenderPlayer {
    private RenderPlayer() {}

    /** The add-on's object registered under the id for this renderer, or null. */
    public static legacyconnector.v1_6_4.net.minecraft.src.RenderPlayerBase getRenderPlayerBase(legacyconnector.v1_7_10.net.minecraft.client.renderer.entity.RenderPlayer self, String id) {
        return org.kylebeep.legacyconnector.v1_6_4.bridge.RenderPlayerHooks.base(self, id);
    }

    public static ModelBiped getModelBipedMainField(legacyconnector.v1_7_10.net.minecraft.client.renderer.entity.RenderPlayer self) {
        return self.modelBipedMain;
    }

    public static void setModelBipedMainField(legacyconnector.v1_7_10.net.minecraft.client.renderer.entity.RenderPlayer self, ModelBiped model) {
        self.modelBipedMain = model;
    }

    public static ModelBiped getModelArmorChestplateField(legacyconnector.v1_7_10.net.minecraft.client.renderer.entity.RenderPlayer self) {
        return self.modelArmorChestplate;
    }

    public static void setModelArmorChestplateField(legacyconnector.v1_7_10.net.minecraft.client.renderer.entity.RenderPlayer self, ModelBiped model) {
        self.modelArmorChestplate = model;
    }

    public static ModelBiped getModelArmorField(legacyconnector.v1_7_10.net.minecraft.client.renderer.entity.RenderPlayer self) {
        return self.modelArmor;
    }

    public static void setModelArmorField(legacyconnector.v1_7_10.net.minecraft.client.renderer.entity.RenderPlayer self, ModelBiped model) {
        self.modelArmor = model;
    }

    public static legacyconnector.v1_7_10.net.minecraft.client.renderer.entity.RenderManager getRenderManagerField(legacyconnector.v1_7_10.net.minecraft.client.renderer.entity.RenderPlayer self) {
        return self.mcc$renderManager();
    }

    public static void setMainModelField(legacyconnector.v1_7_10.net.minecraft.client.renderer.entity.RenderPlayer self, ModelBase model) {
        self.mcc$setMainModel(model);
    }

    public static void setShadowSizeField(legacyconnector.v1_7_10.net.minecraft.client.renderer.entity.RenderPlayer self, float size) {
        self.mcc$setShadowSize(size);
    }

    /** 1.0 to 1.2.5 {@code renderRightHand()} (the loader names it {@code mcc125$<Feather name>}): the bare right arm of first person, which later versions draw for a player. */
    public static void mcc125$renderRightHand(legacyconnector.v1_7_10.net.minecraft.client.renderer.entity.RenderPlayer self) {
        self.renderFirstPersonArm(legacyconnector.v1_7_10.net.minecraft.client.Minecraft.mcc$get$thePlayer(legacyconnector.v1_7_10.net.minecraft.client.Minecraft.getMinecraft()));
    }
}
