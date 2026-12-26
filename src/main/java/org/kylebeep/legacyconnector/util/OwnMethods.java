package org.kylebeep.legacyconnector.util;

import java.io.InputStream;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.spongepowered.asm.mixin.throwables.MixinError;

/**
 * What a mod class declares itself. {@code getDeclaredMethod(s)} loads the types of all the methods of a class, whichever was asked for: one method that
 * names a class of an absent optional mod, or a client class on a dedicated server, and the question fails ({@link LinkageError}, or the dist cleaner's
 * {@link RuntimeException}). The old games never asked, so such a mod ran there. Here the class file answers when reflection cannot: names and
 * descriptors only, no other class is loaded. Nothing here throws for such a class.
 */
public final class OwnMethods {
    private OwnMethods() {
    }

    /** The method as called on a {@code type}, and the class that declares it. */
    public record Found(MethodHandle handle, Class<?> declaredBy) {}

    /** The method {@code name} of {@code type} (its own or inherited), or null when there is none that can be reached. Only that method is resolved. */
    public static Found find(Class<?> type, String name, MethodType desc) {
        try {
            OwnMethods.class.getModule().addReads(type.getModule());
            MethodHandles.Lookup lookup = MethodHandles.privateLookupIn(type, MethodHandles.lookup());
            MethodHandle h = lookup.findVirtual(type, name, desc);
            Class<?> by = lookup.revealDirect(h).getDeclaringClass();
            return new Found(h, by == type ? declarer(type, name, desc) : by);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError | MixinError e) {
            return null;
        }
    }

    /**
     * Who declares a method the JVM attributes to {@code type}: that class, or the interface whose default it inherits (the JVM names the class asked for
     * such a default too, also when a super class brings the interface in). A method only a mixin added, on a class that cannot be reflected, is not in the
     * class file: it counts as the class's own unless an interface has a method of that shape. The class file is asked first: reflection would load the type
     * that failed again.
     */
    private static Class<?> declarer(Class<?> type, String name, MethodType desc) {
        if (inFile(type, name, desc) || declares(type, name, desc.parameterArray())) return type;
        for (Class<?> c = type; c != null; c = c.getSuperclass()) {
            Class<?> in = interfaceOf(c, name, desc);
            if (in != null) return in;
        }
        return type;
    }

    private static Class<?> interfaceOf(Class<?> c, String name, MethodType desc) {
        for (Class<?> i : c.getInterfaces()) {
            if (inFile(i, name, desc) || declares(i, name, desc.parameterArray())) return i;
            Class<?> above = interfaceOf(i, name, desc);
            if (above != null) return above;
        }
        return null;
    }

    private static boolean inFile(Class<?> owner, String name, MethodType desc) {
        String d = desc.toMethodDescriptorString();
        for (Sig s : ofFile(owner)) if (s.name.equals(name) && s.desc.equals(d)) return true;
        return false;
    }

    /** A declared method, by name and descriptor. */
    public record Sig(int access, String name, String desc) {
        public boolean isStatic() {
            return Modifier.isStatic(access);
        }

        public boolean isBridge() {
            return (access & Opcodes.ACC_BRIDGE) != 0;
        }

        public boolean isSynthetic() {
            return (access & Opcodes.ACC_SYNTHETIC) != 0;
        }

        public boolean isAbstract() {
            return Modifier.isAbstract(access);
        }

        public int count() {
            return Type.getArgumentTypes(desc).length;
        }

        /** Whether parameter {@code i} is that class. */
        public boolean takes(int i, Class<?> type) {
            Type[] types = Type.getArgumentTypes(desc);
            return i >= 0 && i < types.length && types[i].getDescriptor().equals(type.descriptorString());
        }

        public boolean returns(Class<?> type) {
            return Type.getReturnType(desc).getDescriptor().equals(type.descriptorString());
        }
    }

    /** Every method {@code owner} declares; empty when neither reflection nor the class file can tell. */
    public static List<Sig> of(Class<?> owner) {
        try {
            List<Sig> out = new ArrayList<>();
            for (Method m : Declared.methods(owner)) out.add(new Sig(m.getModifiers(), m.getName(), Type.getMethodDescriptor(m)));
            return out;
        } catch (LinkageError | RuntimeException e) {
            return ofFile(owner);
        }
    }

