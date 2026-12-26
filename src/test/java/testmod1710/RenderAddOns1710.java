package testmod1710;

import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_6_4.net.minecraft.src.RenderPlayerAPI;
import legacyconnector.v1_6_4.net.minecraft.src.RenderPlayerBase;
import legacyconnector.v1_7_10.net.minecraft.client.renderer.entity.RenderPlayer;
import legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayer;

/** Add-ons of the old player renderer hook API, and a renderer that notes what reaches it. */
public final class RenderAddOns1710 {
    public static final List<String> SEEN = new ArrayList<>();

    private RenderAddOns1710() {}

    public static class First extends RenderPlayerBase {
        public First(RenderPlayerAPI api) {
            super(api);
            SEEN.add("made first");
        }

        @Override
        public void beforeLocalConstructing() {
            SEEN.add("before");
        }

        @Override
        public void afterLocalConstructing() {
            SEEN.add("after");
        }

        @Override
        public void rotatePlayer(EntityPlayer player, float age, float bodyYaw, float partialTicks) {
            SEEN.add("first " + bodyYaw);
            super.rotatePlayer(player, age, bodyYaw + 1, partialTicks);
        }
    }

    public static class Second extends RenderPlayerBase {
        public Second(RenderPlayerAPI api, String id) {
            super(api);
            SEEN.add("made " + id);
        }

        @Override
        public void rotatePlayer(EntityPlayer player, float age, float bodyYaw, float partialTicks) {
            SEEN.add("second " + bodyYaw);
            super.rotatePlayer(player, age, bodyYaw * 2, partialTicks);
        }

        @Override
        public void renderName(EntityPlayer player, double x, double y, double z) {
            throw new IllegalStateException("broken add-on");
        }

        @Override
        public void renderSpecials(EntityPlayer player, float partialTicks) {
            if (partialTicks > 0) super.renderSpecials(player, partialTicks);
            throw new IllegalStateException("broken add-on");
        }
    }

    /** Made without its constructor: a renderer of the client asks for the running game. */
    public static Renderer renderer() {
        try {
            var unsafe = Class.forName("sun.misc.Unsafe").getDeclaredField("theUnsafe");
            unsafe.setAccessible(true);
            return (Renderer) ((sun.misc.Unsafe) unsafe.get(null)).allocateInstance(Renderer.class);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }

    public static class Renderer extends RenderPlayer {
        @Override
        public void mcc$ownRotate(EntityPlayer player, float age, float bodyYaw, float partialTicks) {
            SEEN.add("own " + bodyYaw);
        }

        @Override
        public void mcc$ownName(EntityPlayer player, double x, double y, double z) {
            SEEN.add("own name");
        }
    }
}
