package legacyconnector.v1_20_1.net.minecraftforge.event.entity.living;

import legacyconnector.v1_20_1.net.minecraftforge.common.util.BrainBuilder;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.event.entity.living.LivingEvent;

/**
 * Forge 1.20.1's {@code LivingMakeBrainEvent}: a living entity makes its brain (when it is constructed and when its saved brain is read), and a mod may add
 * to it or read what it is made of. NeoForge 1.21.1 has no counterpart; posted by {@code LivingMakeBrainLegacy1201Mixin}.
 */
public class LivingMakeBrainEvent extends LivingEvent {
    private final BrainBuilder<?> brainBuilder;

    public LivingMakeBrainEvent(LivingEntity entity, BrainBuilder<?> brainBuilder) {
        super(entity);
        this.brainBuilder = brainBuilder;
    }

    /** The builder, typed for the entity the listener knows it is. */
    @SuppressWarnings("unchecked")
    public <E extends LivingEntity> BrainBuilder<E> getTypedBrainBuilder(E ignoredEntity) {
        return (BrainBuilder<E>) this.brainBuilder;
    }
}
