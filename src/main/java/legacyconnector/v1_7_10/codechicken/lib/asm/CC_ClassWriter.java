package legacyconnector.v1_7_10.codechicken.lib.asm;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_7_10.net.minecraft.launchwrapper.Launch;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;

/**
 * CodeChickenLib's class writer: computing stack frames needs the common superclass of two types, which it finds by reading class files instead of
 * loading the classes (a class of the client can be named in code written on a server).
 */
public class CC_ClassWriter extends ClassWriter {
    private static final String OBJECT = "java/lang/Object";

    public CC_ClassWriter(int flags) {
        super(flags);
    }

    /** {@code runtime} told the library which set of names the types carry; there is only one here. */
    public CC_ClassWriter(int flags, boolean runtime) {
        super(flags);
    }

    @Override
    protected String getCommonSuperClass(String type1, String type2) {
        if (isA(type2, type1)) return type1;
        for (String t = type1; t != null; t = parents(t).superName) {
            if (isA(type2, t)) return t;
        }
        return OBJECT;
    }

    /** Whether the type is the other one, extends it or implements it. */
    private static boolean isA(String type, String other) {
        if (other.equals(OBJECT)) return true;
        for (String t = type; t != null; ) {
            if (t.equals(other)) return true;
            Parents p = parents(t);
            for (String i : p.interfaces) if (isA(i, other)) return true;
            t = p.superName;
        }
        return false;
    }

    private record Parents(String superName, List<String> interfaces) {
    }

    private static Parents parents(String type) {
        if (type.equals(OBJECT)) return new Parents(null, List.of());
        ClassLoader game = CC_ClassWriter.class.getClassLoader();
        try (InputStream in = game == null ? null : game.getResourceAsStream(type + ".class")) {
            if (in != null) {
                ClassReader r = new ClassReader(in);
                return new Parents(r.getSuperName(), List.of(r.getInterfaces()));
            }
        } catch (IOException | IllegalArgumentException e) {
            // unreadable, or a class file newer than the reader: ask the loaded class
        }
        // the JDK's classes and those a mod assembled and defined itself have no file there
        try {
            Class<?> c = Class.forName(type.replace('/', '.'), false, Launch.classLoader);
            List<String> interfaces = new ArrayList<>();
            for (Class<?> i : c.getInterfaces()) interfaces.add(i.getName().replace('.', '/'));
            return new Parents(c.getSuperclass() == null ? OBJECT : c.getSuperclass().getName().replace('.', '/'), interfaces);
        } catch (ClassNotFoundException | LinkageError | RuntimeException e) {
            return new Parents(OBJECT, List.of());
        }
    }
}
