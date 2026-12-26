package org.kylebeep.legacyconnector.mixin;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/** Mixins do not run in a unit test: the calls the layer's own ones wait for are looked up in the game's classes, and the calls the layer makes in its own. */
class AuditFixesTest {
    private static ClassNode read(String name) throws IOException {
        try (InputStream in = AuditFixesTest.class.getResourceAsStream("/" + name + ".class")) {
            ClassNode n = new ClassNode();
            new ClassReader(in).accept(n, 0);
            return n;
        }
    }

    private static List<String> calls(String owner, String method) throws IOException {
        List<String> out = new ArrayList<>();
        for (MethodNode m : read(owner).methods) if (method == null || m.name.equals(method))
            for (AbstractInsnNode i : m.instructions) if (i instanceof MethodInsnNode c) out.add(c.owner + "." + c.name + c.desc);
        return out;
    }

    @Test
    void theWrappedCallsAreThere() throws IOException {
        for (String c : List.of("net/minecraft/world/entity/projectile/Arrow", "net/minecraft/world/entity/AreaEffectCloud"))
            assertTrue(calls(c, "updateColor").contains("net/minecraft/world/item/alchemy/PotionContents.getColor()I"), c);
        String tooltip = "net/minecraft/client/gui/GuiGraphics.renderTooltip(Lnet/minecraft/client/gui/Font;Lnet/minecraft/world/item/ItemStack;II)V";
        assertEquals(3, calls("net/minecraft/client/gui/screens/inventory/MerchantScreen$TradeOfferButton", "renderToolTip").stream().filter(tooltip::equals).count());
        assertTrue(calls("net/minecraft/client/gui/screens/inventory/StonecutterScreen", "renderTooltip").contains(tooltip));
        assertTrue(calls("net/minecraft/client/gui/GuiGraphics", "renderComponentHoverEffect").contains(tooltip));
    }

    /** The put-back getters gave the attribute's plain value, whatever a hook made of the enchantment's level. */
    @Test
    void theOldGettersAskForTheHookedLevel() throws IOException {
        String queries = "org/kylebeep/legacyconnector/v1_20_1/EnchantmentQueries1201", attribute = queries + ".attribute(";
        assertTrue(calls("org/kylebeep/legacyconnector/mixin/LegacyQueryMethodsMixin", "getSweepingDamageRatio").stream().anyMatch(c -> c.startsWith(attribute)));
        assertTrue(calls(queries, "plainSneaking").stream().anyMatch(c -> c.startsWith(attribute)));
        assertTrue(calls("org/kylebeep/legacyconnector/v1_20_1/migrate/LegacyProtectionEnchantment", "plainKnockback").stream().anyMatch(c -> c.startsWith(attribute)));
    }

    /** {@code Class.getMethod} links every public signature of a mod's class: one name missing in the pack failed the lookup of another method. */
    @Test
    void modClassesAreAskedForOneMethodOnly() throws IOException {
        String own = "org/kylebeep/legacyconnector/", crafting = "legacyconnector/v1_20_1/net/minecraftforge/common/crafting/";
        for (String c : List.of(own + "v1_20_1/migrate/AccessorCasts", own + "v1_20_1/migrate/AbstractGaps1201", crafting + "AbstractIngredient$Bridge", crafting + "CraftingHelper",
                own + "v1_18_2/migrate/WorldMembers1182$1", own + "v1_18_2/migrate/WorldMembers1182$2", own + "v1_16_5/migrate/BlockItem1165", own + "v1_15_2/migrate/Leftovers1152",
                own + "v1_20_1/migrate/Round6Compat$1", own + "v1_20_1/migrate/Round17Compat$1")) {
            for (String x : calls(c, null)) assertTrue(!x.startsWith("java/lang/Class.getMethod("), c);
        }
        assertTrue(calls(own + "v1_20_1/migrate/AccessorCasts", null).stream().noneMatch(x -> x.startsWith("java/lang/Class.getDeclaredField(")));
    }

    /** What the hooked fluid answers for one form of a question it answers for the others too. */
    @Test
    void theHookedFluidAnswersEveryFormOfAQuestion() throws IOException {
        var own = new TreeSet<String>();
        for (MethodNode m : read("org/kylebeep/legacyconnector/v1_18_2/fluids/HookedFluids1182$Hooked").methods) own.add(m.name + m.desc);
        for (MethodNode m : read("net/neoforged/neoforge/client/extensions/common/IClientFluidTypeExtensions").methods)
            if (own.stream().anyMatch(o -> o.startsWith(m.name + "(")) && Type.getReturnType(m.desc).getSort() != Type.VOID) assertTrue(own.contains(m.name + m.desc), m.name + m.desc);
    }

    /** Without a hook's change the number a native mod answers stays. */
    @Test
    void aNativeModsExperienceNumberStays() {
        assertEquals(42, org.kylebeep.legacyconnector.v1_19_2.migrate.Gui1192.shownLevel(42, 7, 7));
        assertEquals(42, org.kylebeep.legacyconnector.v1_19_2.migrate.Gui1192.shownLevel(42, 0, -1));
        assertEquals(9, org.kylebeep.legacyconnector.v1_19_2.migrate.Gui1192.shownLevel(42, 9, 7));
        assertEquals(0, org.kylebeep.legacyconnector.v1_19_2.migrate.Gui1192.shownLevel(42, 0, 7));
    }

    /** The system message's step makes the chat's own call, the player's one goes to the method the table names. */
    @Test
    void theHostedChatStepMakesTheOldCalls() throws IOException {
        List<String> calls = calls("org/kylebeep/legacyconnector/v1_18_2/client/StandardChatListener1182", "handle");
        assertEquals(2, calls.stream().filter(c -> c.startsWith("net/minecraft/client/gui/Gui.getChat(")).count(), "asked for in both branches");
        assertTrue(calls.contains("net/minecraft/client/gui/components/ChatComponent.addMessage(Lnet/minecraft/network/chat/Component;)V"), calls.toString());
        assertTrue(calls.contains("org/kylebeep/legacyconnector/v1_18_2/client/StandardChatListener1182.enqueueMessage(Lnet/minecraft/network/chat/Component;)V"), calls.toString());
    }
}
