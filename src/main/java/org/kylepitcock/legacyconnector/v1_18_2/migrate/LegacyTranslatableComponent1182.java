package org.kylepitcock.legacyconnector.v1_18_2.migrate;

import net.minecraft.network.chat.contents.TranslatableContents;

/**
 * Minecraft 1.18.2's {@code TranslatableComponent} ({@code new TranslatableComponent("key", args...)}; 1.19 has {@code Component.translatable}). Forward
 * stage B renames the class to this one: a 1.21.1 component with {@link TranslatableContents} (no fallback), as {@code Component.translatable(key, args)}.
 */
public class LegacyTranslatableComponent1182 extends LegacyBaseComponent1182 {
    private static final Object[] NO_ARGS = new Object[0];

    public LegacyTranslatableComponent1182(String key) {
        this(key, NO_ARGS);
    }

    public LegacyTranslatableComponent1182(String key, Object... args) {
        super(new TranslatableContents(key, null, args == null ? NO_ARGS : args));
    }

    /** {@code TranslatableComponent.getKey()}. */
    public String getKey() {
        return ((TranslatableContents) getContents()).getKey();
    }

    /** {@code TranslatableComponent.getArgs()}. */
    public Object[] getArgs() {
        return ((TranslatableContents) getContents()).getArgs();
    }

    /**
     * 1.16-1.18's {@code decomposedParts}: the translation split into its literal pieces and arguments, as the last {@link #decompose()} left it (empty
     * before the first, as then).
     */
    public java.util.List<net.minecraft.network.chat.FormattedText> decomposedParts = new java.util.ArrayList<>();

    /** 1.16-1.18's {@code decompose()}: splits the translation in the current language (1.21.1 does the same, privately) into {@link #decomposedParts}. */
    @SuppressWarnings("unchecked")
    public void decompose() {
        try {
            java.lang.reflect.Method m = TranslatableContents.class.getDeclaredMethod("decompose");
            m.setAccessible(true);
            m.invoke(getContents());
            java.lang.reflect.Field f = TranslatableContents.class.getDeclaredField("decomposedParts");
            f.setAccessible(true);
            decomposedParts = new java.util.ArrayList<>((java.util.List<net.minecraft.network.chat.FormattedText>) f.get(getContents()));
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("TranslatableContents has no decompose()/decomposedParts", e);
        }
    }

    /** 1.18.2's {@code plainCopy()} answered the component's own class. */
    @Override
    public LegacyTranslatableComponent1182 plainCopy() {
        return new LegacyTranslatableComponent1182(getKey(), getArgs());
    }
}
