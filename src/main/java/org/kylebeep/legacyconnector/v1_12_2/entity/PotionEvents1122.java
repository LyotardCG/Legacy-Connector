package org.kylebeep.legacyconnector.v1_12_2.entity;

import legacyconnector.v1_12_2.net.minecraft.entity.EntityLivingBase;
import legacyconnector.v1_12_2.net.minecraft.potion.Potion;
import legacyconnector.v1_12_2.net.minecraft.potion.PotionEffect;
import legacyconnector.v1_12_2.net.minecraftforge.event.entity.living.PotionEvent;
import legacyconnector.v1_12_2.net.minecraftforge.fml.common.eventhandler.Event;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.event.entity.living.MobEffectEvent;
import org.kylebeep.legacyconnector.v1_12_2.bridge.EntityBridge1122;

/**
 * Forge 1.12.2's {@code PotionEvent}s from NeoForge's {@code MobEffectEvent}s, which are posted at the same places of the living entity: asked before
 * an effect is applied, told when it is added, runs out or is removed. A handler's answer goes back: the result of the applicable event, and the
 * cancelled removal. The effect a handler gets is a view made for the event; changing its duration does not change the entity's effect.
 */
final class PotionEvents1122 {
    private PotionEvents1122() {}

    static void register(IEventBus game) {
        game.addListener((MobEffectEvent.Applicable e) -> {
            if (!ForgeEvents1122.wants(PotionEvent.PotionApplicableEvent.class)) return;
            EntityLivingBase entity = living(e);
            PotionEffect effect = effect(e.getEffectInstance());
            if (entity == null || effect == null) return;
            var event = new PotionEvent.PotionApplicableEvent(entity, effect);
            ForgeEvents1122.post(event);
            if (event.getResult() == Event.Result.ALLOW) e.setResult(net.minecraftforge.eventbus.api.Event.Result.ALLOW);
            else if (event.getResult() == Event.Result.DENY) e.setResult(net.minecraftforge.eventbus.api.Event.Result.DENY);
        });
        game.addListener((MobEffectEvent.Added e) -> {
            if (!ForgeEvents1122.wants(PotionEvent.PotionAddedEvent.class)) return;
            EntityLivingBase entity = living(e);
            PotionEffect effect = effect(e.getEffectInstance());
            if (entity != null && effect != null) ForgeEvents1122.post(new PotionEvent.PotionAddedEvent(entity, effect(e.getOldEffectInstance()), effect));
        });
        game.addListener((MobEffectEvent.Expired e) -> {
            if (!ForgeEvents1122.wants(PotionEvent.PotionExpiryEvent.class)) return;
            EntityLivingBase entity = living(e);
            PotionEffect effect = effect(e.getEffectInstance());
            if (entity != null && effect != null && ForgeEvents1122.post(new PotionEvent.PotionExpiryEvent(entity, effect))) e.setCanceled(true);
        });
        game.addListener((MobEffectEvent.Remove e) -> {
            if (!ForgeEvents1122.wants(PotionEvent.PotionRemoveEvent.class)) return;
            EntityLivingBase entity = living(e);
            if (entity == null) return;
            PotionEffect effect = effect(e.getEffectInstance());
            PotionEvent.PotionRemoveEvent event;
            if (effect != null) {
                event = new PotionEvent.PotionRemoveEvent(entity, effect);
            } else {
                // posted for an effect the entity does not have too, as 1.12's removePotionEffect did
                Potion potion = potion(e.getEffect());
                if (potion == null) return;
                event = new PotionEvent.PotionRemoveEvent(entity, potion);
            }
            if (ForgeEvents1122.post(event)) e.setCanceled(true);
        });
    }

    private static EntityLivingBase living(MobEffectEvent e) {
        return EntityBridge1122.wrap(e.getEntity()) instanceof EntityLivingBase l ? l : null;
    }

    private static PotionEffect effect(MobEffectInstance instance) {
        return instance == null ? null : PotionEffect.mcc$fromModern(instance);
    }

    private static Potion potion(net.minecraft.world.effect.MobEffect effect) {
        var id = net.minecraft.core.registries.BuiltInRegistries.MOB_EFFECT.getKey(effect);
        return id == null ? null : Potion.getPotionFromResourceLocation(id.toString());
    }
}
