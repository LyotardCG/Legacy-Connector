package legacyconnector.v1_20_1.net.minecraftforge.event.entity.living;

import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingEvent;

/**
 * Forge's "a mob set its attack target" event (1.19.2 and 1.20.1, deprecated there for {@code LivingChangeTargetEvent}; NeoForge removed it). Posted by
 * {@code Forge1201Events} from NeoForge's {@code LivingChangeTargetEvent}: a handler's {@code mob.setTarget(..)} becomes the target the change sets.
 */
public class LivingSetAttackTargetEvent extends LivingEvent {
    private final LivingEntity target;
    private final LivingChangeTargetEvent.ILivingTargetType targetType;

    public LivingSetAttackTargetEvent(LivingEntity entity, LivingEntity target) {
        this(entity, target, LivingChangeTargetEvent.LivingTargetType.MOB_TARGET);
    }

    public LivingSetAttackTargetEvent(LivingEntity entity, LivingEntity target, LivingChangeTargetEvent.ILivingTargetType targetType) {
        super(entity);
        this.target = target;
        this.targetType = targetType;
    }

    public LivingEntity getTarget() {
        return target;
    }

    /** Forge 1.20.1's {@code LivingTargetType} (mob target or brain behaviour target); a NeoForge type that is not one of the two reads as a mob target. */
    public LivingChangeTargetEvent.LivingTargetType getTargetType() {
        return targetType instanceof LivingChangeTargetEvent.LivingTargetType t ? t : LivingChangeTargetEvent.LivingTargetType.MOB_TARGET;
    }
}
