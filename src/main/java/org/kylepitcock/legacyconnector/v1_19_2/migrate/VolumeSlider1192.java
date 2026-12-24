package org.kylepitcock.legacyconnector.v1_19_2.migrate;

import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;

/**
 * 1.19.2's {@code VolumeSlider(minecraft, x, y, source, width)} (removed in 1.19.3, whose sound options build their own sliders): a 20 pixel high slider
 * over the volume of one sound category, labelled "category: NN%" (or "OFF"), that sets and saves the option as it moves. Row: forward/1.19.2/mc-classes.tsv.
 */
public class VolumeSlider1192 extends AbstractSliderButton {
    private final SoundSource source;

    public VolumeSlider1192(Minecraft minecraft, int x, int y, SoundSource source, int width) {
        super(x, y, width, 20, CommonComponents.EMPTY, minecraft.options.getSoundSourceVolume(source));
        this.source = source;
        updateMessage();
    }

    @Override
    protected void updateMessage() {
        Component name = Component.translatable("soundCategory." + source.getName());
        setMessage(value == 0.0D ? Options.genericValueLabel(name, CommonComponents.OPTION_OFF)
                : Component.translatable("options.percent_value", name, (int) (value * 100.0D)));
    }

    @Override
    protected void applyValue() {
        Options options = Minecraft.getInstance().options;
        options.getSoundSourceOptionInstance(source).set(value);
        options.save();
    }
}
