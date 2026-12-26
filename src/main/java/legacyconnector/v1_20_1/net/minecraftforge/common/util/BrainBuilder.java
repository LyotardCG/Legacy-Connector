package legacyconnector.v1_20_1.net.minecraftforge.common.util;

import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Dynamic;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.behavior.BehaviorControl;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.entity.ai.sensing.Sensor;
import net.minecraft.world.entity.ai.sensing.SensorType;
import net.minecraft.world.entity.schedule.Activity;
import net.minecraft.world.entity.schedule.Schedule;
import org.kylebeep.legacyconnector.v1_20_1.migrate.LegacyBrain;

/** Forge 1.20.1's {@code BrainBuilder} (NeoForge dropped it): what a brain is made of, open to changes by {@code LivingMakeBrainEvent} before the brain is made. */
public class BrainBuilder<E extends LivingEntity> {
    private final Collection<MemoryModuleType<?>> memoryTypes = new HashSet<>();
    private final Collection<SensorType<? extends Sensor<? super E>>> sensorTypes = new HashSet<>();
    private final Map<Integer, Map<Activity, Set<BehaviorControl<? super E>>>> availableBehaviorsByPriority = new TreeMap<>();
    private Schedule schedule = Schedule.EMPTY;
    private final Map<Activity, Set<Pair<MemoryModuleType<?>, MemoryStatus>>> activityRequirements = new HashMap<>();
    private final Map<Activity, Set<MemoryModuleType<?>>> activityMemoriesToEraseWhenStopped = new HashMap<>();
    private final Set<Activity> coreActivities = new HashSet<>();
    private final Set<Activity> activeActivites = new HashSet<>();
    private Activity defaultActivity = Activity.IDLE;

    public BrainBuilder(Brain<E> ignoredBrain) {}

    public Brain.Provider<E> provider() {
        return Brain.provider(this.memoryTypes, this.sensorTypes);
    }

    public Collection<MemoryModuleType<?>> getMemoryTypes() {
        return this.memoryTypes;
    }

    public Collection<SensorType<? extends Sensor<? super E>>> getSensorTypes() {
        return this.sensorTypes;
    }

    public Map<Integer, Map<Activity, Set<BehaviorControl<? super E>>>> getAvailableBehaviorsByPriority() {
        return this.availableBehaviorsByPriority;
    }

    public Schedule getSchedule() {
        return this.schedule;
    }

    public void setSchedule(Schedule schedule) {
        this.schedule = schedule;
    }

    public Map<Activity, Set<Pair<MemoryModuleType<?>, MemoryStatus>>> getActivityRequirements() {
        return this.activityRequirements;
    }

    public Map<Activity, Set<MemoryModuleType<?>>> getActivityMemoriesToEraseWhenStopped() {
        return this.activityMemoriesToEraseWhenStopped;
    }

    public Set<Activity> getCoreActivities() {
        return this.coreActivities;
    }

    public Activity getDefaultActivity() {
        return this.defaultActivity;
    }

    public void setDefaultActivity(Activity defaultActivity) {
        this.defaultActivity = defaultActivity;
    }

    public Set<Activity> getActiveActivites() {
        return this.activeActivites;
    }

    public void setActiveActivites(Set<Activity> activeActivites) {
        this.activeActivites.clear();
        this.activeActivites.addAll(activeActivites);
    }

    public void addBehaviorToActivityByPriority(Integer priority, Activity activity, BehaviorControl<? super E> behavior) {
        this.availableBehaviorsByPriority.computeIfAbsent(priority, p -> new HashMap<>()).computeIfAbsent(activity, a -> new LinkedHashSet<>()).add(behavior);
    }

    public void addRequirementsToActivity(Activity activity, Collection<Pair<MemoryModuleType<?>, MemoryStatus>> requirements) {
        addAll(this.activityRequirements, activity, requirements);
    }

    public void addMemoriesToEraseWhenActivityStopped(Activity activity, Collection<MemoryModuleType<?>> memories) {
        addAll(this.activityMemoriesToEraseWhenStopped, activity, memories);
    }

    public void addAvailableBehaviorsByPriorityFrom(Map<Integer, Map<Activity, Set<BehaviorControl<? super E>>>> from) {
        copyBehaviors(from, this.availableBehaviorsByPriority);
    }

    public void addAvailableBehaviorsByPriorityTo(Map<Integer, Map<Activity, Set<BehaviorControl<? super E>>>> to) {
        copyBehaviors(this.availableBehaviorsByPriority, to);
    }

    public void addActivityRequirementsFrom(Map<Activity, Set<Pair<MemoryModuleType<?>, MemoryStatus>>> from) {
        from.forEach((activity, requirements) -> addAll(this.activityRequirements, activity, requirements));
    }

    public void addActivityRequirementsTo(Map<Activity, Set<Pair<MemoryModuleType<?>, MemoryStatus>>> to) {
        this.activityRequirements.forEach((activity, requirements) -> addAll(to, activity, requirements));
    }

    public void addActivityMemoriesToEraseWhenStoppedFrom(Map<Activity, Set<MemoryModuleType<?>>> from) {
        from.forEach((activity, memories) -> addAll(this.activityMemoriesToEraseWhenStopped, activity, memories));
    }

    public void addActivityMemoriesToEraseWhenStoppedTo(Map<Activity, Set<MemoryModuleType<?>>> to) {
        this.activityMemoriesToEraseWhenStopped.forEach((activity, memories) -> addAll(to, activity, memories));
    }

    private static <T> void addAll(Map<Activity, Set<T>> to, Activity activity, Collection<T> values) {
        to.computeIfAbsent(activity, a -> new HashSet<>()).addAll(values);
    }

    private static <E extends LivingEntity> void copyBehaviors(Map<Integer, Map<Activity, Set<BehaviorControl<? super E>>>> from,
            Map<Integer, Map<Activity, Set<BehaviorControl<? super E>>>> to) {
        from.forEach((priority, activities) -> activities.forEach((activity, behaviors) ->
                to.computeIfAbsent(priority, p -> new HashMap<>()).computeIfAbsent(activity, a -> new LinkedHashSet<>()).addAll(behaviors)));
    }

    @SuppressWarnings("unchecked")
    public Brain<E> makeBrain(Dynamic<?> data) {
        Brain<E> brain = Brain.provider(this.memoryTypes, this.sensorTypes).makeBrain(data);
        ((LegacyBrain<E>) (Object) brain).copyFromBuilder(this);
        return brain;
    }

    /** What is in the builder now, to see later whether anything was changed. */
    public final Object mcc$content() {
        Map<Integer, Map<Activity, Set<BehaviorControl<? super E>>>> behaviors = new TreeMap<>();
        copyBehaviors(this.availableBehaviorsByPriority, behaviors);
        Map<Activity, Set<Pair<MemoryModuleType<?>, MemoryStatus>>> requirements = new HashMap<>();
        addActivityRequirementsTo(requirements);
        Map<Activity, Set<MemoryModuleType<?>>> erased = new HashMap<>();
        addActivityMemoriesToEraseWhenStoppedTo(erased);
        return List.of(new HashSet<>(this.memoryTypes), new HashSet<>(this.sensorTypes), behaviors, java.util.Optional.ofNullable(this.schedule), requirements, erased,
                Set.copyOf(this.coreActivities), Set.copyOf(this.activeActivites), java.util.Optional.ofNullable(this.defaultActivity));
    }
}
