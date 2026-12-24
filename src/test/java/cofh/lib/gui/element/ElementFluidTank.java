package cofh.lib.gui.element;

public class ElementFluidTank extends ElementBase {
    protected Object tank;

    public ElementFluidTank(int x, int y, Object tank) {
        this.posX = x;
        this.posY = y;
        this.sizeX = 16;
        this.sizeY = 60;
        this.tank = tank;
    }
}
