package org.kylebeep.legacyconnector.core;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

/** A tooltip a legacy handler edited as a list of strings, put back into the modern one. */
public final class TooltipLines {
    private TooltipLines() {}

    /**
     * The edited lines as components. A line the handler left alone keeps its component (colours, translations). The name line a handler rewrote keeps
     * the name's style (the rarity colour), and every other new line is grey: 1.7.10 and 1.12.2 gave the lines those colours after the event, and a
     * formatting code in the line still wins.
     */
    public static List<Component> merge(List<Component> shown, List<String> before, List<String> after, Function<String, Component> text) {
        List<Component> out = new ArrayList<>();
        int from = 0;
        for (int i = 0; i < after.size(); i++) {
            String line = String.valueOf(after.get(i));
            int at = from;
            while (at < before.size() && !before.get(at).equals(line)) at++;
            if (at < before.size()) {
                out.add(shown.get(at));
                from = at + 1;
            } else if (i == 0 && !shown.isEmpty()) {
                out.add(Component.empty().append(text.apply(line)).withStyle(shown.get(0).getStyle()));
            } else {
                out.add(Component.empty().append(text.apply(line)).withStyle(ChatFormatting.GRAY));
            }
        }
        return out;
    }
}
