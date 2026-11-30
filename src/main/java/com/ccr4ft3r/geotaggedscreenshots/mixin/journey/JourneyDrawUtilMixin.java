package com.ccr4ft3r.geotaggedscreenshots.mixin.journey;

import com.ccr4ft3r.geotaggedscreenshots.compat.journey.MinimapMarkerClip;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "journeymap.client.render.draw.DrawUtil", remap = false)
public abstract class JourneyDrawUtilMixin {
    @Inject(method = "drawOnMapImage(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/resources/Identifier;IFDDDDFFFFDZ)V", at = @At("HEAD"), cancellable = true)
    private static void geotagged_screenshots$clipScreenshot(GuiGraphicsExtractor graphics, Identifier texture, int color, float opacity, double x, double y, double width, double height, float u0, float u1, float v0, float v1, double rotation, boolean blur, CallbackInfo ci) {
        if ("geotagged_screenshots".equals(texture.getNamespace()) && texture.getPath().startsWith("images/")
                && !MinimapMarkerClip.shouldDraw(x, y, width, height, rotation)) {
            ci.cancel();
        }
    }
}
