package com.ccr4ft3r.geotaggedscreenshots.mixin.diorama;

import com.ccr4ft3r.geotaggedscreenshots.compat.diorama.DioramaScreenshotAddon;
import com.ccr4ft3r.geotaggedscreenshots.compat.diorama.DioramaMapAccess;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.gen.Invoker;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

@Pseudo
@Mixin(targets = "dev.diorama.MapScreen", remap = false)
public abstract class MapScreenMixin implements DioramaMapAccess {
    @Inject(method = "spotTooltip(II)Ljava/util/List;", at = @At("HEAD"), cancellable = true, require = 0)
    private void geotagged$hoverScreenshot(int mouseX, int mouseY, CallbackInfoReturnable<List<FormattedCharSequence>> cir) {
        DioramaScreenshotAddon.Screenshot screenshot = DioramaScreenshotAddon.hoveredAt((Screen) (Object) this, mouseX, mouseY);
        if (screenshot != null) {
            cir.setReturnValue(List.of(Component.literal(screenshot.entry().name()).getVisualOrderText()));
        }
    }

    @Override
    @Invoker(value = "overControls", remap = false)
    public abstract boolean geotagged$overControls(double x, double y);

}
