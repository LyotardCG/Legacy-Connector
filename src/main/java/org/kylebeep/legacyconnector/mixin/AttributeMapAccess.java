package org.kylebeep.legacyconnector.mixin;

import java.util.Map;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeMap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

/** For {@code registerAttribute} of 1.15.2, which adds an attribute to one entity's map. */
@Mixin(AttributeMap.class)
public interface AttributeMapAccess {
    @Accessor("attributes")
    Map<Holder<Attribute>, AttributeInstance> legacyconnector$attributes();

    @Invoker("onAttributeModified")
    void legacyconnector$modified(AttributeInstance instance);
}
