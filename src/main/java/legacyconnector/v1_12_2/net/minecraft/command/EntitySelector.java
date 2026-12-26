package legacyconnector.v1_12_2.net.minecraft.command;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import legacyconnector.v1_12_2.net.minecraft.entity.Entity;
import legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayerMP;
import legacyconnector.v1_12_2.net.minecraft.util.text.ITextComponent;
import org.kylebeep.legacyconnector.core.commands.OldSelectors;
import org.kylebeep.legacyconnector.v1_12_2.bridge.EntityBridge1122;

/**
 * Target selectors ({@code @p}, {@code @a}, {@code @r}, {@code @e}, {@code @s} with arguments), resolved by the modern selector parser from
 * the sender's world, position and entity. 1.12's arguments ({@code r}, {@code rm}, {@code c}, {@code m}, {@code l}, {@code lm},
 * {@code type=Zombie}, ...) are translated to the modern ones first.
 */
public class EntitySelector {
    private static final Pattern TOKEN_PATTERN = Pattern.compile("^@([pares])(?:\\[([^ ]*)\\])?$");

    private EntitySelector() {
    }

    public static boolean isSelector(String selectorStr) {
        return selectorStr != null && TOKEN_PATTERN.matcher(selectorStr).matches();
    }

    /** Whether the selector can name more than one player ({@code @a}, {@code @e}, or a count other than 1). */
    public static boolean matchesMultiplePlayers(String selectorStr) {
        Matcher m = TOKEN_PATTERN.matcher(selectorStr == null ? "" : selectorStr);
        if (!m.matches()) return false;
        Map<String, String> args = OldSelectors.arguments(m.group(2));
        String type = m.group(1);
        int count = !"a".equals(type) && !"e".equals(type) ? 1 : 0;
        try {
            if (args.containsKey("c")) count = Integer.parseInt(args.get("c"));
        } catch (NumberFormatException e) {
            // the default
        }
        return count != 1;
    }

    public static boolean hasArguments(String selectorStr) {
        Matcher m = TOKEN_PATTERN.matcher(selectorStr == null ? "" : selectorStr);
        return m.matches() && m.group(2) != null;
    }

    public static EntityPlayerMP matchOnePlayer(ICommandSender sender, String token) throws CommandException {
        return matchOneEntity(sender, token, EntityPlayerMP.class);
    }

    public static List<EntityPlayerMP> getPlayers(ICommandSender sender, String token) throws CommandException {
        return matchEntities(sender, token, EntityPlayerMP.class);
    }

    public static <T extends Entity> T matchOneEntity(ICommandSender sender, String token, Class<? extends T> targetClass) throws CommandException {
        List<T> list = matchEntities(sender, token, targetClass);
        return list.size() == 1 ? list.get(0) : null;
    }

    public static ITextComponent matchEntitiesToTextComponent(ICommandSender sender, String token) throws CommandException {
        List<Entity> list = matchEntities(sender, token, Entity.class);
        if (list.isEmpty()) return null;
        List<ITextComponent> names = new ArrayList<>();
        for (Entity e : list) names.add(e.getDisplayName());
        return CommandBase.join(names);
    }

    /** The entities of that class the selector names, as the sender sees them (none when the sender may not use selectors). */
    @SuppressWarnings("unchecked")
    public static <T extends Entity> List<T> matchEntities(ICommandSender sender, String token, Class<? extends T> targetClass) throws CommandException {
        Matcher m = TOKEN_PATTERN.matcher(token == null ? "" : token);
        if (!m.matches() || sender == null || !sender.canUseCommand(1, "@")) return Collections.emptyList();
        var server = net.minecraftforge.server.ServerLifecycleHooks.getCurrentServer();
        if (server == null) return Collections.emptyList();
        var source = server.createCommandSourceStack().withPermission(2);
        var world = sender.getEntityWorld();
        if (world != null && world.mcc$level() instanceof net.minecraft.server.level.ServerLevel level) source = source.withLevel(level);
        var pos = sender.getPositionVector();
        if (pos != null) source = source.withPosition(new net.minecraft.world.phys.Vec3(pos.x, pos.y, pos.z));
        var self = sender.getCommandSenderEntity();
        if (self != null && self.mcc$modern() != null) source = source.withEntity(self.mcc$modern());
        List<? extends net.minecraft.world.entity.Entity> found;
        Map<String, String> args = OldSelectors.arguments(m.group(2));
        try {
            var selector = new net.minecraft.commands.arguments.selector.EntitySelectorParser(
                    new com.mojang.brigadier.StringReader(OldSelectors.modern(m.group(1), args, org.kylebeep.legacyconnector.v1_12_2.bridge.OldCommands1122::entityType)), true).parse();
            found = selector.findEntities(source);
        } catch (com.mojang.brigadier.exceptions.CommandSyntaxException e) {
            throw new CommandException("commands.generic.syntax");
        }
        // mods' own arguments (GameRegistry.registerEntitySelector) filter what the modern selector found
        List<com.google.common.base.Predicate<Entity>> filters = new ArrayList<>();
        java.util.Set<Object> asked = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());
        for (String key : args.keySet()) {
            var factory = legacyconnector.v1_12_2.net.minecraftforge.fml.common.registry.GameRegistry.mcc$entitySelectors().get(key);
            if (factory != null && asked.add(factory)) filters.addAll(factory.createPredicates(args, m.group(1), sender, pos));
        }
        List<T> out = new ArrayList<>();
        outer:
        for (var e : found) {
            Entity view = EntityBridge1122.wrap(e);
            if (view == null || targetClass != null && !targetClass.isInstance(view)) continue;
            for (var filter : filters) if (!filter.apply(view)) continue outer;
            out.add((T) view);
        }
        return out;
    }
}
