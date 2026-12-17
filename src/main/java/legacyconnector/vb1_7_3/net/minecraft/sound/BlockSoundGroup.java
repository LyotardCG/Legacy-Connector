package legacyconnector.vb1_7_3.net.minecraft.sound;

/** Beta 1.7.3 {@code StepSound}: a sound name ("stone", "wood", "cloth", ...) with volume and pitch. */
public class BlockSoundGroup {
    public final String soundName;
    public final float volume;
    public final float pitch;

    public BlockSoundGroup(String soundName, float volume, float pitch) {
        this.soundName = soundName;
        this.volume = volume;
        this.pitch = pitch;
    }

    public float getVolume() {
        return volume;
    }

    public float getPitch() {
        return pitch;
    }

    public String getBreakSound() {
        return "step." + soundName;
    }

    public String getSound() {
        return "step." + soundName;
    }

    /** The modern sound type this group sounds like. */
    public net.minecraft.world.level.block.SoundType mcc$modern() {
        net.minecraft.world.level.block.SoundType base = mcc$named();
        if (volume == base.getVolume() && pitch == base.getPitch()) return base;
        // a mod's own volume or pitch is kept (volume 0 was silent to walk on)
        return MCC_SCALED.computeIfAbsent(java.util.List.of(base, volume, pitch), k -> new net.minecraft.world.level.block.SoundType(volume, pitch,
                base.getBreakSound(), base.getStepSound(), base.getPlaceSound(), base.getHitSound(), base.getFallSound()));
    }

    private static final java.util.Map<java.util.List<Object>, net.minecraft.world.level.block.SoundType> MCC_SCALED = new java.util.concurrent.ConcurrentHashMap<>();

    private net.minecraft.world.level.block.SoundType mcc$named() {
        String s = getBreakSound();
        if (s.equals("random.glass")) return net.minecraft.world.level.block.SoundType.GLASS;
        return switch (soundName) {
            case "wood" -> net.minecraft.world.level.block.SoundType.WOOD;
            case "gravel" -> net.minecraft.world.level.block.SoundType.GRAVEL;
            case "grass" -> net.minecraft.world.level.block.SoundType.GRASS;
            case "cloth" -> net.minecraft.world.level.block.SoundType.WOOL;
            case "sand" -> net.minecraft.world.level.block.SoundType.SAND;
            default -> pitch > 1.2F ? net.minecraft.world.level.block.SoundType.METAL : net.minecraft.world.level.block.SoundType.STONE;
        };
    }
}
