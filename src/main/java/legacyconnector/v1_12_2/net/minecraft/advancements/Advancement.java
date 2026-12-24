package legacyconnector.v1_12_2.net.minecraft.advancements;

import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;

/**
 * An advancement: a view over the modern one the server loaded, or one a mod built itself with 1.12's constructor (kept as given: such an
 * object was never registered by its constructor in 1.12 either).
 */
public class Advancement {
    private final net.minecraft.advancements.Advancement holder;
    private final ResourceLocation id;
    private final Advancement parent;
    private final DisplayInfo display;
    private final AdvancementRewards rewards;
    private final java.util.Map<String, Criterion> criteria;
    private final String[][] requirements;

    public Advancement(net.minecraft.advancements.Advancement holder) {
        this.holder = holder;
        this.id = null;
        this.parent = null;
        this.display = null;
        this.rewards = null;
        this.criteria = null;
        this.requirements = null;
    }

    /** 1.12's constructor (id, parent, display, rewards, criteria by name, requirements). */
    public Advancement(ResourceLocation id, Advancement parent, DisplayInfo display, AdvancementRewards rewards, java.util.Map<String, Criterion> criteria,
            String[][] requirements) {
        this.holder = null;
        this.id = id;
        this.parent = parent;
        this.display = display;
        this.rewards = rewards;
        this.criteria = criteria == null ? java.util.Map.of() : criteria;
        this.requirements = requirements == null ? new String[0][] : requirements;
    }

    public String[][] getRequirements() {
        if (holder == null) return requirements;
        return holder.getRequirements();
    }


    public static Advancement mcc$of(net.minecraft.advancements.Advancement holder) {
        return holder == null ? null : new Advancement(holder);
    }

    public net.minecraft.advancements.Advancement mcc$modern() {
        return holder;
    }

    public ResourceLocation getId() {
        if (holder == null) return id;
        return new ResourceLocation(holder.getId().getNamespace(), holder.getId().getPath());
    }

    public Advancement getParent() {
        if (holder == null) return parent;
        return mcc$of(holder.getParent());
    }

    /** The advancements whose parent this is: 1.12 kept them on the advancement, 1.21 on the server's advancement tree. */
    public Iterable<Advancement> getChildren() {
        java.util.List<Advancement> out = new java.util.ArrayList<>();
        var server = net.minecraftforge.server.ServerLifecycleHooks.getCurrentServer();
        if (holder == null || server == null) return out;
        for (var child : holder.getChildren()) out.add(mcc$of(child));
        return out;
    }

    /** The criteria by name (each names its modern trigger). */
    public java.util.Map<String, Criterion> getCriteria() {
        if (holder == null) return criteria;
        java.util.Map<String, Criterion> out = new java.util.LinkedHashMap<>();
        holder.getCriteria().forEach((name, c) -> out.put(name, Criterion.mcc$of(c)));
        return out;
    }

    public AdvancementRewards getRewards() {
        if (holder == null) return rewards;
        return new AdvancementRewards(holder.getRewards());
    }

    public int getRequirementCount() {
        if (holder == null) return requirements.length;
        return holder.getRequirements().length;
    }

    public legacyconnector.v1_12_2.net.minecraft.util.text.ITextComponent getDisplayText() {
        if (holder == null) {
            return new legacyconnector.v1_12_2.net.minecraft.util.text.TextComponentString(display != null && display.getTitle() != null
                    ? display.getTitle().getUnformattedText() : String.valueOf(id));
        }
        return new legacyconnector.v1_12_2.net.minecraft.util.text.TextComponentString(holder.getChatComponent().getString());
    }

    /** How it shows in the advancements screen (null for a hidden-root or recipe advancement without display). */
    public DisplayInfo getDisplay() {
        if (holder == null) return display;
        DisplayInfo own = org.kylepitcock.legacyconnector.v1_12_2.advancement.BuiltAdvancements1122.display(holder.getId().toString());
        if (own != null) return own;
        return DisplayInfo.mcc$of(holder.getDisplay());
    }

    /**
     * 1.12's advancement builder: parent, display, rewards, criteria and requirements, before the advancement is made. Mods build them in code or read
     * them from 1.12 JSON ({@link AdvancementManager#GSON}); the layer gives the ones the game is loading as views of their files and loads the ones a mod
     * puts in their place (the coremod hook "advancements about to be built") as converted 1.12 advancements.
     */
    public static class Builder {
        private ResourceLocation parentId;
        private Advancement parent;
        private final DisplayInfo display;
        private final AdvancementRewards rewards;
        private java.util.Map<String, Criterion> criteria;
        private final String[][] requirements;
        /** The 1.12 JSON this builder was read from, or null. */
        private com.google.gson.JsonObject mcc$source;
        /** The (modern) file this builder is a view of, while the game loads it, or null. */
        private com.google.gson.JsonElement mcc$file;

