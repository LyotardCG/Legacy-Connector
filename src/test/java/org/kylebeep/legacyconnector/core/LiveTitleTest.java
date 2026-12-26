package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import net.minecraft.network.chat.Component;
import org.junit.jupiter.api.Test;

/** A creative tab's title follows the mod's answer (a filter's name and page), as the old creative screens asked for it on every draw. */
class LiveTitleTest {
    @Test
    void theTitleFollowsTheModsAnswer() {
        String[] answer = {"All"};
        LiveTitle title = new LiveTitle(Component.literal("tab"), () -> Component.literal(answer[0]));
        assertEquals("All", title.getString());
        var drawn = title.getVisualOrderText();
        assertSame(drawn, title.getVisualOrderText(), "an unchanged title is not laid out again");
        answer[0] = "Pack (2/2)";
        assertEquals("Pack (2/2)", title.getString());
        assertEquals("Pack (2/2)", title.copy().getString());
    }

    @Test
    void aFailingAnswerLeavesTheLastOne() {
        boolean[] ready = {false};
        LiveTitle title = new LiveTitle(Component.literal("tab"), () -> {
            if (!ready[0]) throw new IllegalStateException("not loaded");
            return Component.literal("Suits");
        });
        assertEquals("tab", title.getString());
        ready[0] = true;
        assertEquals("Suits", title.getString());
        ready[0] = false;
        assertEquals("Suits", title.getString());
    }
}
