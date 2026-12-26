package legacyconnector.v1_6_4.cpw.mods.fml.common;

import java.util.EnumSet;

/** FML 1.6's wrapper of a plain tick handler in its lists of scheduled ones: the handler it wraps, due every tick. */
public class SingleIntervalHandler implements IScheduledTickHandler {
    private ITickHandler wrapped;

    public SingleIntervalHandler(ITickHandler handler) {
        this.wrapped = handler;
    }

    public ITickHandler mcc$wrapped() {
        return wrapped;
    }

    @Override
    public void tickStart(EnumSet<TickType> type, Object... tickData) {
        wrapped.tickStart(type, tickData);
    }

    @Override
    public void tickEnd(EnumSet<TickType> type, Object... tickData) {
        wrapped.tickEnd(type, tickData);
    }

    @Override
    public EnumSet<TickType> ticks() {
        return wrapped.ticks();
    }

    @Override
    public String getLabel() {
        return wrapped.getLabel();
    }

    @Override
    public int nextTickSpacing() {
        return 1;
    }
}
