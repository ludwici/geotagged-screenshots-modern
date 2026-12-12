package com.ccr4ft3r.geotaggedscreenshots.capture;

import com.ccr4ft3r.geotaggedscreenshots.GeotaggedScreenshots;
import com.ccr4ft3r.geotaggedscreenshots.config.ClientConfig;
import com.ccr4ft3r.geotaggedscreenshots.container.ScreenshotMetadata;
import com.ccr4ft3r.geotaggedscreenshots.util.ImageUtil;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.logging.LogUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderFrameEvent;

import java.io.File;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

public final class ScreenshotCapture {
    private static final List<Request> REQUESTS = new ArrayList<>();
    private static boolean capturing;
    private static boolean frameReady;
    private static boolean previousHideGui;

    private ScreenshotCapture() {
    }

    public static boolean intercept(File gameDirectory, RenderTarget renderTarget, Consumer<Component> messageConsumer) {
        Minecraft minecraft = Minecraft.getInstance();
        if (GeotaggedScreenshots.SCREENSHOT_TASKS.isStopping()) {
            return true;
        }
        if (capturing || minecraft.level == null || minecraft.gui.screen() != null || !ClientConfig.CONFIG_DATA.hideUiAtTakingScreenshots.get()) {
            return false;
        }

        if (REQUESTS.isEmpty()) {
            previousHideGui = minecraft.gui.hud.isHidden();
            if (!previousHideGui) {
                minecraft.gui.hud.toggle();
            }
        }

        REQUESTS.add(new Request(gameDirectory, renderTarget, messageConsumer));
        LogUtils.getLogger().info("[Geotagged] Screenshot queued for HUD-free capture");
        return true;
    }

    public static void onFramePre(RenderFrameEvent.Pre event) {
        if (!REQUESTS.isEmpty()) {
            frameReady = true;
        }
    }

    public static void onFramePost(RenderFrameEvent.Post event) {
        if (!frameReady || REQUESTS.isEmpty()) {
            return;
        }

        LogUtils.getLogger().info("[Geotagged] Processing {} queued screenshot requests", REQUESTS.size());
        List<Request> ready = new ArrayList<>(REQUESTS);
        REQUESTS.clear();
        frameReady = false;
        capturing = true;

        try {
            for (Request request : ready) {
                Screenshot.grab(request.gameDirectory(), request.renderTarget(), request.messageConsumer());
            }
        } finally {
            capturing = false;
            if (Minecraft.getInstance().gui.hud.isHidden() != previousHideGui) {
                Minecraft.getInstance().gui.hud.toggle();
            }
        }
    }

    public static boolean capture(File gameDirectory, String screenshotName, RenderTarget renderTarget, int screenshotScale, Consumer<Component> messageConsumer) {
        Minecraft minecraft = Minecraft.getInstance();
        if (GeotaggedScreenshots.SCREENSHOT_TASKS.isStopping()) {
            return true;
        }
        if (minecraft.player == null || minecraft.level == null) {
            return false;
        }

        Vec3 position = minecraft.player.position();
        Level sourceLevel = minecraft.level;
        String worldId = ScreenshotMetadata.currentWorldId();
        ResourceKey<Level> dimension = sourceLevel.dimension();
        LogUtils.getLogger().info("[Geotagged] Capture requested: worldIdentified={}, dimension={}", worldId != null, dimension.identifier());
        File screenshotDirectory = new File(gameDirectory, "screenshots");
        String name = screenshotName != null ? new File(screenshotName).getName() : new SimpleDateFormat("yyyy-MM-dd_HH.mm.ss", Locale.ROOT).format(new Date());
        File requestedFile = new File(screenshotDirectory, name.endsWith(".png") ? name : name + ".png");

        Screenshot.takeScreenshot(renderTarget, screenshotScale, image -> GeotaggedScreenshots.SCREENSHOT_TASKS.submit(() -> {
            try (image) {
                File screenshotFile = ImageUtil.saveScreenshot(image, requestedFile, ClientConfig.CONFIG_DATA.useJpgForScreenshots.get());
                String savedName = screenshotFile.getName().replaceFirst("\\.[^.]+$", "");
                ScreenshotMetadata.saveScreenshot(worldId, savedName, position, dimension);
                File thumbnailFile = ImageUtil.createThumbnail(image, screenshotFile);
                LogUtils.getLogger().info("[Geotagged] Saved screenshot {} and thumbnail {}", screenshotFile.getName(), thumbnailFile.getName());

                if (GeotaggedScreenshots.SCREENSHOT_TASKS.isStopping()) {
                    return;
                }

                minecraft.execute(() -> {
                    if (GeotaggedScreenshots.SCREENSHOT_TASKS.isStopping()) {
                        return;
                    }
                    if (minecraft.level == sourceLevel) {
                        GeotaggedScreenshots.recordScreenshot(screenshotFile, thumbnailFile);
                    }

                    if (!ClientConfig.CONFIG_DATA.disableScreenshotChatMessage.get()) {
                        Component fileLink = Component.literal(screenshotFile.getName()).withStyle(style ->
                                style.withUnderlined(true).withClickEvent(new ClickEvent.OpenFile(screenshotFile.toPath())));
                        messageConsumer.accept(Component.translatable("screenshot.success", fileLink));
                    }
                });
            } catch (IOException e) {
                LogUtils.getLogger().error("Couldn't save geotagged screenshot", e);
                if (!GeotaggedScreenshots.SCREENSHOT_TASKS.isStopping()) {
                    minecraft.execute(() -> messageConsumer.accept(Component.translatable("screenshot.failure", e.getMessage())));
                }
            }
        }, image::close));

        return true;
    }

    private record Request(File gameDirectory, RenderTarget renderTarget, Consumer<Component> messageConsumer) {
    }
}
