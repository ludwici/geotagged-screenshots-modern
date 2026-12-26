package com.ccr4ft3r.geotaggedscreenshots.mixin.diorama;

import com.ccr4ft3r.geotaggedscreenshots.compat.diorama.DioramaScreenshotAddon;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

@Pseudo
@Mixin(targets = "dev.diorama.MapScreen", remap = false)
public abstract class MapScreenMixin {
    @Inject(method = "spotTooltip(II)Ljava/util/List;", at = @At("HEAD"), cancellable = true, require = 0)
    private void geotagged$hoverScreenshot(int mouseX, int mouseY, CallbackInfoReturnable<List<FormattedCharSequence>> cir) {
        DioramaScreenshotAddon.Screenshot screenshot = DioramaScreenshotAddon.hoveredAt((Screen) (Object) this, mouseX, mouseY);
        if (screenshot != null) {
            cir.setReturnValue(List.of(Component.literal(screenshot.entry().name()).getVisualOrderText()));
        }
    }

    @Inject(method = "released(DDI)Z", at = @At(value = "INVOKE", target = "Ldev/diorama/waypoint/WaypointOverlay;under(Ljava/util/List;DD)Ldev/diorama/waypoint/WaypointOverlay$Pin;"), cancellable = true, require = 0)
    private void geotagged$openScreenshot(double x, double y, int button, CallbackInfoReturnable<Boolean> cir) {
        if (button == 0 && DioramaScreenshotAddon.openAt((Screen) (Object) this, x, y)) {
            cir.setReturnValue(true);
        }
    }
}
