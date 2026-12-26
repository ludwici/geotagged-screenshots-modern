package com.ccr4ft3r.geotaggedscreenshots.mixin.diorama;

import com.ccr4ft3r.geotaggedscreenshots.compat.diorama.DioramaPreviewRenderer;
import dev.diorama.api.DimensionId;
import dev.diorama.api.Marker;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "dev.diorama.render.AddonOverlay", remap = false)
public abstract class AddonOverlayMixin {
    @Unique
    private final DioramaPreviewRenderer geotagged$renderer = new DioramaPreviewRenderer();

    @Inject(method = "drawMarkers", at = @At("HEAD"), require = 0)
    private void geotagged$begin(GuiGraphics graphics, @Coerce Object view, DimensionId dimension, boolean fullscreen, CallbackInfo ci) {
        geotagged$renderer.begin(view, fullscreen);
    }

    @Inject(method = "marker(Ldev/diorama/render/AddonOverlay$Quads;Ldev/diorama/api/Marker;IFFFD)V", at = @At("HEAD"), cancellable = true, require = 0)
    private void geotagged$capture(@Coerce Object quads, Marker marker, int tile, float x, float y, float half, double gui, CallbackInfo ci) {
        if (geotagged$renderer.capture(marker, x, y)) {
            ci.cancel();
        }
    }

    @Inject(method = "drawMarkers", at = @At("RETURN"), require = 0)
    private void geotagged$render(GuiGraphics graphics, @Coerce Object view, DimensionId dimension, boolean fullscreen, CallbackInfo ci) {
        geotagged$renderer.render(graphics);
    }
}
