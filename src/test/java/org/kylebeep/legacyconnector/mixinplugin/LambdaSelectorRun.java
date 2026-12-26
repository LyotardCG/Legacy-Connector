package org.kylebeep.legacyconnector.mixinplugin;

import java.io.InputStream;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;
import org.spongepowered.asm.mixin.injection.selectors.ElementNode;
import org.spongepowered.asm.mixin.injection.selectors.ITargetSelector;
import org.spongepowered.asm.mixin.injection.selectors.TargetSelector;

/**
 * Lets the real Mixin parse the selector in the second argument and prints the selector's class and every method of the class in the first argument that it
 * matches. In a JVM of its own: Mixin wants a host service, and the test process has none.
 */
public final class LambdaSelectorRun {
    private LambdaSelectorRun() {}

    public static void main(String[] args) throws Exception {
        LambdaSelector.register();
        LambdaSelector.register(); // every config of the layer loads the plugin
        ITargetSelector selector = TargetSelector.parse(args[1], null).validate().attach(null);
        System.out.println("selector=" + selector.getClass().getSimpleName());
        ClassNode node = new ClassNode();
        try (InputStream in = LambdaSelectorRun.class.getClassLoader().getResourceAsStream(args[0] + ".class")) {
            new ClassReader(in).accept(node, 0);
        }
        for (MethodNode m : node.methods) if (selector.match(ElementNode.of(node, m)).isExactMatch()) System.out.println("hit=" + m.name);
        System.out.println("done");
    }
}
