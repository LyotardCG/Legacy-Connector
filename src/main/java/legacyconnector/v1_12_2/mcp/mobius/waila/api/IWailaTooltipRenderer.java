package legacyconnector.v1_12_2.mcp.mobius.waila.api;

/** A mod's own part of a tooltip line, drawn at (0, 0) where a line holds {@link SpecialChars#getRenderString}: an element of Jade's tooltip. */
public interface IWailaTooltipRenderer {
    java.awt.Dimension getSize(String[] params, IWailaCommonAccessor accessor);

    void draw(String[] params, IWailaCommonAccessor accessor);
}
