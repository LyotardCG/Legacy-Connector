package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import java.util.AbstractMap;
import java.util.AbstractSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;

/**
 * The active-effects map of a living entity as 1.20.1 code reads it: keyed by {@link MobEffect}. 1.21.1 keys it by {@code Holder<MobEffect>}; a mod that iterates the
 * keys ({@code for (MobEffect e : getActiveEffectsMap().keySet())}, or a mixin's {@code @Shadow activeEffects}) died with a ClassCastException. The view writes
 * through to the real map.
 */
public final class EffectMapView1201 extends AbstractMap<MobEffect, MobEffectInstance> {
    private final Map<Holder<MobEffect>, MobEffectInstance> backing;

    private EffectMapView1201(Map<Holder<MobEffect>, MobEffectInstance> backing) {
        this.backing = backing;
    }

    /** The view of a real map ({@code Map<Holder<MobEffect>, MobEffectInstance>}, passed as a raw map: the generic types are erased in the callers). */
    @SuppressWarnings("unchecked")
    public static Map<MobEffect, MobEffectInstance> of(Map<?, ?> real) {
        if (real == null) return null;
        return new EffectMapView1201((Map<Holder<MobEffect>, MobEffectInstance>) real);
    }

    public static Map<MobEffect, MobEffectInstance> of(net.minecraft.world.entity.LivingEntity e) {
        return of(e.getActiveEffectsMap());
    }

    private static Holder<MobEffect> holder(Object effect) {
        return effect instanceof MobEffect m ? BuiltInRegistries.MOB_EFFECT.wrapAsHolder(m) : null;
    }

    @Override public int size() { return backing.size(); }
    @Override public boolean containsKey(Object key) { Holder<MobEffect> h = holder(key); return h != null && backing.containsKey(h); }
    @Override public MobEffectInstance get(Object key) { Holder<MobEffect> h = holder(key); return h == null ? null : backing.get(h); }
    @Override public MobEffectInstance put(MobEffect key, MobEffectInstance value) { return backing.put(holder(key), value); }
    @Override public MobEffectInstance remove(Object key) { Holder<MobEffect> h = holder(key); return h == null ? null : backing.remove(h); }
    @Override public void clear() { backing.clear(); }

    @Override
    public Set<Entry<MobEffect, MobEffectInstance>> entrySet() {
        return new AbstractSet<>() {
            @Override public int size() { return backing.size(); }
            @Override public Iterator<Entry<MobEffect, MobEffectInstance>> iterator() {
                Iterator<Entry<Holder<MobEffect>, MobEffectInstance>> it = backing.entrySet().iterator();
                return new Iterator<>() {
                    @Override public boolean hasNext() { return it.hasNext(); }
                    @Override public Entry<MobEffect, MobEffectInstance> next() {
                        Entry<Holder<MobEffect>, MobEffectInstance> e = it.next();
                        return new Entry<>() {
                            @Override public MobEffect getKey() { return e.getKey().value(); }
                            @Override public MobEffectInstance getValue() { return e.getValue(); }
                            @Override public MobEffectInstance setValue(MobEffectInstance v) { return e.setValue(v); }
                        };
                    }
                    @Override public void remove() { it.remove(); }
                };
            }
        };
    }
}
