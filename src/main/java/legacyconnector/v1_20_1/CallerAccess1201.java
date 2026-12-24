package legacyconnector.v1_20_1;

/**
 * Java's reflective access checks ({@code Field.get}, {@code Method.invoke}) are caller-sensitive: a mod reading its own private field without
 * {@code setAccessible} is allowed, because the caller is the field's class. The translator routes those calls through {@link Early1201}, which makes the
 * layer the caller, and the same read failed with an {@link IllegalAccessException} (Cataclysm's biome config: "cannot access a member ... with
 * modifiers private static", its biome config files were never written). When a routed call is refused, the access is judged as Java would have
 * judged it for the mod code that made the call; if that code may reach the member, the member is opened and the call made again. Names no game class
 * ({@link Early1201} runs in mixin config plugins).
 */
final class CallerAccess1201 {
    private CallerAccess1201() {}

    private static final StackWalker WALKER = StackWalker.getInstance(StackWalker.Option.RETAIN_CLASS_REFERENCE);

    /** The first class on the stack that is neither this class nor {@link Early1201}: the mod code whose call was routed here. */
    static Class<?> caller() {
        return WALKER.walk(frames -> frames.map(StackWalker.StackFrame::getDeclaringClass)
                .filter(c -> c != CallerAccess1201.class && c != Early1201.class).findFirst().orElse(null));
    }

    /**
     * Whether {@code caller} may use {@code member} of an object of class {@code receiverClass} (null for a static member) under the JLS access rules
     * (6.6): public, private within one nest, package access within one runtime package, protected also from a subclass (for an instance member only
     * through a receiver of the caller's class).
     */
    static boolean allowed(Class<?> caller, java.lang.reflect.Member member, Class<?> receiverClass) {
        if (caller == null) return false;
        Class<?> owner = member.getDeclaringClass();
        if (!classAllowed(caller, owner)) return false;
        int m = member.getModifiers();
        if (java.lang.reflect.Modifier.isPublic(m)) return true;
        if (java.lang.reflect.Modifier.isPrivate(m)) return caller.getNestHost() == owner.getNestHost();
        if (samePackage(caller, owner)) return true;
        if (!java.lang.reflect.Modifier.isProtected(m) || !owner.isAssignableFrom(caller)) return false;
        return java.lang.reflect.Modifier.isStatic(m) || receiverClass == null || caller.isAssignableFrom(receiverClass)
                || member instanceof java.lang.reflect.Constructor<?>;
    }

    private static boolean classAllowed(Class<?> caller, Class<?> owner) {
        if (java.lang.reflect.Modifier.isPublic(owner.getModifiers()) && (owner.getEnclosingClass() == null || classAllowed(caller, owner.getEnclosingClass()))) {
            return true;
        }
        return samePackage(caller, owner) || caller.getNestHost() == owner.getNestHost();
    }

    private static boolean samePackage(Class<?> a, Class<?> b) {
        return a.getClassLoader() == b.getClassLoader() && a.getPackageName().equals(b.getPackageName());
    }

    /**
     * After a refused routed call: opens {@code member} when the calling mod code may use it, so the call can be made again. False when it may not (the
     * caller gets the refusal it would have got from Java) or the member cannot be opened.
     */
    static boolean openFor(java.lang.reflect.AccessibleObject object, Object target) {
        if (!(object instanceof java.lang.reflect.Member member)) return false;
        if (!allowed(caller(), member, target == null ? null : target.getClass())) return false;
        try {
            object.setAccessible(true);
            return true;
        } catch (RuntimeException e) {   // InaccessibleObjectException (a package not opened) or a security refusal
            return false;
        }
    }
}
