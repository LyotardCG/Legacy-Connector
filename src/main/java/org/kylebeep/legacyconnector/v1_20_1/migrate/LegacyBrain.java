package org.kylebeep.legacyconnector.v1_20_1.migrate;

import com.mojang.serialization.Dynamic;
import legacyconnector.v1_20_1.net.minecraftforge.common.util.BrainBuilder;
import legacyconnector.v1_20_1.net.minecraftforge.event.entity.living.LivingMakeBrainEvent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.Brain;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityEvent;
import net.neoforged.neoforge.event.entity.living.LivingEvent;
import org.kylebeep.legacyconnector.v1_20_1.Forge1201Runtime;
import org.kylebeep.legacyconnector.v1_20_1.ZombieAid1201;

/** The two methods Forge 1.20.1 gave {@code Brain} ({@code BrainLegacy1201Mixin}); a mod's own brain class may override them. */
public interface LegacyBrain<E extends LivingEntity> {
    BrainBuilder<E> createBuilder();

    void copyFromBuilder(BrainBuilder<E> builder);

    /** {@code brain.createBuilder()} in a translated mod. */
    @SuppressWarnings("unchecked")
    static BrainBuilder<?> builderOf(Brain<?> brain) {
        return ((LegacyBrain<LivingEntity>) (Object) brain).createBuilder();
    }

    /** {@code brain.copyFromBuilder(builder)} in a translated mod. */
    @SuppressWarnings("unchecked")
    static void copyInto(Brain<?> brain, BrainBuilder<?> builder) {
        ((LegacyBrain<LivingEntity>) (Object) brain).copyFromBuilder((BrainBuilder<LivingEntity>) builder);
    }

    /**
     * {@code ForgeHooks.onLivingMakeBrain}: posts {@link LivingMakeBrainEvent} and answers the brain the builder makes. Forge made it anew every time. Here
     * the entity keeps its brain when no listener changed anything, and a modern mod's own kind of brain gets the additions instead of being replaced: such a
     * class does not know the builder, which would make a plain brain of it.
     */
    static Brain<?> onMakeBrain(LivingEntity entity, Brain<?> brain, Dynamic<?> data) {
        if (brain == null || Forge1201Runtime.modIds().isEmpty()
                || !ZombieAid1201.Listeners.any(NeoForge.EVENT_BUS, LivingMakeBrainEvent.class, LivingEvent.class, EntityEvent.class)) return brain;
        return post(entity, brain, data);
    }

    /** {@link #onMakeBrain} once somebody is known to listen. */
    static Brain<?> post(LivingEntity entity, Brain<?> brain, Dynamic<?> data) {
        BrainBuilder<?> builder = builderOf(brain);
        boolean plain = builder.getClass() == BrainBuilder.class;
        Object before = plain ? builder.mcc$content() : null;
        NeoForge.EVENT_BUS.post(new LivingMakeBrainEvent(entity, builder));
        if (plain && before.equals(builder.mcc$content())) return brain;
        if (plain && brain.getClass() != Brain.class) {
            copyInto(brain, builder);
            return brain;
        }
        return builder.makeBrain(data);
    }
}
