package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/**
 * A renamed Minecraft member read through a Minecraft subclass: 1.20.1 code names the class it reaches the member through, the rename row the class
 * that declares it. The row of the nearest super type applies, unless a class on the way still declares the old name in 1.21.1.
 */
class Mc1201InheritedRenameTest {

    @AfterEach
    void reset() {
        Mc1201Hierarchy.setMinecraftForTests(null);
        McMembers1201.setForTests(null);
    }

    private static Mc1201Tables tables() {
        Mc1201Tables t = new Mc1201Tables();
        t.members.put("mc/Server.tickTimes:*", "tickTimesNanos");
        t.members.put("mc/StateBase.particles:Z", "terrainParticles");
        t.members.put("mc/LevelData.getAllowCommands*", "isAllowCommands");
        return t;
    }

    @Test
    void aFieldReadThroughAMinecraftSubclassTakesTheSuperTypesRow() {
        Mc1201Hierarchy.setMinecraftForTests(Map.of(
                "mc/Server", new String[] {"java/lang/Object"},
                "mc/IntegratedServer", new String[] {"mc/Server"},
                "mc/StateBase", new String[] {"java/lang/Object"},
                "mc/State", new String[] {"mc/StateBase"}));
        McMembers1201.setForTests(Map.of(
                "mc/Server", new McMembers1201.Members(Set.of(), Set.of("tickTimesNanos:[J")),
                "mc/IntegratedServer", new McMembers1201.Members(Set.of(), Set.of()),
                "mc/StateBase", new McMembers1201.Members(Set.of(), Set.of("terrainParticles:Z")),
                "mc/State", new McMembers1201.Members(Set.of(), Set.of())));
        Mc1201Tables t = tables();
        assertEquals("tickTimesNanos", t.renamedMember("mc/IntegratedServer", "tickTimes", ":[J"));
        assertEquals("terrainParticles", t.renamedMember("mc/State", "particles", ":Z"));
        assertEquals("tickTimesNanos", t.renamedMember("mc/Server", "tickTimes", ":[J"), "the row's own class, as before");
        // the twins: a name no row renames, a descriptor the row does not match, and a member of another kind keep their names
        assertEquals("tickCount", t.renamedMember("mc/IntegratedServer", "tickCount", ":I"));
        assertEquals("particles", t.renamedMember("mc/State", "particles", ":I"));
        assertEquals("tickTimes", t.renamedMember("mc/IntegratedServer", "tickTimes", "()[J"));
    }

    @Test
    void aMethodCalledThroughAnImplementingClassTakesTheInterfacesRow() {
        Mc1201Hierarchy.setMinecraftForTests(Map.of(
                "mc/LevelData", new String[] {"java/lang/Object"},
                "mc/PrimaryLevelData", new String[] {"java/lang/Object", "mc/LevelData"}));
        McMembers1201.setForTests(Map.of(
                "mc/LevelData", new McMembers1201.Members(Set.of("isAllowCommands()Z"), Set.of()),
                "mc/PrimaryLevelData", new McMembers1201.Members(Set.of("isAllowCommands()Z"), Set.of())));
        assertEquals("isAllowCommands", tables().renamedMember("mc/PrimaryLevelData", "getAllowCommands", "()Z"));
    }

    @Test
    void aClassThatStillDeclaresTheOldNameKeepsIt() {
        Mc1201Hierarchy.setMinecraftForTests(Map.of(
                "mc/Server", new String[] {"java/lang/Object"},
                "mc/Middle", new String[] {"mc/Server"},
                "mc/IntegratedServer", new String[] {"mc/Middle"}));
        McMembers1201.setForTests(Map.of(
                "mc/Server", new McMembers1201.Members(Set.of(), Set.of("tickTimesNanos:[J")),
                "mc/Middle", new McMembers1201.Members(Set.of(), Set.of("tickTimes:[J")),
                "mc/IntegratedServer", new McMembers1201.Members(Set.of(), Set.of())));
        Mc1201Tables t = tables();
        assertEquals("tickTimes", t.renamedMember("mc/IntegratedServer", "tickTimes", ":[J"), "the subclass on the way declares its own field");
        assertEquals("tickTimes", t.renamedMember("mc/Middle", "tickTimes", ":[J"), "the class itself declares it");
    }

    @Test
    void aModClassIsLeftToTheMigration() {
        Mc1201Hierarchy.setMinecraftForTests(Map.of("mc/Server", new String[] {"java/lang/Object"}));
        McMembers1201.setForTests(Map.of("mc/Server", new McMembers1201.Members(Set.of(), Set.of("tickTimesNanos:[J"))));
        assertEquals("tickTimes", tables().renamedMember("mod/MyServer", "tickTimes", ":[J"));
    }

