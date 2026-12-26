package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BasePressurePlateBlock;
import net.minecraft.world.level.block.PressurePlateBlock;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.phys.AABB;
import org.kylebeep.legacyconnector.mixinplugin.LegacyHookTargets;
import org.kylebeep.legacyconnector.v1_7_10.bridge.CoremodSites;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/**
 * 1.19.2's {@code PressurePlateBlock.getSignalStrength} held the entities on the plate in a list, which mods change; 1.21.1 only counts them in a
 * static method. {@code lc$pressed} is the 1.19.2 body and decides when a translated mixin hooks it; otherwise 1.21.1's count stands.
 */
@Mixin(value = PressurePlateBlock.class, priority = 100)
public abstract class PressurePlateEntityListLegacy1192Mixin extends BasePressurePlateBlock {
    /** 0 not asked yet, 1 not hooked, 2 hooked. */
    @Unique
    private static byte legacyconnector$path;

    protected PressurePlateEntityListLegacy1192Mixin(Properties properties, BlockSetType type) {
        super(properties, type);
    }

    @WrapOperation(method = "getSignalStrength", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/PressurePlateBlock;getEntityCount(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/phys/AABB;Ljava/lang/Class;)I"))
    private int legacyconnector$entityList(Level level, AABB box, Class<? extends Entity> cls, Operation<Integer> original, Level self, BlockPos pos) {
        byte b = legacyconnector$path;
        if (b == 0) legacyconnector$path = b = LegacyHookTargets.hooked("net/minecraft/world/level/block/PressurePlateBlock", "lc$pressed",
                "(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;)I") ? (byte) 2 : (byte) 1;
        if (b == 1) return original.call(level, box, cls);
        int pressed = lc$pressed(level, pos);
        // a 1.7.10 coremod's own rule (PressurePlateEntitiesHookMixin) still has its say
        if (pressed > 0 && (CoremodSites.PRESSURE_ENTITIES.listed() || CoremodSites.PRESSURE_IGNORED.listed())) return original.call(level, box, cls);
        return pressed;
    }

    /** 1.19.2's {@code getSignalStrength}. One local for the list: a hook takes the only {@code List} there is. */
    private int lc$pressed(Level level, BlockPos pos) {
        AABB aabb = TOUCH_AABB.move(pos);
        List<? extends Entity> list;
        switch (this.type.pressurePlateSensitivity()) {
            case EVERYTHING:
                list = level.getEntities((Entity) null, aabb);
                break;
            case MOBS:
                list = level.getEntitiesOfClass(LivingEntity.class, aabb);
                break;
            default:
                return 0;
        }
        if (!list.isEmpty()) {
            for (Entity entity : list) {
                if (!entity.isIgnoringBlockTriggers()) return 15;
            }
        }
        return 0;
    }
}
