package org.kylebeep.legacyconnector.core.commands;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Arrays;
import java.util.List;
import legacyconnector.v1_7_10.net.minecraft.command.CommandBase;
import legacyconnector.v1_7_10.net.minecraft.command.ICommandSender;
import legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayerMP;
import org.junit.jupiter.api.Test;

/** The words of a command that offers no completion come from what its own code compares the typed ones with. */
class CommandWordsTest {
    enum Colour { RED, BLUE }

    /** Shaped like a real one: a player's name may stand in front, and "reset" and "debug" need one word less. */
    static final class Progress extends CommandBase {
        @Override public String getCommandName() { return "progress"; }
        @Override public String getCommandUsage(ICommandSender sender) { return "/progress"; }

        @Override
        public void processCommand(ICommandSender sender, String[] args) {
            if (args.length < 2) return;
            if (args.length == 2 && (args[0].equals("debug") || args[0].equals("reset"))) args = Arrays.copyOf(args, args.length + 1);
            else if (args.length == 3 && (args[1].equals("debug") || args[1].equals("reset"))) args = Arrays.copyOf(args, args.length + 1);
            if (args.length < 3 || args.length > 4) return;
            EntityPlayerMP player = args.length == 4 ? getPlayer(sender, args[0]) : getCommandSenderAsPlayer(sender);
            touch(player);
            if (args.length == 4) args = Arrays.copyOfRange(args, 1, args.length);
            boolean set = Boolean.valueOf(args[2]);
            switch (args[0]) {
                case "colour": colour(args[1]); break;
                case "level": Integer.parseInt(args[1]); break;
                case "reset":
                    if (args[1].equals("all") || args[1].equals("colours")) touch(player);
                    break;
                default: break;
            }
        }

        private static void touch(EntityPlayerMP player) {}

        private Colour colour(String s) { return Colour.valueOf(s.toUpperCase()); }
    }

    /** A counted loop, words in a copied array and a word asked for in a handler. */
    static final class Shifted extends CommandBase {
        @Override public String getCommandName() { return "shifted"; }
        @Override public String getCommandUsage(ICommandSender sender) { return "/shifted"; }

        @Override
        public void processCommand(ICommandSender sender, String[] args) {
            if (args.length > 1 && "set".equalsIgnoreCase(args[0])) {
                String[] rest = new String[args.length - 1];
                System.arraycopy(args, 1, rest, 0, rest.length);
                rest(rest);
            }
            long wide = System.nanoTime();
            for (int i = 0; i < wide; i++) if (args[0].isEmpty()) return;
        }

        private void rest(String[] args) {
            try {
                Integer.parseInt(args[0]);
            } catch (NumberFormatException e) {
                if (args[0].equals("day")) return;
            }
        }
    }

    private static List<String> words(Class<?> command, String... typed) {
        return CommandWords.of(command, "processCommand", typed, w -> w.equals("Steve")).stream().sorted().toList();
    }

    @Test
    void theFirstWordIsAPlayerOrAnAction() {
        assertEquals(List.of(CommandWords.PLAYER, "colour", "debug", "level", "reset"), words(Progress.class, ""));
    }

    @Test
    void theSecondWordDependsOnTheFirst() {
        assertEquals(List.of("BLUE", "RED"), words(Progress.class, "colour", ""));
        assertEquals(List.of("all", "colours"), words(Progress.class, "reset", ""));
        assertEquals(List.of(), words(Progress.class, "level", ""));
        assertEquals(List.of("false", "true"), words(Progress.class, "colour", "red", ""));
    }

    @Test
    void behindAPlayersNameTheActionsFollow() {
        assertEquals(List.of("colour", "debug", "level", "reset"), words(Progress.class, "Steve", ""));
        assertEquals(List.of("BLUE", "RED"), words(Progress.class, "Steve", "colour", ""));
    }

    @Test
    void copiedArraysAndHandlersAreFollowed() {
        assertEquals(List.of("set"), words(Shifted.class, ""));
        assertEquals(List.of("day"), words(Shifted.class, "set", ""));
    }
}
