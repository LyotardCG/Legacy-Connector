package org.kylepitcock.legacyconnector.mixin;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.VertexConsumer;
import org.kylepitcock.legacyconnector.core.client.StaleBuilders;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A write to a builder the buffer source ended goes to the builder that followed it ({@link StaleBuilders}); a building builder is untouched. */
@Mixin(BufferBuilder.class)
public abstract class BufferBuilderStaleForwardMixin implements StaleBuilders.Link {
    @Shadow
    private boolean building;

    @Unique
    private BufferBuilder legacyconnector$next;

    @Override
    public Object legacyconnector$successor() {
        return legacyconnector$next;
    }

    @Override
    public void legacyconnector$setSuccessor(Object next) {
        legacyconnector$next = next instanceof BufferBuilder b ? b : null;
    }

    @Unique
    private BufferBuilder legacyconnector$live() {
        if (building) return null;
        return StaleBuilders.live((BufferBuilder) (Object) this, b -> (BufferBuilder) ((StaleBuilders.Link) b).legacyconnector$successor(),
                b -> ((BufferBuilderStaleForwardMixin) (Object) b).building);
    }

    @Inject(method = "addVertex(FFF)Lcom/mojang/blaze3d/vertex/VertexConsumer;", at = @At("HEAD"), cancellable = true)
    private void legacyconnector$addVertex(float x, float y, float z, CallbackInfoReturnable<VertexConsumer> cir) {
        BufferBuilder live = legacyconnector$live();
        if (live != null) cir.setReturnValue(live.addVertex(x, y, z));
    }

    @Inject(method = "setColor(IIII)Lcom/mojang/blaze3d/vertex/VertexConsumer;", at = @At("HEAD"), cancellable = true)
    private void legacyconnector$setColor(int r, int g, int b, int a, CallbackInfoReturnable<VertexConsumer> cir) {
        BufferBuilder live = legacyconnector$live();
        if (live != null) cir.setReturnValue(live.setColor(r, g, b, a));
    }

    @Inject(method = "setColor(I)Lcom/mojang/blaze3d/vertex/VertexConsumer;", at = @At("HEAD"), cancellable = true)
    private void legacyconnector$setPackedColor(int argb, CallbackInfoReturnable<VertexConsumer> cir) {
        BufferBuilder live = legacyconnector$live();
        if (live != null) cir.setReturnValue(live.setColor(argb));
    }

    @Inject(method = "setUv(FF)Lcom/mojang/blaze3d/vertex/VertexConsumer;", at = @At("HEAD"), cancellable = true)
    private void legacyconnector$setUv(float u, float v, CallbackInfoReturnable<VertexConsumer> cir) {
        BufferBuilder live = legacyconnector$live();
        if (live != null) cir.setReturnValue(live.setUv(u, v));
    }

    @Inject(method = "setUv1(II)Lcom/mojang/blaze3d/vertex/VertexConsumer;", at = @At("HEAD"), cancellable = true)
    private void legacyconnector$setUv1(int u, int v, CallbackInfoReturnable<VertexConsumer> cir) {
        BufferBuilder live = legacyconnector$live();
        if (live != null) cir.setReturnValue(live.setUv1(u, v));
    }

    @Inject(method = "setOverlay(I)Lcom/mojang/blaze3d/vertex/VertexConsumer;", at = @At("HEAD"), cancellable = true)
    private void legacyconnector$setOverlay(int overlay, CallbackInfoReturnable<VertexConsumer> cir) {
        BufferBuilder live = legacyconnector$live();
        if (live != null) cir.setReturnValue(live.setOverlay(overlay));
    }

    @Inject(method = "setUv2(II)Lcom/mojang/blaze3d/vertex/VertexConsumer;", at = @At("HEAD"), cancellable = true)
    private void legacyconnector$setUv2(int u, int v, CallbackInfoReturnable<VertexConsumer> cir) {
        BufferBuilder live = legacyconnector$live();
        if (live != null) cir.setReturnValue(live.setUv2(u, v));
    }

    @Inject(method = "setLight(I)Lcom/mojang/blaze3d/vertex/VertexConsumer;", at = @At("HEAD"), cancellable = true)
    private void legacyconnector$setLight(int light, CallbackInfoReturnable<VertexConsumer> cir) {
        BufferBuilder live = legacyconnector$live();
        if (live != null) cir.setReturnValue(live.setLight(light));
    }

    @Inject(method = "setNormal(FFF)Lcom/mojang/blaze3d/vertex/VertexConsumer;", at = @At("HEAD"), cancellable = true)
    private void legacyconnector$setNormal(float x, float y, float z, CallbackInfoReturnable<VertexConsumer> cir) {
        BufferBuilder live = legacyconnector$live();
        if (live != null) cir.setReturnValue(live.setNormal(x, y, z));
    }

    @Inject(method = "addVertex(FFFIFFIIFFF)V", at = @At("HEAD"), cancellable = true)
    private void legacyconnector$addFullVertex(float x, float y, float z, int color, float u, float v, int overlay, int light, float nx, float ny, float nz,
            CallbackInfo ci) {
        BufferBuilder live = legacyconnector$live();
        if (live != null) {
            live.addVertex(x, y, z, color, u, v, overlay, light, nx, ny, nz);
            ci.cancel();
        }
    }
}
