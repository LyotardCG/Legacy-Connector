package org.kylebeep.legacyconnector.v1_12_2.client;

import legacyconnector.v1_12_2.net.minecraft.client.renderer.entity.RenderLivingBase;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.entity.RenderManager;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.entity.layers.LayerBipedArmor;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.entity.layers.LayerRenderer;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.entity.layers.LayerVillagerArmor;
import legacyconnector.v1_12_2.net.minecraft.item.ItemArmor;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import org.kylebeep.legacyconnector.v1_12_2.adapter.Legacy1122Item;

/**
 * The armour layer 1.12.2 gave its zombies, skeletons, pigmen and armour stands, for legacy armour worn by a modern mob: the modern armour layer
 * only draws modern {@code ArmorItem}s, so a zombie or an armour stand in a mod's armour looked bare. Every renderer the modern game draws
 * armour with gets it (drowned, piglins and other mods' mobs included), an enderman does not.
 */
final class MobArmor1122 {
    private static RenderLivingBase<?> body;
    private static LayerRenderer<?> villager, biped;

    private MobArmor1122() {}

    /** Whether the modern renderer draws worn armour. */
    static boolean drawsArmor(LivingEntityRenderer<?, ?> renderer) {
        for (Object layer : renderer.layers) if (layer instanceof HumanoidArmorLayer) return true;
        return false;
    }

    /** Whether the entity wears an armour piece of a legacy mod. */
    static boolean worn(LivingEntity entity) {
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            if (slot.getType() != EquipmentSlot.Type.HUMANOID_ARMOR) continue;
            var stack = entity.getItemBySlot(slot);
            if (!stack.isEmpty() && stack.getItem() instanceof Legacy1122Item item && item.legacy() instanceof ItemArmor) return true;
        }
        return false;
    }

    /**
     * The layer for a mob: its 1.12.2 renderer's own ({@code renderer}, an armour stand's or a zombie's), the zombie villager's higher helmet, and
     * the plain biped's for the rest. The parts follow the modern mob's pose either way ({@code LegacyArmorPose}).
     */
    static LayerRenderer<?> layer(String legacyName, RenderLivingBase<?> renderer) {
        LayerRenderer<?> own = renderer == null ? null : renderer.mcc$armorLayer();
        if (own != null) return own;
        if ("monster.EntityZombieVillager".equals(legacyName)) {
            if (villager == null) villager = new LayerVillagerArmor(body(null));
            return villager;
        }
        if (biped == null) biped = new LayerBipedArmor(body(null));
        return biped;
    }

    /** The renderer whose model tells the armour whether its wearer is small, rides or swings ({@code setModelAttributes}). */
    static RenderLivingBase<?> body(RenderLivingBase<?> renderer) {
        if (renderer != null && renderer.mcc$armorLayer() != null) return renderer;
        if (body == null) body = RenderManager.mcc$instance().getSkinMap().get("default");
        return body;
    }
}
