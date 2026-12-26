package org.kylebeep.legacyconnector.v1_20_1.migrate;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.common.extensions.IEntityExtension;

/**
 * Forge 1.18.2 to 1.20.1's {@code IForgeEntity.getStepHeight()}: the entity's own step height plus the {@code forge:step_height_addition} attribute, asked where an entity
 * climbs or looks for a path (Forge's patches of {@code Entity.collide}, {@code MoveControl}, {@code WalkNodeEvaluator}, {@code AmphibiousNodeEvaluator}; not where a
 * sneaking player holds on to an edge). NeoForge 1.21.1 has only the game's step height attribute, which is the whole height and starts at 0.6: an addition written there
 * replaced the 0.6 instead of adding to it. {@code StepHeight1201Mixin} gives every entity this interface; mods' mixins into Forge's method apply here
 * ({@code mixin-targets.tsv}), and an entity's own override answers as it did.
 */
public interface ForgeStepHeight1201 extends IEntityExtension {
    default float getStepHeight() {
        Entity self = (Entity) (Object) this;
        float step = self.maxUpStep();
        if (self instanceof LivingEntity living && living.getAttributes().hasAttribute(StepHeightAddition1201.holder())) {
            return (float) Math.max(0.0D, step + living.getAttributeValue(StepHeightAddition1201.holder()));
        }
        return step;
    }

    /** {@code entity.getStepHeight()}. */
    static float of(Entity entity) {
        return (Object) entity instanceof ForgeStepHeight1201 forge ? forge.getStepHeight() : entity.maxUpStep();
    }

    /** {@code step}, what the game (and a modern mod's hook there) has as the entity's step height, with what Forge's method answers beyond it. */
    static float climbed(Entity entity, float step) {
        float plain = entity.maxUpStep(), forge = of(entity);
        return forge == plain ? step : step == plain ? forge : step + (forge - plain);
    }
}
