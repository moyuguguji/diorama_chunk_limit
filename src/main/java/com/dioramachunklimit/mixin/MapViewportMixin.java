package com.dioramachunklimit.mixin;

import com.dioramachunklimit.BigMapMaskContext;
import dev.diorama.bake.TileKey;
import dev.diorama.render.MapLevel;
import dev.diorama.render.MapViewport;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = MapViewport.class, remap = false)
public abstract class MapViewportMixin {
    @Shadow
    @Final
    private int[] maskPixels;

    @Shadow
    @Final
    private float[] remembered;

    @Redirect(
            method = "buildMask",
            at = @At(
                    value = "INVOKE",
                    target = "Ldev/diorama/render/MapLevel;coverageVersion()J"
            )
    )
    private long dioramaChunkLimit$saltCoverageVersion(MapLevel level) {
        long base = level.coverageVersion();
        return BigMapMaskContext.isActive() ? (base ^ BigMapMaskContext.currentStamp()) : base;
    }

    @Inject(
            method = "buildMask",
            at = @At(
                    value = "INVOKE",
                    target = "Ldev/diorama/render/MapViewport;finish(Ljava/lang/Runnable;Z)V"
            )
    )
    private void dioramaChunkLimit$applyBigMapFogMask(
            MapLevel level,
            MapViewport.View view,
            double originU,
            double originV,
            double texel,
            int scaleSteps,
            int fraction,
            boolean fast,
            CallbackInfo ci
    ) {
        if (!BigMapMaskContext.isActive()) {
            return;
        }
        boolean surface = view.layer() == TileKey.SURFACE;
        BigMapMaskContext.applyToMask(this.maskPixels, this.remembered, surface, originU, originV, texel);
    }
}
