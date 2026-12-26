package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * Vanilla members a 1.16.5 library wraps for its users and 1.21.1 renamed or re-typed: the mouse's turn of the player (to 1.20.4), the selected language
 * (a LanguageInfo to 1.19.3), a map colour's shade by number (to 1.17) and two item constants (to 1.17). Each had no row, so the call was unresolved.
 */
class ClientMemberRows1165Test implements Opcodes {
    private static final String MOUSE = "net/minecraft/client/MouseHandler";
    private static final String LANGUAGES = "net/minecraft/client/resources/language/LanguageManager";
    private static final String INFO = "net/minecraft/client/resources/language/LanguageInfo";
    private static final String COLOR = "net/minecraft/world/level/material/MapColor";
    private static final String ITEMS = "net/minecraft/world/item/Items";

    /** The calls left of one virtual call with its receiver and arguments, after the tables of the source version. */
    private static List<String> migrated(String source, String owner, String name, String desc) {
        ClassNode n = new ClassNode();
        n.version = V1_8;
        n.access = ACC_PUBLIC;
        n.name = "test/Util";
        n.superName = "java/lang/Object";
        Type ret = Type.getReturnType(desc);
        Type[] args = Type.getArgumentTypes(desc);
        MethodNode m = new MethodNode(ACC_PUBLIC | ACC_STATIC, "call", "(L" + owner + ";" + desc.substring(1), null, null);
        m.instructions.add(new VarInsnNode(ALOAD, 0));
        int slot = 1;
        for (Type a : args) {
            m.instructions.add(new VarInsnNode(a.getOpcode(ILOAD), slot));
            slot += a.getSize();
        }
        m.instructions.add(new MethodInsnNode(INVOKEVIRTUAL, owner, name, desc, false));
        m.instructions.add(new InsnNode(ret.getOpcode(IRETURN)));
        n.methods.add(m);
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(n);
        Mc1201Migration.apply(n, h, Mc1201Tables.forSource(source));
        List<String> calls = new ArrayList<>();
        for (AbstractInsnNode i : m.instructions) if (i instanceof MethodInsnNode c) calls.add(c.owner + "." + c.name + c.desc);
        return calls;
    }

    /** The settings packet had getters up to 1.17.1 and the components of a record up to 1.20.1; 1.21.1's holds one ClientInformation. */
    @Test
    void theSettingsPacketIsReadThroughItsClientInformation() {
        // the transformer names the member first (under the packet's old class name), then the calls of the packet by its new name are migrated
        String old = "net/minecraft/network/protocol/game/ServerboundClientInformationPacket";
        String packet = "net/minecraft/network/protocol/common/ServerboundClientInformationPacket";
        String now = "org/kylebeep/legacyconnector/v1_20_1/migrate/ClientInformation1201.";
        for (String[] r : new String[][] {{"getViewDistance", "viewDistance", "I"}, {"getChatColors", "chatColors", "Z"}, {"getModelCustomisation", "modelCustomisation", "I"},
                {"isTextFilteringEnabled", "textFilteringEnabled", "Z"}, {"getMainHand", "mainHand", "Lnet/minecraft/world/entity/HumanoidArm;"}}) {
            String desc = "()" + r[2];
            for (String source : List.of("1.16.5", "1.17.1")) assertEquals(r[1], Mc1201Tables.forSource(source).renamedMember(old, r[0], desc), source + " " + r[0]);
            for (String source : List.of("1.16.5", "1.17.1", "1.18.2", "1.20.1")) {
                assertEquals(r[1], Mc1201Tables.forSource(source).renamedMember(old, r[1], desc), source + " " + r[1]);
                assertEquals(List.of(now + r[1] + "(L" + packet + ";)" + r[2]), migrated(source, packet, r[1], desc), source + " " + r[1]);
            }
        }
    }

    @Test
    void theMouseTurnsThePlayerThroughTheMethodThatReadsTheClock() {
        for (String source : List.of("1.16.5", "1.20.1")) {
            assertEquals(List.of(MOUSE + ".handleAccumulatedMovement()V"), migrated(source, MOUSE, "turnPlayer", "()V"), source);
        }
        // a mixin into turnPlayer means its body, which 1.21.1 has in turnPlayer(double): no rename
        assertNull(Mc1201Tables.forSource("1.20.1").members.get(MOUSE + ".turnPlayer()V"));
    }

