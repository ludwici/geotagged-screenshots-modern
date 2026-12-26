package com.ccr4ft3r.geotaggedscreenshots.mixin.diorama;

import com.ccr4ft3r.geotaggedscreenshots.compat.diorama.DioramaScreenshotAddon;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.gen.Invoker;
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

    @Invoker(value = "overControls", remap = false)
    public abstract boolean geotagged$overControls(double x, double y);

    @Inject(method = "mouseClicked(Lnet/minecraft/client/input/MouseButtonEvent;Z)Z", at = @At("HEAD"), cancellable = true, require = 0)
    private void geotagged$openScreenshot(MouseButtonEvent event, boolean doubleClick, CallbackInfoReturnable<Boolean> cir) {
        Screen screen = (Screen) (Object) this;
        if (event.button() != 0 || DioramaScreenshotAddon.hoveredAt(screen, event.x(), event.y()) == null
                || geotagged$overControls(event.x(), event.y()) || !geotagged$canOpen(screen)) {
            return;
        }

        if (DioramaScreenshotAddon.openAt(screen, event.x(), event.y())) {
            cir.setReturnValue(true);
        }
    }

    @Unique
    private static boolean geotagged$canOpen(Screen screen) {
        try {
            if (screen.getClass().getMethod("menu").invoke(screen) != null) {
                return false;
            }

            Object drawMode = screen.getClass().getMethod("drawMode").invoke(screen);
            return Boolean.FALSE.equals(drawMode.getClass().getMethod("active").invoke(drawMode));
        } catch (ReflectiveOperationException | RuntimeException exception) {
            return false;
        }
    }
}
