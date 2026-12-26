package org.kylebeep.legacyconnector.mixin;

import com.mojang.datafixers.util.Pair;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import legacyconnector.v1_20_1.net.minecraftforge.common.util.BrainBuilder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.behavior.BehaviorControl;
import net.minecraft.world.entity.ai.memory.ExpirableValue;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.entity.ai.sensing.Sensor;
import net.minecraft.world.entity.ai.sensing.SensorType;
import net.minecraft.world.entity.schedule.Activity;
import net.minecraft.world.entity.schedule.Schedule;
import org.kylebeep.legacyconnector.v1_20_1.migrate.LegacyBrain;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

/** Forge 1.20.1's {@code Brain.createBuilder} and {@code copyFromBuilder} (its patch of the class). */
@Mixin(Brain.class)
public abstract class BrainLegacy1201Mixin<E extends LivingEntity> implements LegacyBrain<E> {
    @Shadow
    @Final
    private Map<MemoryModuleType<?>, Optional<? extends ExpirableValue<?>>> memories;
    @Shadow
    @Final
    private Map<SensorType<? extends Sensor<? super E>>, Sensor<? super E>> sensors;
    @Shadow
    @Final
    private Map<Integer, Map<Activity, Set<BehaviorControl<? super E>>>> availableBehaviorsByPriority;
    @Shadow
    @Final
    private Map<Activity, Set<Pair<MemoryModuleType<?>, MemoryStatus>>> activityRequirements;
    @Shadow
    @Final
    private Map<Activity, Set<MemoryModuleType<?>>> activityMemoriesToEraseWhenStopped;
    @Shadow
    private Set<Activity> coreActivities;
    @Shadow
    @Final
    private Set<Activity> activeActivities;
    @Shadow
    private Activity defaultActivity;

    @Shadow
    public abstract Schedule getSchedule();

    @Shadow
    public abstract void setSchedule(Schedule schedule);

    @Shadow
    public abstract void setCoreActivities(Set<Activity> activities);

    @Shadow
    public abstract void setDefaultActivity(Activity activity);

    @Override
    @SuppressWarnings("unchecked")
    public BrainBuilder<E> createBuilder() {
        BrainBuilder<E> builder = new BrainBuilder<>((Brain<E>) (Object) this);
        builder.getMemoryTypes().addAll(this.memories.keySet());
        builder.getSensorTypes().addAll(this.sensors.keySet());
        builder.addAvailableBehaviorsByPriorityFrom(this.availableBehaviorsByPriority);
        builder.setSchedule(this.getSchedule());
        builder.addActivityRequirementsFrom(this.activityRequirements);
        builder.addActivityMemoriesToEraseWhenStoppedFrom(this.activityMemoriesToEraseWhenStopped);
        builder.getCoreActivities().addAll(this.coreActivities);
        builder.setDefaultActivity(this.defaultActivity);
        builder.setActiveActivites(this.activeActivities);
        return builder;
    }

    @Override
    public void copyFromBuilder(BrainBuilder<E> builder) {
        builder.addAvailableBehaviorsByPriorityTo(this.availableBehaviorsByPriority);
        this.setSchedule(builder.getSchedule());
        builder.addActivityRequirementsTo(this.activityRequirements);
        builder.addActivityMemoriesToEraseWhenStoppedTo(this.activityMemoriesToEraseWhenStopped);
        this.setCoreActivities(builder.getCoreActivities());
        this.setDefaultActivity(builder.getDefaultActivity());
        this.activeActivities.addAll(builder.getActiveActivites());
    }
}
