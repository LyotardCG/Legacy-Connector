package legacyconnector.v1_12_2.net.minecraft.advancements;

/**
 * One criterion of an advancement: its trigger's instance. For a modern advancement's criterion ({@link #mcc$of}) the instance names the
 * modern trigger (its conditions stay the modern game's).
 */
public class Criterion {
    private final ICriterionInstance criterionInstance;

    public Criterion(ICriterionInstance criterionInstance) {
        this.criterionInstance = criterionInstance;
    }

    public Criterion() {
        this.criterionInstance = null;
    }

    public static Criterion mcc$of(net.minecraft.advancements.Criterion modern) {
        if (modern == null) return new Criterion();
        var key = modern.getTrigger() == null ? null : modern.getTrigger().getCriterion();
        var id = key == null ? new legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation("impossible")
                : new legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation(key.getNamespace(), key.getPath());
        return new Criterion(new legacyconnector.v1_12_2.net.minecraft.advancements.critereon.AbstractCriterionInstance(id));
    }

    public ICriterionInstance getCriterionInstance() {
        return criterionInstance;
    }

    /** 1.12's network form of one criterion is empty: the client only knows the names. */
    public void serializeToNetwork(legacyconnector.v1_12_2.net.minecraft.network.PacketBuffer buf) {
    }

    /** Writes how many criteria there are and their names. */
    public static void serializeToNetwork(java.util.Map<String, Criterion> criteria, legacyconnector.v1_12_2.net.minecraft.network.PacketBuffer buf) {
        buf.writeVarInt(criteria.size());
        for (var e : criteria.entrySet()) {
            buf.writeString(e.getKey());
            e.getValue().serializeToNetwork(buf);
        }
    }
}
