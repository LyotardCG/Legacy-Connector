package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Forge 36's {@code Item.getArmorModel(entity, stack, slot, default)} (client), gone since Forge 37. A mod's override is asked by the armor layer
 * through {@code Client1165}'s client item extensions; this answers the calls (forward/1.16.5/mc-calls.tsv, block {@code r10-entity-ai}).
 */
public final class ArmorModel1165 {
    private static final ClassValue<Method> OWN = new ClassValue<>() {
        @Override
        protected Method computeValue(Class<?> type) {
            try {
                Method m = type.getMethod("getArmorModel", LivingEntity.class, ItemStack.class, EquipmentSlot.class, HumanoidModel.class);
                String owner = m.getDeclaringClass().getName();
                if (owner.startsWith("net.minecraft.") || owner.startsWith("net.neoforged.") || owner.startsWith("org.kylepitcock.")) return null;
                m.setAccessible(true);
                return m;
            } catch (NoSuchMethodException | RuntimeException | LinkageError e) {
                return null;
            }
        }
    };

    private ArmorModel1165() {
    }

    /** {@code item.getArmorModel(entity, stack, slot, default)}: the item's own model if its class overrides the method, else Forge 36's null. */
    public static HumanoidModel<?> armorModel(Item item, LivingEntity entity, ItemStack stack, EquipmentSlot slot, HumanoidModel<?> fallback) {
        Method own = OWN.get(item.getClass());
        if (own == null) return null;
        try {
            return (HumanoidModel<?>) own.invoke(item, entity, stack, slot, fallback);
        } catch (InvocationTargetException e) {
            if (e.getCause() instanceof RuntimeException r) throw r;
            if (e.getCause() instanceof Error r) throw r;
            throw new IllegalStateException(e.getCause());
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
    }

    /**
     * Forge 36's {@code BipedArmorLayer.getArmorModelHook(entity, stack, slot, model)}, which a mod's armor layer calls (or keeps from Forge's
     * renderArmorPiece): the item's own armor model ({@code ForgeHooksClient.getArmorModel}), else the layer's. NeoForge asks the item's client
     * extensions, through which {@code Client1165} answers with a 1.16 item's {@code getArmorModel} override; a model that is not humanoid keeps the layer's.
     */
    public static HumanoidModel<?> armorModelHook(net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer<?, ?, ?> layer, LivingEntity entity,
            ItemStack stack, EquipmentSlot slot, HumanoidModel<?> model) {
        net.minecraft.client.model.Model own = net.neoforged.neoforge.client.ClientHooks.getArmorModel(entity, stack, slot, model);
        return own instanceof HumanoidModel<?> humanoid ? humanoid : model;
    }

    /** {@code super.getArmorModel(...)} in a mod's override: Forge 36's default, null (the armor layer's own model). */
    public static HumanoidModel<?> superArmorModel(Item item, LivingEntity entity, ItemStack stack, EquipmentSlot slot, HumanoidModel<?> fallback) {
        return null;
    }
}
