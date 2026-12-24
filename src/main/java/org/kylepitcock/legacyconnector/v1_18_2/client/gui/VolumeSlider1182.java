package org.kylepitcock.legacyconnector.v1_18_2.client.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;

/**
 * 1.18.2's {@code VolumeSlider} (1.19 replaced the option sliders with {@code OptionInstance} widgets): one sound category's volume, labelled
 * "Category: N%" (or OFF), saved to the options on every change, as 1.18.2 did.
 */
public class VolumeSlider1182 extends AbstractSliderButton {
    private final Minecraft minecraft;
    private final SoundSource category;

    public VolumeSlider1182(Minecraft minecraft, int x, int y, SoundSource category, int width) {
        super(x, y, width, 20, CommonComponents.EMPTY, minecraft.options.getSoundSourceVolume(category));
        this.minecraft = minecraft;
        this.category = category;
        updateMessage();
    }

    @Override
    protected void updateMessage() {
        Component value = (float) this.value == 0.0F ? CommonComponents.OPTION_OFF : Component.literal((int) (this.value * 100.0D) + "%");
        setMessage(Component.translatable("soundCategory." + category.getName()).append(": ").append(value));
    }

    @Override
    protected void applyValue() {
        minecraft.options.getSoundSourceOptionInstance(category).set(this.value);
        minecraft.options.save();
    }
}
