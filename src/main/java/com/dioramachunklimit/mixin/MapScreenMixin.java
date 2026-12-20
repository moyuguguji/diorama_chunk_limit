package com.dioramachunklimit.mixin;

import com.dioramachunklimit.BigMapMaskContext;
import com.dioramachunklimit.ChunkLimitConfig;
import dev.diorama.MapScreen;
import dev.diorama.MapSession;
import dev.diorama.render.MapLevel;
import dev.diorama.render.MapViewport;
import dev.diorama.render.Radar;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.FormattedCharSequence;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = MapScreen.class, remap = false)
public abstract class MapScreenMixin {
    @Shadow
    private @Nullable String otherDimension;

    @Shadow
    private MapViewport.@Nullable View lastView;

    @Shadow
    public abstract String dimension();

    @Shadow
    private MapLevel shownMap(MapSession session) {
        return null;
    }

    @Redirect(
            method = "render",
            at = @At(
                    value = "INVOKE",
                    target = "Ldev/diorama/render/MapViewport;draw(Lnet/minecraft/client/gui/GuiGraphics;Ldev/diorama/render/MapLevel;Ldev/diorama/render/MapViewport$View;IZLjava/lang/Runnable;)V"
            )
    )
    private void dioramaChunkLimit$drawBigMapViewport(
            MapViewport viewport,
            GuiGraphics graphics,
            MapLevel level,
            MapViewport.View view,
            int overlays,
            boolean claims,
            @Nullable Runnable lit
    ) {
        BigMapMaskContext.begin(this.dimension(), level, view, this.otherDimension != null);
        try {
            viewport.draw(graphics, level, view, overlays, claims, lit);
        } finally {
            BigMapMaskContext.end();
        }
    }

    @Redirect(
            method = "render",
            at = @At(
                    value = "INVOKE",
                    target = "Ldev/diorama/render/Radar;collect(Ldev/diorama/render/MapViewport$View;FZ)Ljava/util/List;"
            )
    )
    private List<Radar.Blip> dioramaChunkLimit$filterBigMapRadar(MapViewport.View view, float partialTick, boolean fullscreen) {
        List<Radar.Blip> blips = Radar.collect(view, partialTick, fullscreen);
        if (!ChunkLimitConfig.isLimitActive() || !ChunkLimitConfig.hideRadarInFog() || blips.isEmpty()) {
            return blips;
        }
        String dim = this.dimension();
        boolean elsewhere = this.otherDimension != null;
        List<Radar.Blip> visible = new ArrayList<>(blips.size());
        for (Radar.Blip blip : blips) {
            int cx = blip.entity().getBlockX() >> 4;
            int cz = blip.entity().getBlockZ() >> 4;
            if (BigMapMaskContext.isChunkVisibleOnBigMap(dim, cx, cz, elsewhere)) {
                visible.add(blip);
            }
        }
        return visible;
    }

    @Inject(method = "spotTooltip", at = @At("HEAD"), cancellable = true)
    private void dioramaChunkLimit$hideFogTooltip(int mouseX, int mouseY, CallbackInfoReturnable<@Nullable List<FormattedCharSequence>> cir) {
        if (!ChunkLimitConfig.isLimitActive() || !ChunkLimitConfig.hideTooltipInFog() || this.lastView == null) {
            return;
        }
        MapSession session = MapSession.get();
        if (session == null) {
            return;
        }
        MapLevel shown = this.shownMap(session);
        double u = this.lastView.minU() + (mouseX - this.lastView.x()) / this.lastView.zoom();
        double v = this.lastView.minV() + (mouseY - this.lastView.y()) / this.lastView.zoom();
        if (!BigMapMaskContext.isScreenMapPointVisible(this.dimension(), shown, this.lastView, this.otherDimension != null, u, v)) {
            cir.setReturnValue(null);
        }
    }
}
