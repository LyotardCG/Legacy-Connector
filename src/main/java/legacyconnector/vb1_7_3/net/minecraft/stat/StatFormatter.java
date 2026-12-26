package legacyconnector.vb1_7_3.net.minecraft.stat;

/** How the statistics screen writes a counter (MCP {@code IStatType}). */
public interface StatFormatter {
    String format(int value);
}