    @Test
    void theSelectedLanguageIsSetFromItsInfo() {
        for (String source : List.of("1.16.5", "1.19.2")) {
            assertEquals(List.of("org/kylebeep/legacyconnector/v1_19_2/migrate/ClientMisc1192.setSelected(L" + LANGUAGES + ";L" + INFO + ";)V"),
                    migrated(source, LANGUAGES, "setSelected", "(L" + INFO + ";)V"), source);
        }
        // 1.20.1's own call takes the code already
        assertEquals(List.of(LANGUAGES + ".setSelected(Ljava/lang/String;)V"), migrated("1.20.1", LANGUAGES, "setSelected", "(Ljava/lang/String;)V"));
    }

    @Test
    void aMapColorShadeByNumberIsAskedByItsBrightness() {
        for (String source : List.of("1.16.5", "1.17.1")) {
            assertEquals(List.of("org/kylebeep/legacyconnector/v1_17_1/migrate/Misc1171.calculateRgbColor(L" + COLOR + ";I)I"),
                    migrated(source, COLOR, "calculateRGBColor", "(I)I"), source);
        }
    }

    @Test
    void itemConstantsRenamedIn118() {
        for (String source : List.of("1.16.5", "1.17.1")) {
            assertEquals("GLOBE_BANNER_PATTERN", Mc1201Tables.forSource(source).members.get(ITEMS + ".GLOBE_BANNER_PATTER:*"), source);
        }
        assertEquals("FLOWERING_AZALEA_LEAVES", Mc1201Tables.forSource("1.17.1").members.get(ITEMS + ".AZALEA_LEAVES_FLOWERS:*"));
    }

    /** {@code getSaturationModifier()} kept its number up to 1.20.1; 1.21.1's saturation() is nutrition * modifier * 2. */
    @Test
    void theSaturationModifierIsNoAmount() {
        String food = "net/minecraft/world/food/FoodProperties";
        for (String source : List.of("1.16.5", "1.18.2", "1.20.1")) {
            assertEquals(List.of("org/kylebeep/legacyconnector/v1_20_1/migrate/LegacyFoodFields.saturationModifier(L" + food + ";)F"),
                    migrated(source, food, "getSaturationModifier", "()F"), source);
        }
    }

    /** The cloud's colour and the effect particles of 1.20.1. */
    @Test
    void theCloudTakesTheEffectParticleInItsColour() {
        String cloud = "net/minecraft/world/entity/AreaEffectCloud", options = "Lnet/minecraft/core/particles/ParticleOptions;";
        for (String source : List.of("1.16.5", "1.20.1")) {
            assertEquals(List.of("org/kylebeep/legacyconnector/v1_20_1/migrate/EffectParticles1201.setCloudParticle(L" + cloud + ";" + options + ")V"),
                    migrated(source, cloud, "setParticle", "(" + options + ")V"), source);
        }
    }

    /** The vertical shift of a projection by width and height changed its sign in 1.17. */
    @Test
    void theProjectionOfTheOldVersions() {
        String row = "org/joml/Matrix4f.orthographic(FFFF)Lorg/joml/Matrix4f;";
        for (String source : List.of("1.14.4", "1.15.2", "1.16.5")) assertTrue(Mc1201Tables.forSource(source).calls.get(row).helper().endsWith("ClientCalls1165"), source);
        for (String source : List.of("1.17.1", "1.19.2")) assertTrue(Mc1201Tables.forSource(source).calls.get(row).helper().endsWith("MathFacade1192"), source);
    }

