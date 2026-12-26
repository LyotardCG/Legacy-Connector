package org.kylebeep.legacyconnector.v1_6_4;

import static org.junit.jupiter.api.Assertions.assertEquals;

import legacyconnector.v1_7_10.net.minecraft.server.management.ItemInWorldManager;
import legacyconnector.v1_7_10.net.minecraft.world.WorldSettings.GameType;
import org.junit.jupiter.api.Test;

/** 1.2.5 mods read and set a player's game mode as a number: 0 is survival, creative is 1 (read from Forge 3.3.7's patched server class). */
class GameMode125Test {
    private static final class Manager extends ItemInWorldManager {
        GameType type = GameType.SURVIVAL;

        Manager() {
            super(null);
        }

        @Override
        public GameType getGameType() {
            return type;
        }

        @Override
        public void setGameType(GameType t) {
            type = t;
        }
    }

    @Test
    void theNumberIsOneInCreativeOnly() {
        var m = new Manager();
        assertEquals(0, m.mcc125$getGameMode());
        m.type = GameType.CREATIVE;
        assertEquals(1, m.mcc125$getGameMode());
        m.type = GameType.ADVENTURE;
        assertEquals(0, m.mcc125$getGameMode(), "mods of 1.2.5 take every number but 0 for creative");
    }

    @Test
    void aModSetsTheModeByNumberButNotOverAnExistingOne() {
        var m = new Manager();
        m.mcc125$setGameModeIfNotSet(1);
        assertEquals(GameType.SURVIVAL, m.type);
        m.mcc125$setGameMode(1);
        assertEquals(GameType.CREATIVE, m.type);
        m.mcc125$setGameModeIfNotSet(0);
        assertEquals(GameType.CREATIVE, m.type);
        m.mcc125$setGameMode(0);
        assertEquals(GameType.SURVIVAL, m.type);
    }
}
