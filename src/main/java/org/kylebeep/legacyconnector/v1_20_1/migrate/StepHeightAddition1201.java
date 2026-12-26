package org.kylebeep.legacyconnector.v1_20_1.migrate;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.RangedAttribute;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.EntityAttributeModificationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Forge's {@code step_height_addition} attribute (0, from -512 to 512, synced, as ForgeMod of 1.20.1 registers it), which every living entity had. Its own attribute
 * and not the game's step height: mods set its base (0 or 0.4 on a mob, on top of the 0.6), read its value and take it for 0 when nothing raised it.
 */
public final class StepHeightAddition1201 {
    public static final String ID = "legacyconnector:step_height_addition";
    private static final DeferredRegister<Attribute> ATTRIBUTES = DeferredRegister.create(Registries.ATTRIBUTE, "legacyconnector");
    private static final DeferredHolder<Attribute, Attribute> ADDITION = ATTRIBUTES.register("step_height_addition", StepHeightAddition1201::create);

    private StepHeightAddition1201() {}

    static Attribute create() {
        return new RangedAttribute("forge.step_height", 0.0D, -512.0D, 512.0D).setSyncable(true);
    }

    public static void register(IEventBus modBus) {
        ATTRIBUTES.register(modBus);
        modBus.addListener(EntityAttributeModificationEvent.class, StepHeightAddition1201::everyEntity);
    }

    /** Forge added it in {@code LivingEntity.createLivingAttributes()}; a supplier that names it already keeps its value. */
    private static void everyEntity(EntityAttributeModificationEvent event) {
        for (EntityType<? extends net.minecraft.world.entity.LivingEntity> type : event.getTypes()) {
            if (!event.has(type, ADDITION)) event.add(type, ADDITION);
        }
    }

    public static DeferredHolder<Attribute, Attribute> holder() {
        return ADDITION;
    }
}
