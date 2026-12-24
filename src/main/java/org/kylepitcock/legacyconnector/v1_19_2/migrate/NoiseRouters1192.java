package org.kylepitcock.legacyconnector.v1_19_2.migrate;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.NoiseRouter;
import net.minecraft.world.level.levelgen.NoiseRouterData;
import net.minecraft.world.level.levelgen.synth.NormalNoise;
import org.kylepitcock.legacyconnector.v1_20_1.migrate.Round7Compat;

/**
 * Forward stage C (1.19.2 to 1.20.1): 1.19.2's {@code NoiseRouterData} built its routers from the density function registry ({@code overworld(Registry, large,
 * amplified)}, {@code nether(Registry)}, ...); 1.19.3 passes lookups of the density functions and noises instead. A mod reaches these protected methods by
 * reflection ({@code ObfuscationReflectionHelper.findMethod(NoiseRouterData.class, ..., Registry.class, ...)}): the lookup answers with the method of the same
 * name and parameters here, which a {@code Method.invoke(null, args)} calls like the original, and which builds the router with vanilla's own method.
 */
public final class NoiseRouters1192 {
    private NoiseRouters1192() {
    }

    /** {@code ObfuscationReflectionHelper.findMethod} of a 1.19.2 jar: the 1.19.2 router methods resolve here, everything else as for 1.20.1. */
    public static Method findMethod(Class<?> clazz, String name, Class<?>... params) {
        Method adapter = ReflectiveAdapters1192.find(clazz, name, params == null ? new Class<?>[0] : params);
        if (adapter != null) return adapter;
        // 1.18.2's router methods took the noise settings (overworld(NoiseSettings, boolean), overworldWithoutCaves(NoiseSettings), ...)
        if (clazz == NoiseRouterData.class && params != null && params.length > 0 && params[0] == net.minecraft.world.level.levelgen.NoiseSettings.class) {
            Method old = org.kylepitcock.legacyconnector.v1_18_2.world.Noise1182.routerMethod(name, params);
            if (old != null) return old;
        }
        if (clazz == NoiseRouterData.class && params != null && params.length > 0 && params[0] == Registry.class) {
            try {
                return NoiseRouters1192.class.getMethod(name, params);
            } catch (NoSuchMethodException e) {
                // not one of 1.19.2's router methods: the normal lookup reports it
            }
        }
        return Round7Compat.findMethod(clazz, name, params);
    }

    public static NoiseRouter overworld(Registry<DensityFunction> densities, boolean large, boolean amplified) {
        return call("overworld", densities, true, large, amplified);
    }

    public static NoiseRouter nether(Registry<DensityFunction> densities) {
        return call("nether", densities, true);
    }

    public static NoiseRouter caves(Registry<DensityFunction> densities) {
        return call("caves", densities, true);
    }

    public static NoiseRouter floatingIslands(Registry<DensityFunction> densities) {
        return call("floatingIslands", densities, true);
    }

    public static NoiseRouter end(Registry<DensityFunction> densities) {
        return call("end", densities, false);
    }

    private static NoiseRouter call(String name, Registry<DensityFunction> densities, boolean noises, boolean... flags) {
        HolderGetter<DensityFunction> df = BuiltinRegistries1192.lookupOf(densities);
        Object[] args = new Object[(noises ? 2 : 1) + flags.length];
        Class<?>[] types = new Class<?>[args.length];
        args[0] = df;
        types[0] = HolderGetter.class;
        int i = 1;
        if (noises) {
            HolderGetter<NormalNoise.NoiseParameters> nz = BuiltinRegistries1192.lookupBeside(densities, Registries.NOISE);
            args[i] = nz;
            types[i++] = HolderGetter.class;
        }
        for (boolean f : flags) {
            args[i] = f;
            types[i++] = boolean.class;
        }
        try {
            Method m = net.neoforged.fml.util.ObfuscationReflectionHelper.findMethod(NoiseRouterData.class, name, types);
            return (NoiseRouter) m.invoke(null, args);
        } catch (InvocationTargetException e) {
            throw e.getCause() instanceof RuntimeException r ? r : new IllegalStateException(e.getCause());
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
    }
}
