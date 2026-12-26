package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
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
 * Overrides of methods that later versions dropped, made final or gave another shape link and load, and are never called ({@code tools/compat/dead_overrides.py}
 * lists them). Each of these reaches the game, by a mark the layer asks or by the method of 1.21.1's shape, and its super call has a target.
 */
class IgnoredOverridesTest {
    private static final String BLOCK = "net/minecraft/world/level/block/Block", FALLING = "net/minecraft/world/level/block/FallingBlock";
    private static final String ENTITY = "net/minecraft/world/entity/Entity", BLOCK_ENTITY = "net/minecraft/world/level/block/entity/BlockEntity";
    private static final String STATE = "Lnet/minecraft/world/level/block/state/BlockState;", LEVEL = "Lnet/minecraft/world/level/Level;", POS = "Lnet/minecraft/core/BlockPos;";
    private static final String HIT = "Lnet/minecraft/world/phys/BlockHitResult;", STACK = "Lnet/minecraft/world/item/ItemStack;";
    private static final String[] ALL = {"1.14.4", "1.15.2", "1.16.5", "1.17.1", "1.18.2", "1.19.2", "1.20.1"};

    @Test
    void solidityAndOwnLight() {
        marked(BLOCK, "canOcclude", "(" + STATE + ")Z", "Occlusion1144$Source", 1);
        marked(BLOCK, "getLightColor", "(" + STATE + "Lnet/minecraft/world/level/BlockAndTintGetter;" + POS + ")I", "Occlusion1144$LightSource", 1);
    }

    @Test
    void offsetAndLootTable() {
        marked(BLOCK, "getOffsetType", "()Lnet/minecraft/world/level/block/state/BlockBehaviour$OffsetType;", "BlockAnswers1182$OffsetSource", 5);
        marked(BLOCK, "getLootTable", "()Lnet/minecraft/resources/ResourceLocation;", "BlockAnswers1182$LootSource", 2);
    }

    @Test
    void anItemThatSurvivesFire() {
        marked("net/minecraft/world/item/Item", "isFireResistant", "()Z", "ItemComponentFields1201$FireResistance", 7);
    }

    @Test
    void theDistanceABlockEntityIsDrawnAt() {
        marked(BLOCK_ENTITY, "getViewDistance", "()D", "BlockEntityViews1165$Squared", 2);
        marked(BLOCK_ENTITY, "getViewDistance", "()D", "BlockEntityViews1165$Distance", 3);
    }

    @Test
    void reshapedMethods() {
        String projectile = "Lnet/minecraft/world/entity/projectile/Projectile;";
        bridged(BLOCK, "onProjectileHit", "(" + LEVEL + STATE + HIT + "L" + ENTITY + ";)V", "onProjectileHit", "(" + LEVEL + STATE + HIT + projectile + ")V", 2);
        bridged(BLOCK, "spawnAfterBreak", "(" + STATE + LEVEL + POS + STACK + ")V", "spawnAfterBreak",
                "(" + STATE + "Lnet/minecraft/server/level/ServerLevel;" + POS + STACK + "Z)V", 2);
        bridged(FALLING, "getTickDelay", "(Lnet/minecraft/world/level/LevelReader;)I", "getDelayAfterPlace", "()I", 2);
        bridged(ENTITY, "getCollideAgainstBox", "(L" + ENTITY + ";)Lnet/minecraft/world/phys/AABB;", "canCollideWith", "(L" + ENTITY + ";)Z", 2);
        bridged(BLOCK, "handleRain", "(" + LEVEL + POS + ")V", "handlePrecipitation",
                "(" + STATE + LEVEL + POS + "Lnet/minecraft/world/level/biome/Biome$Precipitation;)V", 3);
        bridged(ENTITY, "animateHurt", "()V", "animateHurt", "(F)V", 6);
    }

