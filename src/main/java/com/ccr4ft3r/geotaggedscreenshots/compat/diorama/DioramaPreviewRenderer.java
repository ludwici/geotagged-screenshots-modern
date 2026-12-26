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

    public void capture(Marker marker, float x, float y, float half) {
        if (bounds == null) {
            return;
        }

        DioramaScreenshotAddon.Screenshot screenshot = DioramaScreenshotAddon.screenshot(marker);
        if (screenshot == null) {
            return;
        }
        if (collectHits) {
            DioramaScreenshotAddon.addHit(screenshot, x, y, half);
        }

        CompletableFuture<NativeImage> future = screenshot.image().getImageFuture(ImageType.THUMBNAIL);
        if (future == null || !future.isDone() || future.isCompletedExceptionally()) {
            return;
        }

        NativeImage image = future.getNow(null);
        ResourceLocation texture = screenshot.image().getId(ImageType.THUMBNAIL);
        if (image == null || texture == null) {
            return;
        }

        int size = Math.max(1, (int) (half * 2));
        int width = Math.max(1, (int) (size * Math.min(1.0, (double) image.getWidth() / image.getHeight())));
        int height = Math.max(1, (int) (size * Math.min(1.0, (double) image.getHeight() / image.getWidth())));
        previews.add(new Preview(texture, image.getWidth(), image.getHeight(), Math.round(x), Math.round(y), size, width, height));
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
                int left = preview.x() - preview.size() / 2;
                int top = preview.y() - preview.size() / 2;
                graphics.fill(left, top, left + preview.size(), top + preview.size(), 0xFF141820);
                RenderUtil.renderImage(graphics, preview.texture(), preview.imageWidth(), preview.imageHeight(),
                        preview.width(), preview.height(), preview.x() - preview.width() / 2, preview.y() - preview.height() / 2);
            }
            graphics.flush();
        } finally {
            graphics.disableScissor();
            previews.clear();
        }
    }

    private record Preview(ResourceLocation texture, int imageWidth, int imageHeight, int x, int y, int size, int width, int height) {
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