    /** The methods of the class file (without what a mixin added at run time). */
    static List<Sig> ofFile(Class<?> owner) {
        List<Sig> out = new ArrayList<>();
        String resource = owner.getName().replace('.', '/') + ".class";
        ClassLoader loader = owner.getClassLoader();
        try (InputStream in = loader != null ? loader.getResourceAsStream(resource) : ClassLoader.getSystemResourceAsStream(resource)) {
            if (in == null) return out;
            new ClassReader(in).accept(new ClassVisitor(Opcodes.ASM9) {
                @Override
                public MethodVisitor visitMethod(int access, String name, String desc, String signature, String[] exceptions) {
                    if (!name.startsWith("<")) out.add(new Sig(access, name, desc));
                    return null;
                }
            }, ClassReader.SKIP_CODE | ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
        } catch (java.io.IOException | RuntimeException e) {
            return List.of();
        }
        return out;
    }

    /** Whether {@code owner} itself declares a method of that name with exactly these parameters. */
    public static boolean declares(Class<?> owner, String name, Class<?>... params) {
        try {
            Declared.method(owner, name, params);
            return true;
        } catch (NoSuchMethodException e) {
            return false;
        } catch (LinkageError | RuntimeException e) {
            StringBuilder wanted = new StringBuilder("(");
            for (Class<?> p : params) wanted.append(p.descriptorString());
            String head = wanted.append(')').toString();
            for (Sig s : ofFile(owner)) if (s.name.equals(name) && s.desc.startsWith(head)) return true;
            return false;
        }
    }

    /** Whether {@code owner} itself declares a method {@code wanted} accepts. */
    public static boolean declaresAny(Class<?> owner, Predicate<Sig> wanted) {
        for (Sig s : of(owner)) if (wanted.test(s)) return true;
        return false;
    }

    /** The first instance method {@code owner} itself declares that {@code wanted} accepts, as a handle of (receiver, arguments), or null. */
    public static MethodHandle own(Class<?> owner, Predicate<Sig> wanted) {
        for (Sig s : of(owner)) {
            if (s.isStatic() || !wanted.test(s)) continue;
            MethodHandle handle = handle(owner, s);
            if (handle != null) return handle;
        }
        return null;
    }

    /** {@link #own(Class, Predicate)} by name and exact parameters, any return type. */
    public static MethodHandle own(Class<?> owner, String name, Class<?>... params) {
        return own(owner, s -> {
            if (!s.name.equals(name) || s.count() != params.length) return false;
            for (int i = 0; i < params.length; i++) if (!s.takes(i, params[i])) return false;
            return true;
        });
    }

    /** The handle of an instance method of {@code owner} (a call is virtual); only its own types are loaded. Null when they do not load. */
    public static MethodHandle handle(Class<?> owner, Sig method) {
        try {
            return resolved(owner, method.name, MethodType.fromMethodDescriptorString(method.desc, owner.getClassLoader()));
        } catch (RuntimeException | LinkageError | MixinError e) {   // TypeNotPresentException: a class of an absent mod
            return null;
        }
    }

    /** The virtual method of exactly that type {@code owner} itself declares, or null; no other method of the class is looked at. */
    public static MethodHandle resolved(Class<?> owner, String name, MethodType type) {
        Found found = find(owner, name, type);
        return found != null && found.declaredBy == owner ? found.handle.asFixedArity() : null;
    }

    /** Calls the method on the receiver; what it throws comes through unchanged (a checked exception as the cause of an IllegalStateException). */
    public static Object invoke(MethodHandle method, Object receiver, Object... args) {
        Object[] all = new Object[args.length + 1];
        all[0] = receiver;
        System.arraycopy(args, 0, all, 1, args.length);
        try {
            return method.invokeWithArguments(all);
        } catch (RuntimeException | Error e) {
            throw e;
        } catch (Throwable e) {
            throw new IllegalStateException(e);
        }
    }
}
