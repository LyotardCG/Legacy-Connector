package legacyconnector.vb1_7_3.net.minecraft.stat;

/** A statistic of the general list (MCP {@code StatBasic}). */
public class SimpleStat extends Stat {
    public SimpleStat(int id,String name){super(id,name);}
    public SimpleStat(int id,String name,StatFormatter formatter){super(id,name,formatter);}
    @Override public Stat addStat(){super.addStat();Stats.GENERAL_STATS.add(this);return this;}
}
