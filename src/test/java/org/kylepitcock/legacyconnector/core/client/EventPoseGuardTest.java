package org.kylepitcock.legacyconnector.core.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import com.mojang.blaze3d.vertex.PoseStack;
import org.junit.jupiter.api.Test;

/** A render event listener that leaves pose entries pushed is balanced after it ("Pose stack not empty" in the ATM 7 client run). */
class EventPoseGuardTest {
    public static final class RenderSomething {
        private final PoseStack pose;

        RenderSomething(PoseStack pose) {
            this.pose = pose;
        }

        public PoseStack getPoseStack() {
            return pose;
        }
    }

    public static final class Plain {}

    /** A Pre/Post pair, as {@code RenderGuiLayerEvent.Pre}/{@code Post}. */
    public static final class RenderLayer {
        public static final class Pre {
            private final PoseStack pose;

            Pre(PoseStack pose) {
                this.pose = pose;
            }

            public PoseStack getPoseStack() {
                return pose;
            }
        }

        public static final class Post {
            private final PoseStack pose;

            Post(PoseStack pose) {
                this.pose = pose;
            }

            public PoseStack getPoseStack() {
                return pose;
            }
        }
    }

    @Test
    void entriesALeakyListenerLeftArePopped() {
        PoseStack pose = new PoseStack();
        PoseStack.Pose top = pose.last();
        RenderSomething event = new RenderSomething(pose);
        Object[] state = EventPoseGuard.before(event);
        pose.pushPose();   // the listener's push, never popped
        pose.pushPose();
        EventPoseGuard.after(state, "somemod", event);
        assertSame(top, pose.last());
    }

    @Test
    void anEventWithoutAPoseStackIsLeftAlone() {
        assertNull(EventPoseGuard.before(new Plain()));
    }

    @Test
    void aPushInPreThatPostPopsStaysAsTheModWroteIt() {
        PoseStack pose = new PoseStack();
        int start = EventPoseGuard.depth(pose);
        RenderLayer.Pre pre = new RenderLayer.Pre(pose);
        Object[] state = EventPoseGuard.before(pre);
        pose.pushPose();   // the Pre listener scales the layer
        EventPoseGuard.after(state, "pairmod", pre);
        assertEquals(start + 1, EventPoseGuard.depth(pose));   // kept for the Post listener
        RenderLayer.Post post = new RenderLayer.Post(pose);
        state = EventPoseGuard.before(post);
        pose.popPose();    // the Post listener pops it
        EventPoseGuard.after(state, "pairmod", post);
        assertEquals(start, EventPoseGuard.depth(pose));
    }

    @Test
    void aPairWhosePostNeverPopsIsBalancedAfterPost() {
        PoseStack pose = new PoseStack();
        int start = EventPoseGuard.depth(pose);
        RenderLayer.Pre pre = new RenderLayer.Pre(pose);
        Object[] state = EventPoseGuard.before(pre);
        pose.pushPose();
        EventPoseGuard.after(state, "leakypair", pre);
        RenderLayer.Post post = new RenderLayer.Post(pose);
        state = EventPoseGuard.before(post);
        EventPoseGuard.after(state, "leakypair", post);
        assertEquals(start, EventPoseGuard.depth(pose));
    }

    @Test
    void anEmptyStackIsNotRead() {
        PoseStack pose = new PoseStack();
        pose.popPose();    // a listener elsewhere popped the last entry
        assertNull(EventPoseGuard.before(new RenderSomething(pose)));
    }
}
