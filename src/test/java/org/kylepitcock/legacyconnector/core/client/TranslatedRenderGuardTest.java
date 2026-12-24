package org.kylepitcock.legacyconnector.core.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.blaze3d.vertex.PoseStack;
import org.junit.jupiter.api.Test;

/** A translated block entity renderer that throws is left out and its pushed poses are popped; other renderers fail as before (pack client run 39). */
class TranslatedRenderGuardTest {
    static final class Translated {}
    static final class Native {}
    static final class Leaky {}

    @Test
    void aTranslatedRendererThatThrowsIsLeftOutAndThePoseStackStaysBalanced() {
        PoseStack pose = new PoseStack();
        PoseStack.Pose top = pose.last();
        int[] calls = {0};
        Runnable draw = () -> {
            calls[0]++;
            pose.pushPose();
            pose.pushPose();
            throw new ClassCastException("buffer extension missing");
        };
        TranslatedRenderGuard.render(new Translated(), pose, draw, c -> true);
        assertSame(top, pose.last(), "the poses the renderer pushed are popped");
        assertTrue(pose.clear());
        assertTrue(TranslatedRenderGuard.failed(Translated.class));
        TranslatedRenderGuard.render(new Translated(), pose, draw, c -> true);
        assertEquals(1, calls[0], "a failed renderer is not called again");
    }

    static final class LinkFailing {}

    /** A layer or toast of a translated mod that needs an absent optional library throws NoClassDefFoundError (a LinkageError): contained like an exception (#659). */
    @Test
    void aMissingOptionalLibraryInALayerIsContained() {
        PoseStack pose = new PoseStack();
        int[] calls = {0};
        Runnable draw = () -> {
            calls[0]++;
            throw new NoClassDefFoundError("dev/kosmx/playerAnim/impl/IBendHelper");
        };
        TranslatedRenderGuard.render(new LinkFailing(), pose, draw, c -> true);
        TranslatedRenderGuard.render(new LinkFailing(), pose, draw, c -> true);
        assertEquals(1, calls[0]);
        assertTrue(TranslatedRenderGuard.failed(LinkFailing.class));
    }

    @Test
    void anotherRendererStillFailsAsBefore() {
        PoseStack pose = new PoseStack();
        assertThrows(IllegalStateException.class,
                () -> TranslatedRenderGuard.render(new Native(), pose, () -> { throw new IllegalStateException("vanilla bug"); }, c -> false));
        assertFalse(TranslatedRenderGuard.failed(Native.class));
    }

    /** A translated renderer that returns with a push left over (ATM 7 client run: "Pose stack not empty") is balanced, named once, and kept. */
    @Test
    void aTranslatedRendererThatLeavesAPushIsBalancedAndKept() {
        PoseStack pose = new PoseStack();
        PoseStack.Pose top = pose.last();
        int[] calls = {0};
        Runnable draw = () -> {
            calls[0]++;
            pose.pushPose();
            pose.pushPose();
            pose.popPose();
        };
        TranslatedRenderGuard.render(new Leaky(), pose, draw, c -> true);
        assertSame(top, pose.last());
        assertTrue(TranslatedRenderGuard.leaked(Leaky.class));
        assertFalse(TranslatedRenderGuard.failed(Leaky.class));
        TranslatedRenderGuard.render(new Leaky(), pose, draw, c -> true);
        assertEquals(2, calls[0], "it keeps drawing");
        assertSame(top, pose.last());
    }

    /** Around a whole entity draw: entries a layer or listener left are popped back to the entry before the draw ("Pose stack not empty"). */
    @Test
    void balanceReturnsToTheEntryBeforeTheDraw() {
        PoseStack pose = new PoseStack();
        pose.pushPose();
        PoseStack.Pose top = pose.last();
        pose.pushPose();
        pose.pushPose();
        assertEquals(2, TranslatedRenderGuard.balance(pose, top, "test:leaky_entity"));
        assertSame(top, pose.last());
        assertEquals(0, TranslatedRenderGuard.balance(pose, top, "test:leaky_entity"));
    }
}
