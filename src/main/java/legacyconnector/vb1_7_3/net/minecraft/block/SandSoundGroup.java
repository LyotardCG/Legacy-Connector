package legacyconnector.vb1_7_3.net.minecraft.block;

import legacyconnector.vb1_7_3.net.minecraft.sound.BlockSoundGroup;

/** Sand's sounds (MCP {@code StepSoundSand}): steps of its own name, broken with the sound of gravel. Package private in Beta; mods had no packages. */
public class SandSoundGroup extends BlockSoundGroup {
    public SandSoundGroup(String soundName, float volume, float pitch) {
        super(soundName, volume, pitch);
    }

    @Override
    public String getBreakSound() {
        return "step.gravel";
    }
}
