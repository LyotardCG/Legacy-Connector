package org.kylepitcock.legacyconnector.v1_7_10;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.v1_7_10.net.minecraft.util.DamageSource;
import org.junit.jupiter.api.Test;

/**
 * A mod's damage source may override the flag methods instead of calling the setters. The modern translation must follow the
 * methods: an unblockable source that armor reduced also wore the armor, by the whole damage (a "kill" hit of Float.MAX_VALUE
 * hung the server in an enchantment loop over two billion points of wear).
 */
class DamageSourceFlags1710Test {
    /** Unblockable and absolute by override, as a mod's own source class does it. */
    static final class OverridingSource extends DamageSource {
        OverridingSource() {
            super("test.overriding");
        }

        @Override
        public boolean isUnblockable() {
            return true;
        }

        @Override
        public boolean isDamageAbsolute() {
            return true;
        }
    }

    /** Unblockable through the setter, as vanilla's own sources. */
    static final class SettingSource extends DamageSource {
        SettingSource() {
            super("test.set");
            setDamageBypassesArmor();
        }
    }

    @Test
    void overriddenFlagsBypassArmor() {
        assertFalse(new OverridingSource().mcc$armorApplies());
    }

    @Test
    void plainSourceIsReducedByArmor() {
        assertTrue(new DamageSource("test.plain").mcc$armorApplies());
        assertFalse(new SettingSource().mcc$armorApplies());
    }
}
