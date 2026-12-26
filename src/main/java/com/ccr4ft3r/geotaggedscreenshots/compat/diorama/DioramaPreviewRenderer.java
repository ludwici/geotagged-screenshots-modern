package com.ccr4ft3r.geotaggedscreenshots.compat.diorama;

import com.ccr4ft3r.geotaggedscreenshots.container.ImageType;
import com.ccr4ft3r.geotaggedscreenshots.util.RenderUtil;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.logging.LogUtils;
import dev.diorama.api.Marker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.resources.ResourceLocation;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

public final class DioramaPreviewRenderer {
    public static final int PREVIEW_SIZE = 18;
    private final List<Preview> previews = new ArrayList<>();
    private boolean collectHits;
    private int[] bounds;

    public void begin(Object view, boolean fullscreen) {
        previews.clear();
        Screen screen = Minecraft.getInstance().screen;
        collectHits = fullscreen && screen != null && screen.getClass().getName().equals("dev.diorama.MapScreen");
        if (collectHits) {
            DioramaScreenshotAddon.beginHits(screen);
        }
        bounds = DioramaScreenshotAddon.hasScreenshots() ? ViewBounds.read(view) : null;
    }

    public boolean capture(Marker marker, float x, float y) {
        if (bounds == null) {
            return false;
        }

        DioramaScreenshotAddon.Screenshot screenshot = DioramaScreenshotAddon.screenshot(marker);
        if (screenshot == null) {
            return false;
        }

        CompletableFuture<NativeImage> future = screenshot.image().getImageFuture(ImageType.THUMBNAIL);
        if (future == null || !future.isDone() || future.isCompletedExceptionally() || future.isCancelled()) {
            return false;
        }

        NativeImage image = future.getNow(null);
        ResourceLocation texture = screenshot.image().getId(ImageType.THUMBNAIL);
        if (image == null || texture == null) {
            return false;
        }

        int longestSide = Math.max(image.getWidth(), image.getHeight());
        int width = Math.max(1, Math.round(PREVIEW_SIZE * (float) image.getWidth() / longestSide));
        int height = Math.max(1, Math.round(PREVIEW_SIZE * (float) image.getHeight() / longestSide));
        int left = Math.round(x) - width / 2;
        int top = Math.round(y) - height / 2;
        previews.add(new Preview(texture, image.getWidth(), image.getHeight(), left, top, width, height));
        if (collectHits) {
            DioramaScreenshotAddon.addHit(screenshot, Math.max(left, bounds[0]), Math.max(top, bounds[1]),
                    Math.min(left + width, bounds[2]), Math.min(top + height, bounds[3]));
        }
        return true;
    }

    public void render(GuiGraphics graphics) {
        if (bounds == null || previews.isEmpty()) {
            return;
        }

        int[] bounds = this.bounds;
        graphics.flush();
        graphics.enableScissor(bounds[0], bounds[1], bounds[2], bounds[3]);
        try {
            for (Preview preview : previews) {
                RenderUtil.renderImage(graphics, preview.texture(), preview.imageWidth(), preview.imageHeight(),
                        preview.width(), preview.height(), preview.left(), preview.top());
            }
            graphics.flush();
        } finally {
            graphics.disableScissor();
            previews.clear();
        }
    }

    private record Preview(ResourceLocation texture, int imageWidth, int imageHeight, int left, int top, int width, int height) {
    }

    private static final class ViewBounds {
        private static Class<?> viewType;
        private static Method x;
        private static Method y;
        private static Method width;
        private static Method height;
        private static boolean unsupported;

        private static int[] read(Object view) {
            if (unsupported) {
                return null;
            }
            try {
                if (view.getClass() != viewType) {
                    viewType = view.getClass();
                    x = viewType.getMethod("x");
                    y = viewType.getMethod("y");
                    width = viewType.getMethod("width");
                    height = viewType.getMethod("height");
                }
                int left = (int) x.invoke(view);
                int top = (int) y.invoke(view);
                return new int[]{left, top, left + (int) width.invoke(view), top + (int) height.invoke(view)};
            } catch (ReflectiveOperationException | RuntimeException exception) {
                unsupported = true;
                LogUtils.getLogger().warn("Diorama viewport changed; screenshot location markers remain available", exception);
                return null;
            }
        }
    }
}
