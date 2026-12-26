package org.kylebeep.legacyconnector;

/** A level in which nothing is in the way. */
public final class EmptyBlocks {
    private EmptyBlocks() {}

    public static net.minecraft.world.level.LevelAccessor level() {
        return (net.minecraft.world.level.LevelAccessor) java.lang.reflect.Proxy.newProxyInstance(EmptyBlocks.class.getClassLoader(),
                new Class<?>[] {net.minecraft.world.level.LevelAccessor.class}, (proxy, method, arguments) -> {
                    if (method.getName().equals("getBlockCollisions")) return java.util.List.of();
                    if (method.getReturnType() == boolean.class) return false;
                    if (method.getReturnType() == int.class) return 0;
                    return null;
                });
    }
}
