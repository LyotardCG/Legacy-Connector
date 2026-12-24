package org.kylepitcock.legacyconnector.v1_16_5.client.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;

/**
 * Minecraft 1.16's {@code VolumeSlider} (MCP {@code SoundSlider}; 1.19 made the volume an {@code OptionInstance} and dropped the widget): the slider
 * of one sound source's volume. Forward stage A1 renames the class here, so mods that add their own volume sliders keep them. Moving it sets the
 * source's volume option and saves the options; the label is the source's name and the percentage (or "OFF"), as in 1.16.
 */
public class VolumeSlider1165 extends AbstractSliderButton {
    private final SoundSource source;

    public VolumeSlider1165(Minecraft minecraft, int x, int y, SoundSource source, int width) {
        super(x, y, width, 20, Component.empty(), minecraft.options.getSoundSourceVolume(source));
        this.source = source;
        updateMessage();
    }

    @Override
    protected void updateMessage() {
        Component name = Component.translatable("soundCategory." + source.getName());
        Component amount = value == 0.0 ? CommonComponents.OPTION_OFF : Component.literal((int) (value * 100.0) + "%");
        setMessage(CommonComponents.optionNameValue(name, amount));
    }

    @Override
    protected void applyValue() {
        Options options = Minecraft.getInstance().options;
        options.getSoundSourceOptionInstance(source).set(value);
        options.save();
    }
}
