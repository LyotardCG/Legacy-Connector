package org.kylepitcock.legacyconnector.v1_7_10.bridge;

import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.ints.IntList;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.FireworkExplosion;
import net.minecraft.world.item.component.Fireworks;

/**
 * The legacy NBT of vanilla fireworks. A firework star's shape is the tag {@code Explosion} ({@code Type}, {@code Colors}, {@code FadeColors},
 * {@code Flicker}, {@code Trail}) and a rocket's is {@code Fireworks} ({@code Flight}, {@code Explosions}): the same format in 1.4.7 to 1.12.2, which
 * mods' recipes and renderers read and write. The modern stack keeps them in the {@code firework_explosion} and {@code fireworks} components, so a
 * legacy tag view shows them as those keys and a tag written back turns into the components again (the keys never land in the custom data).
 */
public final class FireworkTags {
    private static final String EXPLOSION = "Explosion";
    private static final String FIREWORKS = "Fireworks";

    private FireworkTags() {}

    /** The legacy keys of a vanilla firework star or rocket, or null when the stack is neither or has no shape. */
    public static CompoundTag mirror(ItemStack stack) {
        if (stack.isEmpty()) return null;
        if (stack.is(Items.FIREWORK_STAR)) {
            FireworkExplosion e = stack.get(DataComponents.FIREWORK_EXPLOSION);
            if (e == null) return null;
            CompoundTag out = new CompoundTag();
            out.put(EXPLOSION, explosionTag(e));
            return out;
        }
        if (stack.is(Items.FIREWORK_ROCKET)) {
            Fireworks f = stack.get(DataComponents.FIREWORKS);
            if (f == null) return null;
            CompoundTag fw = new CompoundTag();
            fw.putByte("Flight", (byte) f.flightDuration());
            ListTag list = new ListTag();
            for (FireworkExplosion e : f.explosions()) list.add(explosionTag(e));
            fw.put("Explosions", list);
            CompoundTag out = new CompoundTag();
            out.put(FIREWORKS, fw);
            return out;
        }
        return null;
    }

    /**
     * Applies the firework keys of a legacy tag to the stack's components and returns the tag without them (the same tag when it had none and the
     * stack is no firework). A key that is absent removes the component: a tag assigned whole replaces the stack's data.
     */
    public static CompoundTag takeFrom(ItemStack stack, CompoundTag raw) {
        boolean star = stack.is(Items.FIREWORK_STAR);
        boolean rocket = stack.is(Items.FIREWORK_ROCKET);
        if (!star && !rocket) return raw;
        if (star) {
            if (raw.contains(EXPLOSION, Tag.TAG_COMPOUND)) stack.set(DataComponents.FIREWORK_EXPLOSION, explosion(raw.getCompound(EXPLOSION)));
            else stack.remove(DataComponents.FIREWORK_EXPLOSION);
        } else {
            if (raw.contains(FIREWORKS, Tag.TAG_COMPOUND)) {
                CompoundTag fw = raw.getCompound(FIREWORKS);
                List<FireworkExplosion> list = new ArrayList<>();
                ListTag tags = fw.getList("Explosions", Tag.TAG_COMPOUND);
                for (int i = 0; i < tags.size() && i < Fireworks.MAX_EXPLOSIONS; i++) list.add(explosion(tags.getCompound(i)));
                stack.set(DataComponents.FIREWORKS, new Fireworks(Math.max(0, Math.min(255, fw.getByte("Flight") & 0xFF)), list));
            } else stack.remove(DataComponents.FIREWORKS);
        }
        if (!raw.contains(EXPLOSION) && !raw.contains(FIREWORKS)) return raw;
        CompoundTag copy = raw.copy();
        copy.remove(EXPLOSION);
        copy.remove(FIREWORKS);
        return copy;
    }

    private static CompoundTag explosionTag(FireworkExplosion e) {
        CompoundTag t = new CompoundTag();
        t.putByte("Type", (byte) e.shape().getId());
        t.putIntArray("Colors", e.colors().toIntArray());
        if (!e.fadeColors().isEmpty()) t.putIntArray("FadeColors", e.fadeColors().toIntArray());
        t.putByte("Flicker", (byte) (e.hasTwinkle() ? 1 : 0));
        t.putByte("Trail", (byte) (e.hasTrail() ? 1 : 0));
        return t;
    }

    private static FireworkExplosion explosion(CompoundTag t) {
        IntList colors = new IntArrayList(t.getIntArray("Colors"));
        IntList fade = new IntArrayList(t.getIntArray("FadeColors"));
        return new FireworkExplosion(FireworkExplosion.Shape.byId(t.getByte("Type")), colors, fade, t.getBoolean("Trail"), t.getBoolean("Flicker"));
    }
}
