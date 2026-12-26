package org.kylebeep.legacyconnector.v1_20_1.migrate;

import java.lang.reflect.Method;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/**
 * Calls of {@code RenderProvider}, by which GeckoLib 4's Fabric build for 1.20.1 found an item's renderers. GeckoLib 4.9 calls it {@code GeoRenderProvider}
 * (lib-classes.tsv) and answers null where the old one answered the game's own renderer or the armor model it was given. Only the client asks these.
 */
public final class GeckoClientRenderProviders {
    private static volatile Method itemRenderer, armorRenderer;

    private GeckoClientRenderProviders() {}

    public static BlockEntityWithoutLevelRenderer customRenderer(Object provider) {
        Method m = itemRenderer;
        if (m == null) itemRenderer = m = GeckoRenderProviders.method(provider, "getGeoItemRenderer");
        Object own = GeckoRenderProviders.call(m, provider);
        return own != null ? (BlockEntityWithoutLevelRenderer) own : Minecraft.getInstance().getItemRenderer().getBlockEntityRenderer();
    }

    public static HumanoidModel<?> humanoidArmorModel(Object provider, LivingEntity entity, ItemStack stack, EquipmentSlot slot, HumanoidModel<?> original) {
        Method m = armorRenderer;
        if (m == null) armorRenderer = m = GeckoRenderProviders.method(provider, "getGeoArmorRenderer", LivingEntity.class, ItemStack.class, EquipmentSlot.class, HumanoidModel.class);
        Object own = GeckoRenderProviders.call(m, provider, entity, stack, slot, original);
        return own != null ? (HumanoidModel<?>) own : original;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static Model genericArmorModel(Object provider, LivingEntity entity, ItemStack stack, EquipmentSlot slot, HumanoidModel<?> original) {
        HumanoidModel<?> own = humanoidArmorModel(provider, entity, stack, slot, original);
        if (own != original) ((HumanoidModel) original).copyPropertiesTo(own);
        return own;
    }
}
