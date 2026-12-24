package org.kylepitcock.legacyconnector.v1_19_2.migrate;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.datafixers.util.Either;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.gui.screens.inventory.tooltip.DefaultTooltipPositioner;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.ClientHooks;
import net.neoforged.neoforge.client.event.RenderTooltipEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Forge 43's tooltip hooks and events (1.19.2 jars, forward stage C). 1.19.2 drew tooltips on a {@code PoseStack} and passed a fallback font
 * beside the tooltip's own; 1.21.1 draws on a {@code GuiGraphics}, has one font, and positions the tooltip through a positioner (vanilla's default,
 * which 1.19.2's placement was). Forge 43 took the caller's font first, then the item's tooltip font, then the fallback; 1.21.1 takes the item's font,
 * then the one given. So a caller's own font is handed over as is ({@link #fontFor}), and only the fallback goes through 1.21.1's choice.
 */
public final class Tooltips1192 {
    private Tooltips1192() {}

    /** {@code ForgeHooksClient.gatherTooltipComponents(stack, lines, mouseX, screenWidth, screenHeight, font, fallbackFont)}. */
    public static List<ClientTooltipComponent> gatherTooltipComponents(ItemStack stack, List<? extends FormattedText> lines, int mouseX, int screenWidth,
            int screenHeight, Font font, Font fallbackFont) {
        return gatherTooltipComponents(stack, lines, Optional.empty(), mouseX, screenWidth, screenHeight, font, fallbackFont);
    }

    /** {@code ForgeHooksClient.gatherTooltipComponents(stack, lines, image, mouseX, screenWidth, screenHeight, font, fallbackFont)}. */
    public static List<ClientTooltipComponent> gatherTooltipComponents(ItemStack stack, List<? extends FormattedText> lines,
            Optional<TooltipComponent> image, int mouseX, int screenWidth, int screenHeight, Font font, Font fallbackFont) {
        if (font == null || ClientHooks.getTooltipFont(stack, font) == font) {
            return ClientHooks.gatherTooltipComponents(stack, lines, image, mouseX, screenWidth, screenHeight, font != null ? font : fallbackFont);
        }
        // the caller's font, which 1.21.1's hook would replace by the item's: the hook's body (ClientHooks.gatherTooltipComponentsFromElements) with it
        List<Either<FormattedText, TooltipComponent>> elements = new ArrayList<>();
        for (FormattedText line : lines) elements.add(Either.left(line));
        image.ifPresent(c -> elements.add(1, Either.right(c)));
        RenderTooltipEvent.GatherComponents event = new RenderTooltipEvent.GatherComponents(stack, screenWidth, screenHeight, elements, -1);
        NeoForge.EVENT_BUS.post(event);
        if (event.isCanceled()) return List.of();
        int width = event.getTooltipElements().stream().mapToInt(e -> e.map(font::width, c -> 0)).max().orElse(0);
        boolean wrap = false;
        int tooltipX = mouseX + 12;
        if (tooltipX + width + 4 > screenWidth) {
            tooltipX = mouseX - 16 - width;
            if (tooltipX < 4) {
                width = mouseX > screenWidth / 2 ? mouseX - 12 - 8 : screenWidth - 16 - mouseX;
                wrap = true;
            }
        }
        if (event.getMaxWidth() > 0 && width > event.getMaxWidth()) {
            width = event.getMaxWidth();
            wrap = true;
        }
        int max = width;
        if (wrap) {
            return event.getTooltipElements().stream().flatMap(e -> e.map(text -> text instanceof Component c && c.getString().isEmpty()
                    ? Stream.of(ClientTooltipComponent.create(c.getVisualOrderText()))
                    : font.split(text, max).stream().map(ClientTooltipComponent::create), c -> Stream.of(ClientTooltipComponent.create(c)))).toList();
        }
        return event.getTooltipElements().stream().map(e -> e.map(text -> ClientTooltipComponent.create(text instanceof Component c ? c.getVisualOrderText()
                : Language.getInstance().getVisualOrder(text)), ClientTooltipComponent::create)).toList();
    }

    /** Forge 43's choice of font (the caller's, else the item's tooltip font, else the fallback). */
    static Font fontFor(ItemStack stack, Font font, Font fallbackFont) {
        return font != null ? font : ClientHooks.getTooltipFont(stack, fallbackFont);
    }

    /** {@code ForgeHooksClient.onRenderTooltipPre(stack, poseStack, x, y, screenWidth, screenHeight, components, font, fallbackFont)}. */
    public static RenderTooltipEvent.Pre onRenderTooltipPre(ItemStack stack, PoseStack poseStack, int x, int y, int screenWidth, int screenHeight,
            List<ClientTooltipComponent> components, Font font, Font fallbackFont) {
        RenderTooltipEvent.Pre pre = new RenderTooltipEvent.Pre(stack, Gui1192.graphics(poseStack), x, y, screenWidth, screenHeight, fontFor(stack, font, fallbackFont),
                components, DefaultTooltipPositioner.INSTANCE);
        NeoForge.EVENT_BUS.post(pre);
        return pre;
    }

    /** {@code ForgeHooksClient.onRenderTooltipColor(stack, poseStack, x, y, font, components)}. */
    public static RenderTooltipEvent.Color onRenderTooltipColor(ItemStack stack, PoseStack poseStack, int x, int y, Font font,
            List<ClientTooltipComponent> components) {
        return ClientHooks.onRenderTooltipColor(stack, Gui1192.graphics(poseStack), x, y, font, components);
    }

    /** {@code new RenderTooltipEvent.Pre(stack, poseStack, x, y, screenWidth, screenHeight, font, components)}. */
    public static RenderTooltipEvent.Pre newPre(ItemStack stack, PoseStack poseStack, int x, int y, int screenWidth, int screenHeight, Font font,
            List<ClientTooltipComponent> components) {
        return new RenderTooltipEvent.Pre(stack, Gui1192.graphics(poseStack), x, y, screenWidth, screenHeight, font, components,
                DefaultTooltipPositioner.INSTANCE);
    }

    /** {@code new RenderTooltipEvent.Color(stack, poseStack, x, y, font, background, borderStart, borderEnd, components)}. */
    public static RenderTooltipEvent.Color newColor(ItemStack stack, PoseStack poseStack, int x, int y, Font font, int background, int borderStart,
            int borderEnd, List<ClientTooltipComponent> components) {
        return new RenderTooltipEvent.Color(stack, Gui1192.graphics(poseStack), x, y, font, background, borderStart, borderEnd, components);
    }

}
