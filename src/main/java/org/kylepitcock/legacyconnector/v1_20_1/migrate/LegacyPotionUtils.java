package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import com.mojang.datafixers.util.Pair;
import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;

/** Stands in for 1.20.1's {@code PotionUtils} (potions live in the {@code POTION_CONTENTS} component now). */
public final class LegacyPotionUtils {
    private LegacyPotionUtils() {}

    public static Potion getPotion(ItemStack stack) {
        return stack.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY).potion().map(h -> h.value()).orElse(Potions.WATER.value());
    }

    public static ItemStack setPotion(ItemStack stack, Potion potion) {
        PotionContents old = stack.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY);
        stack.set(DataComponents.POTION_CONTENTS, new PotionContents(java.util.Optional.of(net.minecraft.core.registries.BuiltInRegistries.POTION.wrapAsHolder(potion)),
                old.customColor(), old.customEffects()));
        return stack;
    }

    public static List<MobEffectInstance> getMobEffects(ItemStack stack) {
        List<MobEffectInstance> out = new java.util.ArrayList<>();
        stack.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY).getAllEffects().forEach(out::add);
        return out;
    }

    public static List<MobEffectInstance> getCustomEffects(ItemStack stack) {
        return stack.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY).customEffects();
    }

    public static int getColor(java.util.Collection<MobEffectInstance> effects) {
        return PotionContents.getColor(effects);
    }

    public static int getColor(ItemStack stack) {
        return stack.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY).getColor();
    }

    public static ItemStack setCustomEffects(ItemStack stack, java.util.Collection<MobEffectInstance> effects) {
        PotionContents old = stack.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY);
        stack.set(DataComponents.POTION_CONTENTS, new PotionContents(old.potion(), old.customColor(), List.copyOf(effects)));
        return stack;
    }

    public static int getColor(Potion potion) {
        return PotionContents.getColor(potion.getEffects());
    }

    /**
     * {@code PotionUtils.getPotion(CompoundTag)}: the {@code Potion} id of an item tag, water when absent. A stack's own tag view without the key
     * answers the stack's potion: {@code PotionUtils.setPotion(stack, ...)} keeps it in the potion component, which that view does not hold.
     */
    public static Potion getPotion(net.minecraft.nbt.CompoundTag tag) {
        if (tag != null && tag.contains("Potion", net.minecraft.nbt.Tag.TAG_STRING)) {
            net.minecraft.resources.ResourceLocation id = net.minecraft.resources.ResourceLocation.tryParse(tag.getString("Potion"));
            if (id != null && net.minecraft.core.registries.BuiltInRegistries.POTION.containsKey(id)) return org.kylepitcock.legacyconnector.core.host.HostRegistries.get(net.minecraft.core.registries.BuiltInRegistries.POTION, id);
        }
        if (tag instanceof LiveItemTag live) return getPotion(live.stack());
        return Potions.WATER.value();
    }

    /**
     * {@code PotionUtils.getCustomEffects(CompoundTag)}: the {@code CustomPotionEffects} list of an item tag. A stack's own tag view without the key
     * answers the stack's custom effects, which {@code PotionUtils.setCustomEffects(stack, ...)} keeps in the potion component (a mod naming its
     * arrow from {@code getCustomEffects(stack.getTag()).get(0)} found none).
     */
    public static List<MobEffectInstance> getCustomEffects(net.minecraft.nbt.CompoundTag tag) {
        List<MobEffectInstance> out = new java.util.ArrayList<>();
        if (tag != null && tag.contains("CustomPotionEffects", net.minecraft.nbt.Tag.TAG_LIST)) {
            var ops = MigrateContext.provider().createSerializationContext(net.minecraft.nbt.NbtOps.INSTANCE);
            for (net.minecraft.nbt.Tag t : tag.getList("CustomPotionEffects", net.minecraft.nbt.Tag.TAG_COMPOUND)) {
                MobEffectInstance.CODEC.parse(ops, t).result().ifPresent(out::add);
            }
        } else if (tag instanceof LiveItemTag live) {
            out.addAll(getCustomEffects(live.stack()));
        }
        return out;
    }

    public static List<MobEffectInstance> getAllEffects(net.minecraft.nbt.CompoundTag tag) {
        List<MobEffectInstance> out = new java.util.ArrayList<>(getPotion(tag).getEffects());
        out.addAll(getCustomEffects(tag));
        return out;
    }

    /**
     * 1.19.2's {@code PotionUtils.addPotionTooltip(ItemStack, List, float)} with its body, so a mod's injections into it apply as written (the loader keeps
     * mixins of this stand-in: {@code forward/1.20.1/stand-in-mixin-targets.tsv}). Its shape is theirs: the effect list's {@code isEmpty} is the first
     * {@code List.isEmpty} call, the attribute list's the second, and the {@code List} locals in scope there are the tooltip, the effects and the attribute
     * pairs, in that order. The lines are 1.21.1's ({@code PotionContents.addPotionTooltip}). When a translated mixin hooks it, the potion items' own
     * tooltips come here too ({@code PotionTooltipLegacy1201Mixin}).
     */
    public static void addPotionTooltip(ItemStack stack, List<net.minecraft.network.chat.Component> lines, float durationFactor) {
        List<MobEffectInstance> effects = getMobEffects(stack);
        List<Pair<Attribute, AttributeModifier>> attributes = com.google.common.collect.Lists.newArrayList();
        if (effects.isEmpty()) {
            lines.add(NO_EFFECT);
        } else {
            for (MobEffectInstance effect : effects) lines.add(effectLine(effect, durationFactor, attributes));
        }
        if (!attributes.isEmpty()) attributeLines(attributes, lines);
    }

    /** The tooltip of no effect ({@code PotionUtils.NO_EFFECT}). */
    private static final net.minecraft.network.chat.Component NO_EFFECT = net.minecraft.network.chat.Component.translatable("effect.none")
            .withStyle(net.minecraft.ChatFormatting.GRAY);

    /** The tick rate the potion items' tooltips go with (1.21.1 passes the level's; 1.20.1 had none): 20 outside them. */
    private static final ThreadLocal<float[]> TICK_RATE = ThreadLocal.withInitial(() -> new float[]{20.0f});

    /** One effect's line, as 1.21.1 writes it; its attribute modifiers, with the amplifier's amounts, are added to {@code attributes}. */
    private static net.minecraft.network.chat.Component effectLine(MobEffectInstance effect, float durationFactor, List<Pair<Attribute, AttributeModifier>> attributes) {
        net.minecraft.network.chat.MutableComponent line = net.minecraft.network.chat.Component.translatable(effect.getDescriptionId());
        net.minecraft.world.effect.MobEffect type = effect.getEffect().value();
        type.createModifiers(effect.getAmplifier(), (attribute, modifier) -> attributes.add(new Pair<>(attribute.value(), modifier)));
        if (effect.getAmplifier() > 0) {
            line = net.minecraft.network.chat.Component.translatable("potion.withAmplifier", line,
                    net.minecraft.network.chat.Component.translatable("potion.potency." + effect.getAmplifier()));
        }
        if (!effect.endsWithin(20)) {
            line = net.minecraft.network.chat.Component.translatable("potion.withDuration", line,
                    net.minecraft.world.effect.MobEffectUtil.formatDuration(effect, durationFactor, TICK_RATE.get()[0]));
        }
        return line.withStyle(type.getCategory().getTooltipFormatting());
    }

    /** The attribute block after the effects, as 1.21.1 writes it (its header, then NeoForge's attribute lines). */
    private static void attributeLines(List<Pair<Attribute, AttributeModifier>> attributes, List<net.minecraft.network.chat.Component> lines) {
        lines.add(net.minecraft.network.chat.CommonComponents.EMPTY);
        lines.add(net.minecraft.network.chat.Component.translatable("potion.whenDrank").withStyle(net.minecraft.ChatFormatting.DARK_PURPLE));
        List<Pair<net.minecraft.core.Holder<Attribute>, AttributeModifier>> held = new java.util.ArrayList<>(attributes.size());
        for (Pair<Attribute, AttributeModifier> p : attributes) {
            held.add(new Pair<>(net.minecraft.core.registries.BuiltInRegistries.ATTRIBUTE.wrapAsHolder(p.getFirst()), p.getSecond()));
        }
        net.neoforged.neoforge.common.util.AttributeUtil.addPotionTooltip(held, lines::add);
    }

    /** True when a translated mixin hooks the stack overload of {@code addPotionTooltip} (asked after this class's mixins applied). */
    private static volatile Boolean hookedStack;
    /** True when a translated mixin hooks the effect-list overload. */
    private static volatile Boolean hookedList;

    /**
     * A potion item's tooltip ({@code PotionItem}, {@code LingeringPotionItem}, {@code TippedArrowItem}): through the put-back the legacy mixins hook,
     * true when it wrote the lines; false when none hooks it (1.21.1's own path then runs unchanged).
     */
    public static boolean legacyTooltip(ItemStack stack, java.util.function.Consumer<net.minecraft.network.chat.Component> out, float durationFactor, float tickRate) {
        String self = "org/kylepitcock/legacyconnector/v1_20_1/migrate/LegacyPotionUtils";
        Boolean s = hookedStack;
        if (s == null) hookedStack = s = org.kylepitcock.legacyconnector.mixinplugin.LegacyHookTargets.hooked(self, "addPotionTooltip",
                "(Lnet/minecraft/world/item/ItemStack;Ljava/util/List;F)V");
        Boolean l = hookedList;
        if (l == null) hookedList = l = org.kylepitcock.legacyconnector.mixinplugin.LegacyHookTargets.hooked(self, "addPotionTooltip",
                "(Ljava/util/List;Ljava/util/List;F)V");
        if (!s && !l) return false;
        float[] rate = TICK_RATE.get();
        float before = rate[0];
        rate[0] = tickRate;
        try {
            List<net.minecraft.network.chat.Component> lines = new java.util.ArrayList<>();
            if (s) addPotionTooltip(stack, lines, durationFactor);
            else addPotionTooltip(getMobEffects(stack), lines, durationFactor);
            lines.forEach(out);
        } finally {
            rate[0] = before;
        }
        return true;
    }

    /** 1.20.1 {@code PotionUtils.getAllEffects(Potion, Collection)}: the potion's effects followed by the extra ones. */
    public static List<MobEffectInstance> getAllEffects(Potion potion, java.util.Collection<MobEffectInstance> extra) {
        List<MobEffectInstance> out = new java.util.ArrayList<>(potion.getEffects());
        out.addAll(extra);
        return out;
    }

    /**
     * 1.20.1's {@code PotionUtils.addPotionTooltip(List<MobEffectInstance>, List<Component>, float)} (the stack overload called it there) with its body and
     * 1.20.1's shape: the effect list's {@code isEmpty} first, the attribute list's second; the {@code List} locals are the effects, the tooltip and the
     * attribute pairs.
     */
    public static void addPotionTooltip(List<MobEffectInstance> effects, List<net.minecraft.network.chat.Component> lines, float durationFactor) {
        List<Pair<Attribute, AttributeModifier>> attributes = com.google.common.collect.Lists.newArrayList();
        if (effects.isEmpty()) {
            lines.add(NO_EFFECT);
        } else {
            for (MobEffectInstance effect : effects) lines.add(effectLine(effect, durationFactor, attributes));
        }
        if (!attributes.isEmpty()) attributeLines(attributes, lines);
    }
}
