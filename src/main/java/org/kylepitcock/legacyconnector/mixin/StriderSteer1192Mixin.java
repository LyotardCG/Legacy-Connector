package org.kylepitcock.legacyconnector.mixin;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.Strider;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.kylepitcock.legacyconnector.v1_19_2.migrate.Steer1192;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

/**
 * 1.19.2's Strider members that 1.19.4 removed with item-steered riding (Steer1192): {@code travelWithInput}, {@code getMoveSpeed} and
 * {@code getSteeringSpeed}, with their 1.19.2 bodies. A mod's strider subclass calls them (a summoned strider mount moves through
 * {@code super.travelWithInput} at {@code getMoveSpeed}); E rows of mixin-targets.tsv let those calls link.
 */
@Mixin(Strider.class)
public abstract class StriderSteer1192Mixin extends Animal implements Steer1192.Travel, Steer1192.Speed {
    protected StriderSteer1192Mixin(EntityType<? extends Animal> type, Level level) {
        super(type, level);
    }

    @Shadow
    public abstract boolean isSuffocating();

    /** 1.19.2: plain movement at the strider's walking speed. */
    @Override
    public void travelWithInput(Vec3 input) {
        this.setSpeed(this.getMoveSpeed());
        super.travel(input);
    }

    /** 1.19.2: the walking speed, slower out of lava. */
    public float getMoveSpeed() {
        return (float) this.getAttributeValue(Attributes.MOVEMENT_SPEED) * (this.isSuffocating() ? 0.23F : 0.66F);
    }

    /** 1.19.2: the speed while ridden, slower out of lava (1.21.1's getRiddenSpeed, before the boost). */
    @Override
    public float getSteeringSpeed() {
        return (float) this.getAttributeValue(Attributes.MOVEMENT_SPEED) * (this.isSuffocating() ? 0.35F : 0.55F);
    }
}
