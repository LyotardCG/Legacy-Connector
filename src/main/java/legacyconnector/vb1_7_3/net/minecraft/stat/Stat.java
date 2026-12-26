package legacyconnector.vb1_7_3.net.minecraft.stat;

import org.kylebeep.legacyconnector.vb1_7_3.ContentB173;
import org.kylebeep.legacyconnector.vb1_7_3.AdvancementsB173;

/** Beta statistic identity; custom achievement registration is exposed through native advancements. */
public class Stat {
    public final int id;
    public final String stringId;
    public boolean localOnly;
    public String uuid;
    public final String mcc$namespace;
    private final StatFormatter formatter;
    public static StatFormatter INTEGER_FORMAT=value->getNumberFormat().format(value);
    /** Ticks as seconds, or the largest unit there is more than half of. */
    public static StatFormatter TIME_PROVIDER=ticks->{
        double seconds=ticks/20.0,minutes=seconds/60.0,hours=minutes/60.0,days=hours/24.0,years=days/365.0;
        if(years>.5)return getDecimalFormat().format(years)+" y";
        if(days>.5)return getDecimalFormat().format(days)+" d";
        if(hours>.5)return getDecimalFormat().format(hours)+" h";
        return minutes>.5?getDecimalFormat().format(minutes)+" m":seconds+" s";
    };
    /** Centimetres, or metres and kilometres from half of one on. */
    public static StatFormatter DISTANCE_PROVIDER=centimetres->{
        double metres=centimetres/100.0,kilometres=metres/1000.0;
        if(kilometres>.5)return getDecimalFormat().format(kilometres)+" km";
        return metres>.5?getDecimalFormat().format(metres)+" m":centimetres+" cm";
    };
    public Stat(int id,String name){this(id,name,(String)null);}
    public Stat(int id,String name,StatFormatter formatter){this(id,name,null,formatter);}
    /** Bridge-owned statistics can retain their namespace even during a mod callback. */
    protected Stat(int id,String name,String namespace){this(id,name,namespace,INTEGER_FORMAT);}
    Stat(int id,String name,String namespace,StatFormatter formatter){this.id=id;this.stringId=name;this.formatter=formatter;var owner=ContentB173.current();mcc$namespace=namespace!=null?namespace:owner==null?"legacyconnector":owner.modernId;}
    public Stat addStat(){Stats.mcc$register(this);AdvancementsB173.register(this);return this;}
    public Stat localOnly(){localOnly=true;return this;}
    public boolean isAchievement(){return false;}
    public String format(int value){return formatter.format(value);}
    @Override public String toString(){return stringId;}
    public static java.text.NumberFormat getNumberFormat(){return java.text.NumberFormat.getIntegerInstance(java.util.Locale.US);}
    public static java.text.DecimalFormat getDecimalFormat(){return new java.text.DecimalFormat("########0.00");}
}
