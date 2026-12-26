package org.kylebeep.legacyconnector.mixin;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Options;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.OptionsSubScreen;
import net.minecraft.client.gui.screens.options.SkinCustomizationScreen;
import net.minecraft.network.chat.Component;
import org.kylebeep.legacyconnector.v1_16_5.client.CycleOption1165;
import org.kylebeep.legacyconnector.v1_18_2.client.PlacedOption1182;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * Up to 1.18.2 {@code SkinCustomizationScreen.init} placed its buttons itself, two in a row, counting them in its first variable; mods add a button of their
 * own after the main hand's and count it there. 1.21.1 puts the buttons into a scrolling list ({@code addOptions}) and has no such method.
 * {@link #lc$legacyInit} is the old method over the buttons 1.21.1 made: the old calls in the old order with the count in the old place (adding a button does
 * nothing there, the list holds it). Translation moves the mods' hooks into it ({@code S} rows of {@code forward/1.20.1/mixin-targets.tsv}), and what a hook
 * adds to the screen becomes the next button of the list, the place the old count gave it. Applied before mods' mixins.
 */
@Mixin(value = SkinCustomizationScreen.class, priority = 100)
public abstract class SkinScreenInitLegacy1182Mixin extends OptionsSubScreen {
    @Unique
    private List<AbstractWidget> lc$made;

    private SkinScreenInitLegacy1182Mixin(Screen last, Options options, Component title) {
        super(last, options, title);
    }

    /** The old calls' {@code Screen.addButton}: 1.21.1's list holds the button. */
    @Unique
    protected AbstractWidget addButton(AbstractWidget button) {
        return button;
    }

    /** The count must stay the first variable: hooks name it by its place. */
    @Unique
    public void lc$legacyInit() {
        int i = 0;
        for (AbstractWidget part : this.lc$made.subList(0, this.lc$made.size() - 1)) {
            this.addButton(part);
            ++i;
        }
        CycleOption1165 mainHand = new PlacedOption1182(this.lc$made.get(this.lc$made.size() - 1));
        this.addButton(mainHand.createButton(this.options, this.width / 2 - 155 + i % 2 * 160, this.height / 6 + 24 * (i >> 1), 150));
        ++i;
        if (i % 2 == 1) ++i;
    }

    @ModifyArg(method = "addOptions", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/components/OptionsList;addSmall(Ljava/util/List;)V"))
    private List<AbstractWidget> lc$withOldHooks(List<AbstractWidget> buttons) {
        if (buttons.isEmpty()) return buttons;
        int before = this.children().size();
        this.lc$made = buttons;
        try {
            this.lc$legacyInit();
        } finally {
            this.lc$made = null;
        }
        List<GuiEventListener> added = new ArrayList<>(this.children().subList(before, this.children().size()));
        List<AbstractWidget> all = new ArrayList<>(buttons);
        for (GuiEventListener widget : added) {
            if (!(widget instanceof AbstractWidget button)) continue;
            this.removeWidget(button);
            all.add(button);
        }
        return all.size() == buttons.size() ? buttons : all;
    }
}
