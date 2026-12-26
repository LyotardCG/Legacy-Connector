package org.kylebeep.legacyconnector.v1_20_1.migrate;

import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

/**
 * The arguments of a call as a legacy {@code @ModifyArgs} handler knows them, over the ones 1.21.1 makes the call with ({@code W} rows of
 * mixin-targets.tsv, {@code CallShape1201}): an old argument the new call still takes is read and written there, one made from the new ones (1.16's pose
 * stack of a chunk layer) is only handed over, so writing it changes nothing in the call.
 */
public final class OldArgs1201 extends Args {
    private final Args now;
    private final int[] places;

    private OldArgs1201(Args now, int[] places, Object[] made) {
        super(made);
        this.now = now;
        this.places = places;
    }

    /** {@code places}: per old argument its index in the new call, -1 for one of {@code made} (same length); comma separated. */
    public static Args of(Args now, String places, Object[] made) {
        String[] parts = places.split(",");
        int[] at = new int[parts.length];
        for (int i = 0; i < at.length; i++) at[i] = Integer.parseInt(parts[i]);
        return new OldArgs1201(now, at, made);
    }

    @Override
    public <T> T get(int index) {
        return places[index] >= 0 ? now.get(places[index]) : super.get(index);
    }

    @Override
    public <T> void set(int index, T value) {
        if (places[index] >= 0) now.set(places[index], value);
        else values[index] = value;
    }

    @Override
    public void setAll(Object... all) {
        if (all.length != places.length) throw new IllegalArgumentException(all.length + " values for " + places.length + " arguments");
        for (int i = 0; i < all.length; i++) set(i, all[i]);
    }
}
