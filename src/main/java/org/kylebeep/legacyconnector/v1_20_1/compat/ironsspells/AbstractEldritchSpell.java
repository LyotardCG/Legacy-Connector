package org.kylebeep.legacyconnector.v1_20_1.compat.ironsspells;

import io.redspace.ironsspellbooks.api.spells.AbstractSpell;

/** Stands in for {@code AbstractEldritchSpell} of 1.20.1: a spell that has to be learned first and is in no loot. 1.21.1's base class does the rest. */
public abstract class AbstractEldritchSpell extends AbstractSpell {
    @Override
    public boolean allowLooting() {
        return false;
    }

    @Override
    public boolean requiresLearning() {
        return true;
    }
}
