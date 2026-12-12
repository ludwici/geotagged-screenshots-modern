package com.ccr4ft3r.geotaggedscreenshots.mixin.journey;

import com.ccr4ft3r.geotaggedscreenshots.compat.journey.MinimapMarkerClip;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.gen.Invoker;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;

@Pseudo
@Mixin(targets = "journeymap.client.ui.minimap.MiniMap", remap = false)
public abstract class JourneyMiniMapMixin {
    @Shadow
    private Point2D.Double centerPoint;

    @Shadow
    private Rectangle2D.Double centerRect;

    @Invoker("isOnScreen")
    protected abstract boolean geotagged_screenshots$isOnScreen(Point2D.Double point, Point2D center, Rectangle2D.Double bounds);

    @Inject(method = "drawOverlays(Lnet/minecraft/client/gui/GuiGraphicsExtractor;D)V", at = @At("HEAD"))
    private void geotagged_screenshots$beginOverlayClip(GuiGraphicsExtractor graphics, double rotation, CallbackInfo ci) {
        MinimapMarkerClip.end();
        if (centerPoint != null && centerRect != null) {
            MinimapMarkerClip.begin(point -> geotagged_screenshots$isOnScreen(point, centerPoint, centerRect));
        }
    }

    @Inject(method = "drawOverlays(Lnet/minecraft/client/gui/GuiGraphicsExtractor;D)V", at = @At("RETURN"))
    private void geotagged_screenshots$endOverlayClip(GuiGraphicsExtractor graphics, double rotation, CallbackInfo ci) {
        MinimapMarkerClip.end();
    }

    @Inject(method = "drawMap(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Z)V", at = {@At("HEAD"), @At("RETURN")})
    private void geotagged_screenshots$resetOverlayClip(GuiGraphicsExtractor graphics, boolean preview, CallbackInfo ci) {
        MinimapMarkerClip.end();
    }
}
