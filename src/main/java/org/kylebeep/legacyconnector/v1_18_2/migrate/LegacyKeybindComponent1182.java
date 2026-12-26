package org.kylebeep.legacyconnector.v1_18_2.migrate;

import net.minecraft.network.chat.contents.KeybindContents;

/** Minecraft 1.18.2's {@code KeybindComponent} ({@code new KeybindComponent("key.jump")}; 1.19 has {@code Component.keybind}). */
public class LegacyKeybindComponent1182 extends LegacyBaseComponent1182 {
    public LegacyKeybindComponent1182(String name) {
        super(new org.kylebeep.legacyconnector.v1_19_2.migrate.KeyText1192(name));
    }

    /** {@code KeybindComponent.getName()}. */
    public String getName() {
        return ((KeybindContents) getContents()).getName();
    }

    /** 1.16-1.18's {@code getNestedComponent()}: the key's current name (the key mapping's on a client, the name itself without one). */
    public net.minecraft.network.chat.Component getNestedComponent() {
        var old = getContents() instanceof org.kylebeep.legacyconnector.v1_19_2.migrate.KeyText1192 text ? text.old() : null;
        if (old != null) return old;
        try {
            java.lang.reflect.Method m = KeybindContents.class.getDeclaredMethod("getNestedComponent");
            m.setAccessible(true);
            return (net.minecraft.network.chat.Component) m.invoke(getContents());
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("KeybindContents has no getNestedComponent()", e);
        }
    }

    @Override
    public LegacyKeybindComponent1182 plainCopy() {
        return new LegacyKeybindComponent1182(getName());
    }
}
