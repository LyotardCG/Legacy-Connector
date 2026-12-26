package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityAttachments;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.phys.Vec3;
import org.kylebeep.legacyconnector.v1_20_1.migrate.OldBody1201;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * Eyes and seats of a legacy mod's entity ({@link OldBody1201}). The eye height goes into the dimensions before NeoForge's size event, as 1.20.1's event had the one the
 * entity answered; {@code getEyeHeight}, {@code refreshDimensions}, {@code fixupDimensions} (a slime's constructor) and the constructor are the readers of it.
 */
@Mixin(Entity.class)
public abstract class EntityOldBody1201Mixin {
    @Shadow
    public abstract Pose getPose();

    @ModifyArg(method = "<init>", index = 2, at = @At(value = "INVOKE", remap = false,
            target = "Lnet/neoforged/neoforge/event/EventHooks;getEntitySizeForge(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/entity/Pose;Lnet/minecraft/world/entity/EntityDimensions;)Lnet/neoforged/neoforge/event/entity/EntityEvent$Size;"))
    private EntityDimensions legacyconnector$firstEyes(EntityDimensions dimensions) {
        return OldBody1201.withEyes((Entity) (Object) this, Pose.STANDING, dimensions);
    }

    @ModifyExpressionValue(method = {"refreshDimensions", "fixupDimensions"}, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/Entity;getDimensions(Lnet/minecraft/world/entity/Pose;)Lnet/minecraft/world/entity/EntityDimensions;"))
    private EntityDimensions legacyconnector$eyes(EntityDimensions dimensions) {
        return OldBody1201.withEyes((Entity) (Object) this, getPose(), dimensions);
    }

    @WrapOperation(method = "getEyeHeight(Lnet/minecraft/world/entity/Pose;)F", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/Entity;getDimensions(Lnet/minecraft/world/entity/Pose;)Lnet/minecraft/world/entity/EntityDimensions;"))
    private EntityDimensions legacyconnector$eyesOfPose(Entity self, Pose pose, Operation<EntityDimensions> original) {
        return OldBody1201.eyesOfPose(self, pose, original.call(self, pose));
    }

    @WrapOperation(method = "getPassengerAttachmentPoint", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/Entity;getDefaultPassengerAttachmentPoint(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/entity/EntityAttachments;)Lnet/minecraft/world/phys/Vec3;"))
    private Vec3 legacyconnector$seat(Entity vehicle, Entity rider, EntityAttachments attachments, Operation<Vec3> original) {
        Vec3 seat = OldBody1201.plainSeat(vehicle);
        return seat != null ? seat : original.call(vehicle, rider, attachments);
    }

    @WrapOperation(method = "positionRider(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/entity/Entity$MoveFunction;)V", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/Entity;getVehicleAttachmentPoint(Lnet/minecraft/world/entity/Entity;)Lnet/minecraft/world/phys/Vec3;"))
    private Vec3 legacyconnector$rider(Entity rider, Entity vehicle, Operation<Vec3> original) {
        return OldBody1201.riderPoint(vehicle, rider, original.call(rider, vehicle));
    }
}
