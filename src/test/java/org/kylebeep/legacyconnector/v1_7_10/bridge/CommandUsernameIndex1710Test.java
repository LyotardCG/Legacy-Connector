package org.kylebeep.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;

import legacyconnector.v1_7_10.net.minecraft.command.CommandBase;
import legacyconnector.v1_7_10.net.minecraft.command.ICommandSender;
import org.junit.jupiter.api.Test;

/** 1.7.10's CommandHandler ran a command once per player when a selector for several stood where the command takes a name. */
class CommandUsernameIndex1710Test {
    static final class GiftCommand extends CommandBase {
        @Override public String getCommandName() { return "gift"; }
        @Override public String getCommandUsage(ICommandSender sender) { return "/gift <item> <player>"; }
        @Override public void processCommand(ICommandSender sender, String[] args) {}
        @Override public boolean isUsernameIndex(String[] args, int index) { return index == 1; }
    }

    @Test
    void aSelectorForSeveralAtTheNameIsExpanded() {
        var command = new GiftCommand();
        assertEquals(1, CommandBridge1710.usernameIndex(command, new String[] {"apple", "@a"}));
        assertEquals(1, CommandBridge1710.usernameIndex(command, new String[] {"apple", "@p[c=3]"}));
        assertEquals(-1, CommandBridge1710.usernameIndex(command, new String[] {"apple", "Steve"}));
        assertEquals(-1, CommandBridge1710.usernameIndex(command, new String[] {"apple", "@p"}));
        assertEquals(-1, CommandBridge1710.usernameIndex(command, new String[] {"@a"}));
    }
}