    @Test
    void theShippedTablesRenameTheMembersTheProbeFoundThroughSubclasses() {
        Mc1201Tables t = Mc1201Tables.get();
        assertEquals("tickTimesNanos", t.renamedMember("net/minecraft/client/server/IntegratedServer", "tickTimes", ":[J"));
        assertEquals("spawnTerrainParticles", t.renamedMember("net/minecraft/world/level/block/state/BlockState", "spawnParticlesOnBreak", ":Z"));
        assertEquals("spawnTerrainParticles", t.renamedMember("net/minecraft/world/level/block/state/BlockBehaviour$BlockStateBase", "spawnParticlesOnBreak", ":Z"));
        assertEquals("getBlock", t.renamedMember("net/minecraft/world/level/block/state/BlockState", "getBlock", "()Lnet/minecraft/world/level/block/Block;"));
        assertNotNull(t.calls.get("net/minecraft/advancements/AdvancementRewards.getRecipes()[Lnet/minecraft/resources/ResourceLocation;"));
        assertNotNull(t.calls.get("net/minecraft/server/players/PlayerList.respawn(Lnet/minecraft/server/level/ServerPlayer;Z)Lnet/minecraft/server/level/ServerPlayer;"));
        assertNotNull(t.calls.get("net/minecraft/commands/CommandSourceStack.withCallback(Lcom/mojang/brigadier/ResultConsumer;)Lnet/minecraft/commands/CommandSourceStack;"));
        assertNotNull(t.calls.get("com/mojang/blaze3d/systems/RenderSystem.assertOnGameThread()V"));
        assertNotNull(t.calls.get("net/minecraft/client/gui/screens/options/VideoSettingsScreen.<init>(Lnet/minecraft/client/gui/screens/Screen;Lnet/minecraft/client/Options;)V"));
    }
    @Test
    void aBareNameTakesTheRowOfItsOnlyDescriptor() {
        // @Accessor("backgroundLocation") names the field without a descriptor; the row is keyed by the field's descriptor
        Mc1201Hierarchy.setMinecraftForTests(Map.of("mc/Tab", new String[] {"java/lang/Object"}));
        McMembers1201.setForTests(Map.of("mc/Tab", new McMembers1201.Members(Set.of(), Set.of("backgroundTexture:Lmc/RL;"))));
        Mc1201Tables t = new Mc1201Tables();
        t.members.put("mc/Tab.backgroundLocation:Lmc/RL;", "backgroundTexture");
        t.members.put("mc/Tab.width()I", "getWidth");
        t.members.put("mc/Tab.width:I", "widthField");
        assertEquals("backgroundTexture", t.renamedMember("mc/Tab", "backgroundLocation", "*"));
        assertEquals("width", t.renamedMember("mc/Tab", "width", "*"), "two rows of that name disagree: the bare name stays");
    }

    @Test
    void theShippedTablesRenameDisplaysTransformationInterpolationAndTheTabBackground() {
        Mc1201Tables t = Mc1201Tables.get();
        assertEquals("setTransformationInterpolationDelay", t.renamedMember("net/minecraft/world/entity/Display", "setInterpolationDelay", "(I)V"));
        assertEquals("setTransformationInterpolationDuration", t.renamedMember("net/minecraft/world/entity/Display$BlockDisplay", "setInterpolationDuration", "(I)V"));
        assertEquals("backgroundTexture", t.renamedMember("net/minecraft/world/item/CreativeModeTab", "backgroundLocation", "*"));
        assertNotNull(t.calls.get("net/minecraft/world/inventory/EnchantmentMenu.getEnchantmentList(Lnet/minecraft/world/item/ItemStack;II)Ljava/util/List;"));
        assertNotNull(t.calls.get("net/minecraft/server/packs/FilePackResources.$get$zipFile()Ljava/util/zip/ZipFile;"));
        assertNotNull(t.calls.get("net/minecraft/server/packs/repository/Pack.$set$required(Z)V"));
        assertNotNull(t.calls.get("net/minecraft/client/multiplayer/ClientLevel.addEntity(ILnet/minecraft/world/entity/Entity;)V"));
        // the leftovers: shapes 1.20.1 still had (Forge's getSearchTreeManager, the int getPacketId), registry internals, DFU 6's optionalField
        assertNotNull(t.calls.get("net/minecraft/network/ConnectionProtocol.getPacketId(Lnet/minecraft/network/protocol/PacketFlow;Lnet/minecraft/network/protocol/Packet;)I"));
        assertNotNull(t.calls.get("net/minecraft/client/Minecraft.getSearchTreeManager()Lorg/kylepitcock/legacyconnector/v1_20_1/migrate/LegacySearchRegistry;"));
        assertNotNull(t.calls.get("net/minecraft/core/MappedRegistry.$get$toId()Lit/unimi/dsi/fastutil/objects/Object2IntMap;"));
        assertNotNull(t.calls.get("net/minecraft/core/MappedRegistry.$set$holdersInOrder(Ljava/util/List;)V"));
        assertNotNull(t.calls.get("com/mojang/serialization/Codec.optionalField(Ljava/lang/String;Lcom/mojang/serialization/Codec;)Lcom/mojang/serialization/MapCodec;"));
    }
}
