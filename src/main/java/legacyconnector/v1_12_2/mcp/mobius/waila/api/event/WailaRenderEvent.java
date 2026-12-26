package legacyconnector.v1_12_2.mcp.mobius.waila.api.event;

import legacyconnector.v1_12_2.mcp.mobius.waila.api.IWailaCommonAccessor;
import legacyconnector.v1_12_2.net.minecraftforge.fml.common.eventhandler.Cancelable;
import legacyconnector.v1_12_2.net.minecraftforge.fml.common.eventhandler.Event;

/**
 * Waila's events around the drawing of its box, posted around Jade's: {@link Pre} can move or resize the box, and cancelled hides it;
 * {@link Post} tells where it was drawn.
 */
public class WailaRenderEvent extends Event {
    private int xPos;
    private int yPos;
    private int width;
    private int height;

    public WailaRenderEvent(int xPos, int yPos, int width, int height) {
        this.xPos = xPos;
        this.yPos = yPos;
        this.width = width;
        this.height = height;
    }

    public int getX() {
        return xPos;
    }

    protected void setxPos(int xPos) {
        this.xPos = xPos;
    }

    public int getY() {
        return yPos;
    }

    protected void setyPos(int yPos) {
        this.yPos = yPos;
    }

    public int getWidth() {
        return width;
    }

    protected void setWidth(int width) {
        this.width = width;
    }

    public int getHeight() {
        return height;
    }

    protected void setHeight(int height) {
        this.height = height;
    }

    public static class Post extends WailaRenderEvent {
        public Post(int xPos, int yPos, int width, int height) {
            super(xPos, yPos, width, height);
        }
    }

    @Cancelable
    public static class Pre extends WailaRenderEvent {
        private final IWailaCommonAccessor accessor;

        public Pre(IWailaCommonAccessor accessor, int xPos, int yPos, int width, int height) {
            super(xPos, yPos, width, height);
            this.accessor = accessor;
        }

        public IWailaCommonAccessor getAccessor() {
            return accessor;
        }

        @Override
        public void setxPos(int xPos) {
            super.setxPos(xPos);
        }

        @Override
        public void setyPos(int yPos) {
            super.setyPos(yPos);
        }

        @Override
        public void setWidth(int width) {
            super.setWidth(width);
        }

        @Override
        public void setHeight(int height) {
            super.setHeight(height);
        }
    }
}