    @Test
    void aVersionThatStillMadeItAPropertyIsLeftAlone() {
        assertTrue(migrated("1.16.5", BLOCK, "canOcclude", "(" + STATE + ")Z", false).interfaces.isEmpty());
        assertTrue(migrated("1.19.2", BLOCK, "getOffsetType", "()Lnet/minecraft/world/level/block/state/BlockBehaviour$OffsetType;", false).interfaces.isEmpty());
    }

    /** Until 1.17.1 every goal was asked and ticked every tick. */
    @Test
    void aGoalThatCountedEveryTick() {
        String goal = "net/minecraft/world/entity/ai/goal/Goal";
        for (int i = 0; i < ALL.length; i++) {
            ClassNode n = migrated(ALL[i], goal, "canUse", "()Z", false);
            assertEquals(i < 4 ? 1 : 0, n.methods.stream().filter(m -> m.name.equals("requiresUpdateEveryTick")).count(), ALL[i]);
            assertEquals(i < 4 ? List.of("org/kylebeep/legacyconnector/v1_17_1/migrate/Goals1171$EveryTick") : List.of(), n.interfaces, ALL[i]);
        }
        // the game's own goal answers for itself
        assertEquals(0, migrated("1.16.5", "net/minecraft/world/entity/ai/goal/MeleeAttackGoal", "canUse", "()Z", false).methods.stream()
                .filter(m -> m.name.equals("requiresUpdateEveryTick")).count());
    }

    /** The first {@code versions} source versions mark the class, and no super call names a method the game class lacks. */
    private static void marked(String owner, String name, String desc, String marker, int versions) {
        for (int i = 0; i < versions; i++) {
            ClassNode n = migrated(ALL[i], owner, name, desc, true);
            assertTrue(n.interfaces.stream().anyMatch(x -> x.endsWith("/" + marker)), ALL[i] + " " + name + ": " + n.interfaces);
            assertEquals(List.of(), missingSupers(n, name, desc), ALL[i] + " " + name);
        }
    }

    private static void bridged(String owner, String name, String desc, String now, String nowDesc, int versions) {
        for (int i = 0; i < versions; i++) {
            ClassNode n = migrated(ALL[i], owner, name, desc, true);
            assertEquals(1, n.methods.stream().filter(m -> m.name.equals(now) && m.desc.equals(nowDesc)).count(), ALL[i] + " " + name);
            assertEquals(List.of(), missingSupers(n, name, desc), ALL[i] + " " + name);
        }
    }

    private static List<String> missingSupers(ClassNode n, String name, String desc) {
        List<String> out = new ArrayList<>();
        for (MethodNode m : n.methods) {
            for (AbstractInsnNode i : m.instructions) {
                if (i instanceof MethodInsnNode c && c.getOpcode() == Opcodes.INVOKESPECIAL && c.owner.equals(n.superName) && c.name.equals(name) && c.desc.equals(desc)) out.add(name + desc);
            }
        }
        return out;
    }

    private static ClassNode migrated(String source, String owner, String name, String desc, boolean callsSuper) {
        ClassNode n = new ClassNode();
        n.version = Opcodes.V17;
        n.access = Opcodes.ACC_PUBLIC;
        n.name = "test/Sub";
        n.superName = owner;
        n.interfaces = new ArrayList<>();
        MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC, name, desc, null, null);
        Type result = Type.getReturnType(desc);
        int slot = 1;
        if (callsSuper) m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        for (Type a : Type.getArgumentTypes(desc)) {
            if (callsSuper) m.instructions.add(new VarInsnNode(a.getOpcode(Opcodes.ILOAD), slot));
            slot += a.getSize();
        }
        if (callsSuper) m.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, owner, name, desc, false));
        else m.instructions.add(new InsnNode(result.getSort() >= Type.ARRAY ? Opcodes.ACONST_NULL : Opcodes.ICONST_0));
        m.instructions.add(new InsnNode(result.getOpcode(Opcodes.IRETURN)));
        m.maxStack = m.maxLocals = slot + 2;
        n.methods.add(m);
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(n);
        Mc1201Migration.apply(n, h, Mc1201Tables.forSource(source));
        return n;
    }
}
