package testmod1122;

import legacyconnector.v1_12_2.net.minecraft.client.audio.MusicTicker;
import legacyconnector.v1_12_2.net.minecraft.world.DimensionType;
import legacyconnector.v1_12_2.net.minecraft.world.WorldProvider;
import legacyconnector.v1_12_2.net.minecraft.world.WorldProviderHell;

/** A mod's dimensions where water evaporates, or with music of their own. */
public final class HotProviders1122 {
    /** Its init() needs the world first, as most do. */
    public static class Desert extends WorldProvider {
        @Override public DimensionType getDimensionType() { return null; }

        @Override public void init() {
            if (world.hashCode() == 0) return;
            this.doesWaterVaporize = true;
        }
    }

    public static class Below extends WorldProviderHell {
        @Override public void init() {
            super.init();
            this.nether = true;
        }
    }

    public static class Plain extends WorldProvider {
        public MusicTicker.MusicType music;
        @Override public DimensionType getDimensionType() { return null; }
        @Override public MusicTicker.MusicType getMusicType() { return music; }
        public Plain hot() { this.doesWaterVaporize = true; return this; }
    }

    private HotProviders1122() { }
}
