package org.kylebeep.legacyconnector.loader.transform;

import java.util.List;
import java.util.Map;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * Base classes for a 1.16 mod's subclasses of Minecraft classes that are records in 1.21.1 ({@code DimensionType}, {@code WorldGenSettings}): 1.16 mods
 * extended them to reach the protected constructor (a dimension type of their own, a hidden world type's settings). javac refuses to extend a record, so
 * the base class is written into the translated jar, in the package of the subclass, like the {@code ItemPredicate} stand-in; the access transformer
 * takes {@code final} off the record. The base class has the 1.16 constructors: each makes the record with the layer's factory for that constructor
 * (the one the {@code new} call rows use), then passes the record's parts to the record's own constructor, so the subclass is the same record. A
 * factory that keeps more than the record holds (a dimension type's dragon fight and biome zoomer) hands it to the subclass instance through
 * {@code adopt(made, this)}.
 * <pre>
 * public class $LegacyDimensionType extends DimensionType {
 *     public $LegacyDimensionType(legacy parts...) {
 *         DimensionType made = DimensionTypes1165.create(legacy parts...);
 *         super(made.fixedTime(), made.hasSkyLight(), ...);
 *         DimensionTypes1165.adopt(made, this);
 *     }
 * }
 * </pre>
 */
final class RecordStandIns1165 {
    private RecordStandIns1165() {}

    /** One 1.16 constructor: its descriptor (final names) and the layer's static factory taking the same arguments and answering the record. */
    record Legacy(String desc, String factoryOwner, String factoryName) {
    }

    /** A record host: its components (accessor name and return descriptor, in order), the 1.16 constructors, and an optional adopt helper. */
    record Host(String simpleName, List<String[]> components, List<Legacy> constructors, String adoptOwner, String adoptName) {
        String canonicalDesc() {
            StringBuilder b = new StringBuilder("(");
            for (String[] c : components) b.append(c[1]);
            return b.append(")V").toString();
        }
    }

    private static final String DIM = "org/kylebeep/legacyconnector/v1_16_5/world/DimensionTypes1165";
    private static final String GEN = "org/kylebeep/legacyconnector/v1_16_5/world/Generators1165";
    private static final String REC = "org/kylebeep/legacyconnector/v1_20_1/migrate/RecordFactories1201";

    static final Map<String, Host> HOSTS = Map.of(
            "net/minecraft/world/level/dimension/DimensionType", new Host("DimensionType",
                    List.of(new String[] {"fixedTime", "Ljava/util/OptionalLong;"}, new String[] {"hasSkyLight", "Z"}, new String[] {"hasCeiling", "Z"},
                            new String[] {"ultraWarm", "Z"}, new String[] {"natural", "Z"}, new String[] {"coordinateScale", "D"},
                            new String[] {"bedWorks", "Z"}, new String[] {"respawnAnchorWorks", "Z"}, new String[] {"minY", "I"},
                            new String[] {"height", "I"}, new String[] {"logicalHeight", "I"}, new String[] {"infiniburn", "Lnet/minecraft/tags/TagKey;"},
                            new String[] {"effectsLocation", "Lnet/minecraft/resources/ResourceLocation;"}, new String[] {"ambientLight", "F"},
                            new String[] {"monsterSettings", "Lnet/minecraft/world/level/dimension/DimensionType$MonsterSettings;"}),
                    List.of(new Legacy("(Ljava/util/OptionalLong;ZZZZDZZZZILnet/minecraft/resources/ResourceLocation;Lnet/minecraft/resources/ResourceLocation;F)V",
                                    DIM, "create"),
                            new Legacy("(Ljava/util/OptionalLong;ZZZZDZZZZZILorg/kylebeep/legacyconnector/v1_17_1/world/BiomeZoomer1171;"
                                    + "Lnet/minecraft/resources/ResourceLocation;Lnet/minecraft/resources/ResourceLocation;F)V", DIM, "create")),
                    DIM, "adopt"),
            "net/minecraft/world/level/levelgen/WorldGenSettings", new Host("WorldGenSettings",
                    List.of(new String[] {"options", "Lnet/minecraft/world/level/levelgen/WorldOptions;"},
                            new String[] {"dimensions", "Lnet/minecraft/world/level/levelgen/WorldDimensions;"}),
                    List.of(new Legacy("(JZZLnet/minecraft/core/MappedRegistry;)V", GEN, "worldGenSettings")),
                    null, null),
            // 1.19.2/1.20.1 classes that are records since 1.20.5: a mod's food component, its own entity flag or entity type predicate
            "net/minecraft/world/food/FoodProperties", new Host("FoodProperties",
                    List.of(new String[] {"nutrition", "I"}, new String[] {"saturation", "F"}, new String[] {"canAlwaysEat", "Z"},
                            new String[] {"eatSeconds", "F"}, new String[] {"usingConvertsTo", "Ljava/util/Optional;"}, new String[] {"effects", "Ljava/util/List;"}),
                    List.of(new Legacy("(IFZZZLjava/util/List;)V", REC, "food")),
                    null, null),
            "net/minecraft/advancements/critereon/EntityFlagsPredicate", new Host("EntityFlagsPredicate",
                    List.of(new String[] {"isOnGround", "Ljava/util/Optional;"}, new String[] {"isOnFire", "Ljava/util/Optional;"},
                            new String[] {"isCrouching", "Ljava/util/Optional;"}, new String[] {"isSprinting", "Ljava/util/Optional;"},
                            new String[] {"isSwimming", "Ljava/util/Optional;"}, new String[] {"isFlying", "Ljava/util/Optional;"},
                            new String[] {"isBaby", "Ljava/util/Optional;"}),
                    List.of(new Legacy("(Ljava/lang/Boolean;Ljava/lang/Boolean;Ljava/lang/Boolean;Ljava/lang/Boolean;Ljava/lang/Boolean;)V", REC, "entityFlags")),
                    null, null),
            "net/minecraft/advancements/critereon/EntityTypePredicate", new Host("EntityTypePredicate",
                    List.<String[]>of(new String[] {"types", "Lnet/minecraft/core/HolderSet;"}),
                    List.of(new Legacy("()V", REC, "entityTypes")),
                    null, null),
            // a mod's own tooltip data on the bundle's (a key ring's contents), which keeps the tooltip factories apart by its class
            "net/minecraft/world/inventory/tooltip/BundleTooltip", new Host("BundleTooltip",
                    List.<String[]>of(new String[] {"contents", "Lnet/minecraft/world/item/component/BundleContents;"}),
                    List.of(new Legacy("(Lnet/minecraft/core/NonNullList;I)V", "org/kylebeep/legacyconnector/v1_20_1/migrate/Round19Compat", "newBundleTooltip")),
                    null, null));

    /**
     * A class extending one of the hosts gets the stand-in as its superclass; its super constructor calls follow. Answers the stand-in's name (to be
     * generated with {@link #generate}), or null when the class extends no host.
     */
    static String swapSuper(ClassNode node) {
        if (node.superName == null) return null;   // module-info and java/lang/Object have none; Map.of rejects a null key
        Host host = HOSTS.get(node.superName);
        if (host == null) return null;
        String record = node.superName;
        int slash = node.name.lastIndexOf('/');
        String standIn = (slash < 0 ? "" : node.name.substring(0, slash + 1)) + "$Legacy" + host.simpleName();
        for (MethodNode m : node.methods) {
            if (!m.name.equals("<init>") || m.instructions == null) continue;
            for (AbstractInsnNode in : m.instructions.toArray()) {
                if (in instanceof MethodInsnNode call && call.getOpcode() == Opcodes.INVOKESPECIAL && call.owner.equals(record) && call.name.equals("<init>")) {
                    call.owner = standIn;
                }
            }
        }
        node.superName = standIn;
        return standIn;
    }

    /** The host record a stand-in name stands for (by its simple name), or null. */
    static String hostOf(String standIn) {
        String simple = standIn.substring(standIn.lastIndexOf('/') + 1);
        for (var e : HOSTS.entrySet()) {
            if (simple.equals("$Legacy" + e.getValue().simpleName())) return e.getKey();
        }
        return null;
    }

    static byte[] generate(String name, String record) {
        Host host = HOSTS.get(record);
        ClassWriter cw = new ClassWriter(ClassWriter.COMPUTE_FRAMES | ClassWriter.COMPUTE_MAXS);
        cw.visit(Opcodes.V21, Opcodes.ACC_PUBLIC | Opcodes.ACC_SUPER, name, null, record, null);
        for (Legacy legacy : host.constructors()) {
            MethodVisitor m = cw.visitMethod(Opcodes.ACC_PUBLIC, "<init>", legacy.desc(), null, null);
            m.visitCode();
            Type[] args = Type.getArgumentTypes(legacy.desc());
            int slot = 1;
            for (Type a : args) {
                m.visitVarInsn(a.getOpcode(Opcodes.ILOAD), slot);
                slot += a.getSize();
            }
            String made = "L" + record + ";";
            m.visitMethodInsn(Opcodes.INVOKESTATIC, legacy.factoryOwner(), legacy.factoryName(), legacy.desc().substring(0, legacy.desc().indexOf(')') + 1) + made,
                    false);
            int local = slot;
            m.visitVarInsn(Opcodes.ASTORE, local);
            m.visitVarInsn(Opcodes.ALOAD, 0);
            for (String[] c : host.components()) {
                m.visitVarInsn(Opcodes.ALOAD, local);
                m.visitMethodInsn(Opcodes.INVOKEVIRTUAL, record, c[0], "()" + c[1], false);
            }
            m.visitMethodInsn(Opcodes.INVOKESPECIAL, record, "<init>", host.canonicalDesc(), false);
            if (host.adoptOwner() != null) {
                m.visitVarInsn(Opcodes.ALOAD, local);
                m.visitVarInsn(Opcodes.ALOAD, 0);
                m.visitMethodInsn(Opcodes.INVOKESTATIC, host.adoptOwner(), host.adoptName(), "(" + made + made + ")V", false);
            }
            m.visitInsn(Opcodes.RETURN);
            m.visitMaxs(0, 0);
            m.visitEnd();
        }
        cw.visitEnd();
        return cw.toByteArray();
    }
}
