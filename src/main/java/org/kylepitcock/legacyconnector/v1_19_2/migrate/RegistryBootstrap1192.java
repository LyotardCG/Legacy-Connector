package org.kylepitcock.legacyconnector.v1_19_2.migrate;

import net.minecraft.core.Registry;

/**
 * 1.19.2's {@code Registry.RegistryBootstrap<T>}: fills a registry made in code and returns its default entry. 1.21.1 keeps that shape only in a
 * package-private interface of {@code BuiltInRegistries}; {@code RegistrySetBuilder.RegistryBootstrap} is another contract ({@code run(BootstrapContext)}),
 * so mods' bootstraps (lambdas of {@code run(Registry)}) implement this one ({@code forward/1.19.2/mc-classes.tsv}).
 */
@FunctionalInterface
public interface RegistryBootstrap1192<T> {
    Object run(Registry<T> registry);
}
