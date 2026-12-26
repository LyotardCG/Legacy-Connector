package org.kylebeep.legacyconnector.core.worldgen;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

/**
 * The name an old mod itself gives a structure: a {@code MapGenStructure} answers {@code getStructureName} ("Dreadlands Mineshaft"). A generator the
 * layer places is asked. One of a mod dimension is made with the dimension, too late for the names, so its answer is read from its code, and the
 * pieces it builds with are found from there: the generator makes a {@code StructureStart}, which makes its first pieces, which make the others.
 */
final class MapStructureNames {
    /** @param generator the class (internal name) of the MapGenStructure, @param name what it calls its structure */
    record Building(String generator, String name, boolean first) {}

    private MapStructureNames() {}

    /**
     * @param parents every mod class to the class it extends (internal names)
     * @param code    a mod class's bytes, or null
     * @return each piece class that belongs to exactly one named generator; {@code first} for the pieces its start makes
     */
    static Map<String, Building> read(Map<String, String> parents, Function<String, byte[]> code) {
        Map<String, Building> out = new HashMap<>();
        Set<String> several = new HashSet<>();
        for (String type : new java.util.TreeSet<>(parents.keySet())) {
            if (!built(parents, type, "MapGen")) continue;
            String name = name(parents, code, type);
            if (name == null || name.isBlank()) continue;
            Map<String, Boolean> pieces = new HashMap<>();
            Set<String> seen = new HashSet<>(Set.of(type));
            ArrayDeque<String> open = new ArrayDeque<>(seen);
            while (!open.isEmpty()) {
                String at = open.poll();
                boolean byStart = built(parents, at, "StructureStart");
                for (String made : made(code.apply(at))) {
                    if (!parents.containsKey(made) || built(parents, made, "MapGen")) continue;
                    boolean start = built(parents, made, "StructureStart"), piece = !start && built(parents, made, "Structure", "Component");
                    // the class a building's pieces are nested in picks them in methods of its own
                    if (!start && !piece && LegacyStructureClasses.building(made + "$") == null) continue;
                    if (piece) pieces.merge(made, byStart, Boolean::logicalOr);
                    if (seen.add(made)) open.add(made);
                }
            }
            pieces.forEach((piece, first) -> {
                Building before = out.putIfAbsent(piece, new Building(type, name, first));
                if (before != null) several.add(piece);
            });
        }
        out.keySet().removeAll(several);
        return out;
    }

    /** Whether the first class up from {@code type} that is no mod's is one of the game's structure classes whose name starts like that. */
    private static boolean built(Map<String, String> parents, String type, String... starts) {
        String up = parents.get(type);
        for (int guard = 0; up != null && parents.containsKey(up) && guard < 32; guard++) up = parents.get(up);
        if (up == null || !up.startsWith("legacyconnector/") || !up.contains("/world/gen/structure/")) return false;
        String simple = up.substring(up.lastIndexOf('/') + 1);
        for (String s : starts) if (simple.startsWith(s)) return true;
        return false;
    }

    /** What {@code getStructureName} of the generator or a mod class above it returns, when that is a constant. */
    private static String name(Map<String, String> parents, Function<String, byte[]> code, String type) {
        for (String at = type; parents.containsKey(at); at = parents.get(at)) {
            byte[] bytes = code.apply(at);
            if (bytes == null) return null;
            String[] name = {null};
            boolean[] has = {false};
            new ClassReader(bytes).accept(new ClassVisitor(Opcodes.ASM9) {
                @Override
                public MethodVisitor visitMethod(int access, String n, String desc, String sig, String[] ex) {
                    if (!desc.equals("()Ljava/lang/String;") || !n.equals("getStructureName") && !n.equals("func_143025_a")) return null;
                    has[0] = true;
                    return new MethodVisitor(Opcodes.ASM9) {
                        private Object last;

                        @Override
                        public void visitLdcInsn(Object value) {
                            last = value;
                        }

                        @Override
                        public void visitInsn(int op) {
                            if (op == Opcodes.ARETURN && last instanceof String s && name[0] == null) name[0] = s;
                            last = null;
                        }
                    };
                }
            }, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
            if (has[0]) return name[0];
        }
        return null;
    }

    /** The classes a class makes objects of, calls a static method of or names in a list ({@code Piece.class}). */
    private static Set<String> made(byte[] bytes) {
        Set<String> out = new java.util.LinkedHashSet<>();
        if (bytes == null) return out;
        new ClassReader(bytes).accept(new ClassVisitor(Opcodes.ASM9) {
            @Override
            public MethodVisitor visitMethod(int access, String n, String desc, String sig, String[] ex) {
                return new MethodVisitor(Opcodes.ASM9) {
                    @Override
                    public void visitTypeInsn(int op, String type) {
                        if (op == Opcodes.NEW) out.add(type);
                    }

                    @Override
                    public void visitMethodInsn(int op, String owner, String m, String d, boolean itf) {
                        if (op == Opcodes.INVOKESTATIC) out.add(owner);
                    }

                    @Override
                    public void visitLdcInsn(Object value) {
                        if (value instanceof org.objectweb.asm.Type t && t.getSort() == org.objectweb.asm.Type.OBJECT) out.add(t.getInternalName());
                    }
                };
            }
        }, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
        return out;
    }
}
