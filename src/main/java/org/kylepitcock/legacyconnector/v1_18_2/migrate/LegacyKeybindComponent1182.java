package org.kylepitcock.legacyconnector.v1_18_2.migrate;

import net.minecraft.network.chat.contents.KeybindContents;

/** Minecraft 1.18.2's {@code KeybindComponent} ({@code new KeybindComponent("key.jump")}; 1.19 has {@code Component.keybind}). */
public class LegacyKeybindComponent1182 extends LegacyBaseComponent1182 {
    public LegacyKeybindComponent1182(String name) {
        super(new KeybindContents(name));
    }

    /** {@code KeybindComponent.getName()}. */
    public String getName() {
        return ((KeybindContents) getContents()).getName();
    }

    @Override
    public LegacyKeybindComponent1182 plainCopy() {
        return new LegacyKeybindComponent1182(getName());
    }
}
