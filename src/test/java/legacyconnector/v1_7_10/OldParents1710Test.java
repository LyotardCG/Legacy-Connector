package legacyconnector.v1_7_10;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_7_10.net.minecraft.command.CommandBase;
import legacyconnector.v1_7_10.net.minecraft.command.IAdminCommand;
import legacyconnector.v1_7_10.net.minecraft.command.ICommand;
import legacyconnector.v1_7_10.net.minecraft.command.ICommandSender;
import legacyconnector.v1_7_10.net.minecraftforge.event.entity.living.LivingDropsEvent;
import legacyconnector.v1_7_10.net.minecraftforge.event.entity.player.PlayerDropsEvent;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** Mods cast to, and listen for, what a class of 1.7.10 extends or implements. */
class OldParents1710Test {
    @BeforeAll static void boot() {
        GameForTests.boot();
    }

    private static void is(String type, String... parents) throws ClassNotFoundException {
        var loader = OldParents1710Test.class.getClassLoader();
        for (String parent : parents) {
            assertTrue(Class.forName("legacyconnector.v1_7_10." + parent, false, loader).isAssignableFrom(Class.forName("legacyconnector.v1_7_10." + type, false, loader)),
                    type + " is a " + parent);
        }
    }

    @Test void theGamesClassesKeepTheirParents() throws ClassNotFoundException {
        is("net.minecraft.client.renderer.texture.DynamicTexture", "net.minecraft.client.renderer.texture.AbstractTexture");
        is("net.minecraft.client.renderer.texture.TextureMap", "net.minecraft.client.renderer.texture.AbstractTexture");
        is("net.minecraft.client.renderer.texture.TextureManager", "net.minecraft.client.resources.IResourceManagerReloadListener");
        is("net.minecraft.client.renderer.RenderGlobal", "net.minecraft.world.IWorldAccess");
        is("net.minecraft.client.gui.achievement.GuiAchievement", "net.minecraft.client.gui.Gui");
        is("net.minecraft.block.BlockCactus", "net.minecraftforge.common.IPlantable");
        is("net.minecraft.block.BlockDoublePlant", "net.minecraftforge.common.IShearable");
        is("net.minecraft.block.BlockRedstoneComparator", "net.minecraft.block.ITileEntityProvider");
        is("net.minecraft.entity.passive.EntityVillager", "net.minecraft.entity.INpc", "net.minecraft.entity.passive.IAnimals");
        is("net.minecraft.entity.item.EntityMinecartHopper", "net.minecraft.tileentity.IHopper");
        is("net.minecraft.command.ServerCommandManager", "net.minecraft.command.IAdminCommand");
        is("net.minecraftforge.client.model.techne.TechneModel", "net.minecraft.client.model.ModelBase");
        is("cpw.mods.fml.client.FMLClientHandler", "cpw.mods.fml.common.IFMLSidedHandler");
        is("cpw.mods.fml.server.FMLServerHandler", "cpw.mods.fml.common.IFMLSidedHandler");
        is("net.minecraftforge.event.entity.player.PlayerDropsEvent", "net.minecraftforge.event.entity.living.LivingDropsEvent");
        is("net.minecraftforge.event.terraingen.PopulateChunkEvent", "net.minecraftforge.event.terraingen.ChunkProviderEvent");
        is("net.minecraftforge.event.brewing.PotionBrewEvent$Post", "net.minecraftforge.event.brewing.PotionBrewedEvent", "net.minecraftforge.event.brewing.PotionBrewEvent");
    }

    @Test void aPlayersDropsReachWhoeverListensForAnyDrops() {
        var bus = new legacyconnector.v1_7_10.cpw.mods.fml.common.eventhandler.EventBus();
        var heard = new Listener1710();
        bus.register(heard);
        assertTrue(bus.mcc$hasListeners(PlayerDropsEvent.class));
        var event = new PlayerDropsEvent(null, legacyconnector.v1_7_10.net.minecraft.util.DamageSource.generic, new ArrayList<>(), true);
        bus.post(event);
        assertEquals(List.of(event), heard.drops);
        assertEquals(0, event.lootingLevel, "nobody killed the player");
    }

    public static class Listener1710 {
        public final List<LivingDropsEvent> drops = new ArrayList<>();

        @legacyconnector.v1_7_10.cpw.mods.fml.common.eventhandler.SubscribeEvent
        public void drops(LivingDropsEvent event) {
            drops.add(event);
        }
    }

    @Test void aModsAnnouncerIsAsked() {
        List<String> told = new ArrayList<>();
        try {
            CommandBase.setAdminCommander(new IAdminCommand() {
                @Override public void func_152372_a(ICommandSender sender, ICommand command, int flags, String message, Object[] args) {
                    told.add(flags + message);
                }
            });
            CommandBase.notifyOperators(null, null, 1, "said");
            assertEquals(List.of("1said"), told);
        } finally {
            CommandBase.setAdminCommander(null);
        }
    }
}