        public Builder(ResourceLocation parentIdIn, DisplayInfo displayIn, AdvancementRewards rewardsIn, java.util.Map<String, Criterion> criteriaIn,
                String[][] requirementsIn) {
            this.parentId = parentIdIn;
            this.display = displayIn;
            this.rewards = rewardsIn == null ? AdvancementRewards.EMPTY : rewardsIn;
            this.criteria = criteriaIn;
            this.requirements = requirementsIn;
        }

        /** A builder of 1.12 JSON (its parts are read when asked). */
        public static Builder mcc$read(com.google.gson.JsonObject json) {
            ResourceLocation parent = json.has("parent") && json.get("parent").isJsonPrimitive() ? new ResourceLocation(json.get("parent").getAsString()) : null;
            Builder b = new Builder(parent, null, AdvancementRewards.EMPTY, null, null);
            b.mcc$source = json;
            return b;
        }

        /** The view of a file the game is loading (modern JSON). */
        public static Builder mcc$view(com.google.gson.JsonElement file) {
            ResourceLocation parent = null;
            if (file != null && file.isJsonObject() && file.getAsJsonObject().has("parent") && file.getAsJsonObject().get("parent").isJsonPrimitive()) {
                parent = new ResourceLocation(file.getAsJsonObject().get("parent").getAsString());
            }
            Builder b = new Builder(parent, null, AdvancementRewards.EMPTY, null, null);
            b.mcc$file = file;
            return b;
        }

        public static Builder deserialize(com.google.gson.JsonObject json, com.google.gson.JsonDeserializationContext context) {
            return mcc$read(json);
        }

        /** Looks the parent up by its id: false when it has a parent id that names nothing. */
        public boolean resolveParent(java.util.function.Function<ResourceLocation, Advancement> lookup) {
            if (parentId == null) return true;
            if (parent == null) parent = lookup.apply(parentId);
            return parent != null;
        }

        public Advancement build(ResourceLocation id) {
            return new Advancement(id, parent, display, rewards, getCriteria(), requirements);
        }

        /** The criteria by name: a mod's own, or read from the 1.12 JSON through the triggers' deserializers. */
        public java.util.Map<String, Criterion> getCriteria() {
            if (criteria != null) return criteria;
            java.util.Map<String, Criterion> out = new java.util.LinkedHashMap<>();
            com.google.gson.JsonObject json = mcc$source != null ? mcc$source : mcc$file != null && mcc$file.isJsonObject() ? mcc$file.getAsJsonObject() : null;
            if (json != null && json.has("criteria") && json.get("criteria").isJsonObject()) {
                for (var e : json.getAsJsonObject("criteria").entrySet()) {
                    if (!e.getValue().isJsonObject()) continue;
                    var c = e.getValue().getAsJsonObject();
                    String trigger = c.has("trigger") ? c.get("trigger").getAsString() : "impossible";
                    ICriterionInstance instance = null;
                    var known = CriteriaTriggers.get(new ResourceLocation(trigger));
                    if (known != null && mcc$source != null) {
                        try {
                            instance = known.deserializeInstance(c.has("conditions") ? c.getAsJsonObject("conditions") : new com.google.gson.JsonObject(), null);
                        } catch (RuntimeException ignored) {
                            // a condition the trigger cannot read: the criterion keeps its trigger only
                        }
                    }
                    out.put(e.getKey(), new Criterion(instance != null ? instance
                            : new legacyconnector.v1_12_2.net.minecraft.advancements.critereon.AbstractCriterionInstance(new ResourceLocation(trigger))));
                }
            }
            criteria = out;
            return out;
        }

        public ResourceLocation mcc$parentId() {
            return parentId != null ? parentId : parent == null ? null : parent.getId();
        }

        public DisplayInfo mcc$display() {
            return display;
        }

        public AdvancementRewards mcc$rewards() {
            return rewards;
        }

        public String[][] mcc$requirements() {
            return requirements;
        }

        /** The criteria a mod gave the constructor (null for a builder of JSON). */
        public java.util.Map<String, Criterion> mcc$givenCriteria() {
            return mcc$source != null || mcc$file != null ? null : criteria;
        }

        public com.google.gson.JsonObject mcc$source() {
            return mcc$source;
        }

        public com.google.gson.JsonElement mcc$file() {
            return mcc$file;
        }

        @Override
        public String toString() {
            return "Task Advancement{parentId=" + mcc$parentId() + ", display=" + display + ", rewards=" + rewards + ", criteria=" + criteria + '}';
        }
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof Advancement a && java.util.Objects.equals(a.getId(), getId());
    }

    @Override
    public int hashCode() {
        return java.util.Objects.hashCode(getId());
    }

    @Override
    public String toString() {
        return "SimpleAdvancement{id=" + getId() + '}';
    }
}
