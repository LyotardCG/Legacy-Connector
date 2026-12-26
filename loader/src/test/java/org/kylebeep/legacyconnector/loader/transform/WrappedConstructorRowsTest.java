package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;

/** Game objects a library builds itself through one wrapper class per game class: the constructors of 1.17 to 1.20.1 give 1.21.1's. */
class WrappedConstructorRowsTest implements Opcodes {
    private static final String MC = "net/minecraft/", UPDATE = "org/kylebeep/legacyconnector/v1_19_2/migrate/PlayerUpdate1192";

    /** The last call of {@code new owner(args)} after the translation: the constructor or the factory, with its descriptor. */
    private static String built(String version, String owner, String desc) {
        ClassNode n = new ClassNode();
        n.version = V1_8;
        n.access = ACC_PUBLIC;
        n.name = "test/Wrapper";
        n.superName = "java/lang/Object";
        MethodNode m = new MethodNode(ACC_PUBLIC | ACC_STATIC, "make", desc.substring(0, desc.length() - 1) + "L" + owner + ";", null, null);
        m.instructions.add(new TypeInsnNode(NEW, owner));
        m.instructions.add(new InsnNode(DUP));
        int slot = 0;
        for (Type t : Type.getArgumentTypes(desc)) {
            m.instructions.add(new VarInsnNode(t.getOpcode(ILOAD), slot));
            slot += t.getSize();
        }
        m.instructions.add(new MethodInsnNode(INVOKESPECIAL, owner, "<init>", desc, false));
        m.instructions.add(new InsnNode(ARETURN));
        m.maxLocals = slot;
        m.maxStack = slot + 2;
        n.methods.add(m);
        Mc1201Migration.apply(n, new Mc1201Hierarchy().add(n), Mc1201Tables.forSource(version));
        String last = null;
        for (AbstractInsnNode in : m.instructions) if (in instanceof MethodInsnNode c) last = c.owner.substring(c.owner.lastIndexOf('/') + 1) + "." + c.name + c.desc;
        return last;
    }

    @Test
    void theObjectiveGetsNoAutomaticUpdateAndNoFormat() {
        String head = "(L" + MC + "world/scores/Scoreboard;Ljava/lang/String;L" + MC + "world/scores/criteria/ObjectiveCriteria;L" + MC + "network/chat/Component;L"
                + MC + "world/scores/criteria/ObjectiveCriteria$RenderType;";
        for (String version : new String[] {"1.16.5", "1.17.1", "1.20.1"}) {
            assertEquals("Objective.<init>" + head + "ZL" + MC + "network/chat/numbers/NumberFormat;)V", built(version, MC + "world/scores/Objective", head + ")V"));
        }
    }

    @Test
    void theShortExplosionDestroysBlocks() {
        String head = "(L" + MC + "world/level/Level;L" + MC + "world/entity/Entity;DDDF";
        for (String version : new String[] {"1.17.1", "1.19.2"}) {
            assertEquals("Explosion.<init>" + head + "ZL" + MC + "world/level/Explosion$BlockInteraction;)V", built(version, MC + "world/level/Explosion", head + ")V"));
        }
    }

    @Test
    void theChunkAndItsCache() {
        String chunk = "(L" + MC + "server/level/ServerLevel;L" + MC + "world/level/chunk/ProtoChunk;";
        assertEquals("LevelChunk.<init>" + chunk + "L" + MC + "world/level/chunk/LevelChunk$PostLoadProcessor;)V",
                built("1.17.1", MC + "world/level/chunk/LevelChunk", chunk + "Ljava/util/function/Consumer;)V"));
        String head = "(L" + MC + "server/level/ServerLevel;L" + MC + "world/level/storage/LevelStorageSource$LevelStorageAccess;Lcom/mojang/datafixers/DataFixer;L" + MC
                + "world/level/levelgen/structure/templatesystem/StructureTemplateManager;Ljava/util/concurrent/Executor;L" + MC + "world/level/chunk/ChunkGenerator;I";
        String tail = "ZL" + MC + "server/level/progress/ChunkProgressListener;L" + MC + "world/level/entity/ChunkStatusUpdateListener;Ljava/util/function/Supplier;)V";
        assertEquals("ServerChunkCache.<init>" + head + "I" + tail, built("1.17.1", MC + "server/level/ServerChunkCache", head + tail));
        assertEquals("addWorldborderListener", Mc1201Tables.forSource("1.17.1").renamedMember(MC + "server/players/PlayerList", "setLevel", "(L" + MC + "server/level/ServerLevel;)V"));
    }

    @Test
    void theEntityRendererAndThePlayerListEntry() {
        String c = "L" + MC + "client/";
        String tail = c + "gui/Font;" + c + "Options;" + c + "model/geom/EntityModelSet;)V";
        for (String version : new String[] {"1.17.1", "1.18.2"}) {
            assertEquals("EntityRenderDispatcher.<init>(" + c + "Minecraft;" + c + "renderer/texture/TextureManager;" + c + "renderer/entity/ItemRenderer;" + c
                            + "renderer/block/BlockRenderDispatcher;" + tail,
                    built(version, MC + "client/renderer/entity/EntityRenderDispatcher", "(" + c + "renderer/texture/TextureManager;" + c + "renderer/entity/ItemRenderer;" + tail));
            assertEquals("PlayerUpdate1192.playerInfo(L" + UPDATE + ";)" + c + "multiplayer/PlayerInfo;", built(version, MC + "client/multiplayer/PlayerInfo", "(L" + UPDATE + ";)V"));
        }
        assertEquals(UPDATE, Mc1201Tables.forSource("1.17.1").classes.get(MC + "network/protocol/game/ClientboundPlayerInfoPacket$PlayerUpdate"));
    }
}
