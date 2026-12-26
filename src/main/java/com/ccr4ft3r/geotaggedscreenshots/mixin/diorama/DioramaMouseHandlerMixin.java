package com.ccr4ft3r.geotaggedscreenshots.mixin.diorama;

import com.ccr4ft3r.geotaggedscreenshots.compat.diorama.DioramaScreenshotAddon;
import com.mojang.logging.LogUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MouseHandler.class)
public abstract class DioramaMouseHandlerMixin {
    @Inject(method = "onButton(JLnet/minecraft/client/input/MouseButtonInfo;I)V", at = @At("HEAD"))
    private void geotagged$traceButton(long window, MouseButtonInfo button, int action, CallbackInfo ci) {
        Screen screen = Minecraft.getInstance().gui.screen();
        if (screen != null && screen.getClass().getName().equals("dev.diorama.MapScreen") && button.button() == 0 && action == 1) {
            LogUtils.getLogger().info("Geotagged Diorama raw left mouse press received");
        }
    }

    @Inject(method = "onButton(JLnet/minecraft/client/input/MouseButtonInfo;I)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/Screen;mouseClicked(Lnet/minecraft/client/input/MouseButtonEvent;Z)Z"),
            cancellable = true)
    private void geotagged$openScreenshot(long window, MouseButtonInfo button, int action, CallbackInfo ci) {
        Minecraft minecraft = Minecraft.getInstance();
        Screen screen = minecraft.gui.screen();
        if (screen == null || !screen.getClass().getName().equals("dev.diorama.MapScreen") || button.button() != 0 || action != 1) {
            return;
        }

        MouseHandler mouse = (MouseHandler) (Object) this;
        double x = mouse.getScaledXPos(minecraft.getWindow());
        double y = mouse.getScaledYPos(minecraft.getWindow());
        if (DioramaScreenshotAddon.queueOpenAt(screen, x, y)) {
            ci.cancel();
        }
    }
}