    /** The calls of a mod subclass's constructor that hands all its arguments on. */
    private static List<String> superCall(String source, String owner, String desc) throws Exception {
        ClassNode n = new ClassNode();
        n.version = V1_8;
        n.access = ACC_PUBLIC;
        n.name = "test/Sub";
        n.superName = owner;
        MethodNode m = new MethodNode(ACC_PUBLIC, "<init>", desc, null, null);
        m.instructions.add(new VarInsnNode(ALOAD, 0));
        int slot = 1;
        for (Type a : Type.getArgumentTypes(desc)) {
            m.instructions.add(new VarInsnNode(a.getOpcode(ILOAD), slot));
            slot += a.getSize();
        }
        m.instructions.add(new MethodInsnNode(INVOKESPECIAL, owner, "<init>", desc, false));
        m.instructions.add(new InsnNode(RETURN));
        m.maxLocals = m.maxStack = slot;
        n.methods.add(m);
        Mc1201Migration.apply(n, new Mc1201Hierarchy().add(n), Mc1201Tables.forSource(source));
        new org.objectweb.asm.tree.analysis.Analyzer<>(new org.objectweb.asm.tree.analysis.BasicVerifier()).analyze(n.name, m);
        List<String> calls = new ArrayList<>();
        for (AbstractInsnNode i : m.instructions) if (i instanceof MethodInsnNode c) calls.add(c.owner.substring(c.owner.lastIndexOf('/') + 1) + "." + c.name);
        return calls;
    }

    /** Up to 1.16.5 the particle's gravity was added to its speed each tick, since 1.17 a fraction of it is taken off. */
    @Test
    void aParticlesGravityIsConverted() throws Exception {
        String particle = "net/minecraft/client/particle/", start = "(Lnet/minecraft/client/multiplayer/ClientLevel;DDD";
        String animated = start + "L" + particle + "SpriteSet;F)V", ash = start + "FFFDDDFL" + particle + "SpriteSet;FI";
        assertEquals(List.of("Particles1165.gravity", "SimpleAnimatedParticle.<init>"), superCall("1.16.5", particle + "SimpleAnimatedParticle", animated));
        assertEquals(List.of("Particles1165.gravity", "BaseAshSmokeParticle.<init>"), superCall("1.16.5", particle + "BaseAshSmokeParticle", ash + "DZ)V"));
        // 1.14.4 and 1.15.2 gave it a Level (their smoke particle is another class)
        for (String version : new String[] {"1.14.4", "1.15.2"})
            assertEquals(List.of("Client1152.clientLevel", "Particles1165.gravity", "SimpleAnimatedParticle.<init>"),
                    superCall(version, particle + "SimpleAnimatedParticle", animated.replace("client/multiplayer/ClientLevel", "world/level/Level")), version);
        assertEquals(List.of("SimpleAnimatedParticle.<init>"), superCall("1.17.1", particle + "SimpleAnimatedParticle", animated));
        assertEquals(List.of("BaseAshSmokeParticle.<init>"), superCall("1.17.1", particle + "BaseAshSmokeParticle", ash + "FZ)V"));
        assertEquals(List.of("org/kylebeep/legacyconnector/v1_16_5/client/Particles1165.setBaseAirFriction(L" + particle + "SimpleAnimatedParticle;F)V"),
                migrated("1.16.5", particle + "SimpleAnimatedParticle", "setBaseAirFriction", "(F)V"));
    }

    /** Forge up to 36 asked the material whether a place is empty. */
    @Test
    void anEmptyPlaceIsAskedByMaterial() throws Exception {
        for (String version : new String[] {"1.14.4", "1.15.2", "1.16.5"})
            assertEquals(List.of("org/kylebeep/legacyconnector/v1_16_5/migrate/Misc1165.isEmptyBlock(Lnet/minecraft/world/level/LevelReader;Lnet/minecraft/core/BlockPos;)Z"),
                    migrated(version, "net/minecraft/world/level/Level", "isEmptyBlock", "(Lnet/minecraft/core/BlockPos;)Z"), version);
    }

    @Test
    void aModsFireballIsPlacedAfterItsSuperConstructor() throws Exception {
        assertEquals(List.of("EntityAi1165.fireballType", "LargeFireball.<init>", "EntityAi1165.placeFireball"),
                superCall("1.16.5", "net/minecraft/world/entity/projectile/LargeFireball", "(Lnet/minecraft/world/level/Level;DDDDDD)V"));
    }
}
