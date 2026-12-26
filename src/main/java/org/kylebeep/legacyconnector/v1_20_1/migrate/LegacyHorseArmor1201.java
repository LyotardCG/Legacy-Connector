package org.kylebeep.legacyconnector.v1_20_1.migrate;

/** A mod's horse that overrides {@code canWearArmor()}; {@link GameMembers1201#canUseSlot} asks it ({@code self:} row of mc-bridges.tsv). */
public interface LegacyHorseArmor1201 {
    boolean canWearArmor();
}
