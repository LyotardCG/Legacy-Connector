package org.kylebeep.legacyconnector.vb1_7_3;

import java.util.EnumMap;
import java.util.Map;
import java.util.WeakHashMap;
import legacyconnector.vb1_7_3.net.minecraft.src.forge.ISpecialArmor;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.damagesource.DamageContainer;
import net.neoforged.neoforge.event.entity.living.ArmorHurtEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/**
 * Beta Forge's {@code ISpecialArmor} on the armour step of a native hit. Every worn piece that has a rule is asked once and takes its half
 * hearts off; the game's own armour rule (reduction and wear) follows only when all of them allow it. The native step wears the armour before
 * the reduction is asked for, so that wear is held back until the pieces have answered.
 */
public final class SpecialArmorB173 {
    private static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger("LegacyConnector/b1.7.3");
    private static final java.util.Set<Class<?>> FAILED = java.util.concurrent.ConcurrentHashMap.newKeySet();
    private static final Map<ServerPlayer, Map<EquipmentSlot, Float>> WEAR = new WeakHashMap<>();
    private static boolean installed;

    private SpecialArmorB173() {}

    /** After the items exist: nothing listens when no mod has such armour. */
    static synchronized void install() {
        if (installed || ContentB173.items().stream().noneMatch(ISpecialArmor.class::isInstance)) return;
        installed = true;
        var bus = net.neoforged.neoforge.common.NeoForge.EVENT_BUS;
        bus.addListener((LivingIncomingDamageEvent event) -> {
            if (!(event.getEntity() instanceof ServerPlayer player) || !wearsSpecial(player)) return;
            // Beta sent every hurt through the armour; what kills the invulnerable (the void, /kill) had no such rule to pass
            if (event.getSource().is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
            WEAR.remove(player); // of a hit that ended before its armour step
            event.addReductionModifier(DamageContainer.Reduction.ARMOR, (container, ordinary) -> reduction(player, container.getNewDamage(), ordinary));
        });
        bus.addListener((ArmorHurtEvent event) -> {
            if (!(event.getEntity() instanceof ServerPlayer player) || !wearsSpecial(player)) return;
            // one hit may wear twice: something falling on the head wears the helmet before the armour step
            var held = WEAR.computeIfAbsent(player, key -> new EnumMap<>(EquipmentSlot.class));
            for (var slot : event.getArmorMap().keySet()) {
                held.merge(slot, event.getNewDamage(slot), Float::sum);
                event.setNewDamage(slot, 0F);
            }
        });
    }

    private static ISpecialArmor special(ItemStack stack) {
        if (stack.isEmpty()) return null;
        var legacy = StacksB173.toLegacy(stack);
        return legacy != null && legacy.getItem() instanceof ISpecialArmor armor ? armor : null;
    }

    private static boolean wearsSpecial(ServerPlayer player) {
        for (var stack : player.getInventory().armor) if (special(stack) != null) return true;
        return false;
    }

    /** What the pieces leave of a hit: what they take off, and whether the ordinary rule follows. */
    record Answer(int removed, boolean ordinary) {}

    static Answer ask(Iterable<ISpecialArmor> pieces, legacyconnector.vb1_7_3.net.minecraft.entity.player.PlayerEntity player, int damage) {
        int left = damage;
        boolean ordinary = true;
        for (var piece : pieces) {
            try {
                var answer = piece.getProperties(player, damage, left);
                if (answer == null) continue;
                left -= answer.damageRemove;
                ordinary &= answer.allowRegularComputation;
            } catch (RuntimeException | LinkageError error) {
                if (FAILED.add(piece.getClass())) LOG.warn("Beta armour rule of {} failed (logged once)", piece.getClass().getName(), error);
            }
        }
        return new Answer(damage - Math.max(0, left), ordinary);
    }

    private static float reduction(ServerPlayer player, float damage, float ordinary) {
        var wear = WEAR.remove(player);
        if (damage <= 0) return ordinary;
        Answer answer;
        try (var views = EntityViewsB173.callbackScope()) {
            var view = (PlayerViewB173) EntityViewsB173.wrap(player);
            var pieces = new java.util.ArrayList<ISpecialArmor>();
            for (var stack : player.getInventory().armor) {
                var piece = special(stack);
                if (piece != null) pieces.add(piece);
            }
            try (var context = legacyconnector.vb1_7_3.net.minecraft.client.Minecraft.mcc$context(view.world, view)) {
                answer = ask(pieces, view, net.minecraft.util.Mth.ceil(damage)); // Beta's damage was whole half hearts
                view.writeBack();
            }
        } finally {
            EntityViewsB173.flush();
            BlockEntityViewsB173.flush();
        }
        if (!answer.ordinary()) return Math.min(damage, answer.removed());
        if (wear != null) wear.forEach((slot, amount) -> {
            var stack = player.getItemBySlot(slot);
            if (!stack.isEmpty() && amount > 0) stack.hurtAndBreak(amount.intValue(), player, slot);
        });
        return Math.min(damage, answer.removed() + ordinary * Math.max(0F, 1F - answer.removed() / damage));
    }
}
