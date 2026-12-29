package com.ccr4ft3r.geotaggedscreenshots.compat.ftb;

import com.ccr4ft3r.geotaggedscreenshots.GeotaggedScreenshots;
import com.ccr4ft3r.geotaggedscreenshots.container.GeotaggedScreenshot;
import com.ccr4ft3r.geotaggedscreenshots.container.ImageType;
import com.ccr4ft3r.geotaggedscreenshots.container.ScreenshotMetadata;
import com.ccr4ft3r.geotaggedscreenshots.container.WorldScreenshotAlbum;
import com.ccr4ft3r.geotaggedscreenshots.screens.ScreenshotView;
import com.ccr4ft3r.geotaggedscreenshots.util.RenderUtil;
import com.mojang.blaze3d.platform.NativeImage;
import dev.ftb.mods.ftbchunks.api.client.icon.MapIcon;
import dev.ftb.mods.ftbchunks.api.client.icon.MapType;
import dev.ftb.mods.ftbchunks.client.gui.LargeMapScreen;
import dev.ftb.mods.ftblibrary.ui.BaseScreen;
import dev.ftb.mods.ftblibrary.ui.input.Key;
import dev.ftb.mods.ftblibrary.ui.input.MouseButton;
import dev.ftb.mods.ftblibrary.util.TooltipList;
import dev.ftb.mods.ftblibrary.util.client.ClientUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

import java.util.concurrent.CompletableFuture;

final class FtbScreenshotIcon implements MapIcon {
    private final WorldScreenshotAlbum album;
    private final ScreenshotMetadata.Entry entry;
    private final GeotaggedScreenshot screenshot;
    private final Vec3 position;

    FtbScreenshotIcon(WorldScreenshotAlbum album, ScreenshotMetadata.Entry entry, GeotaggedScreenshot screenshot) {
        this.album = album;
        this.entry = entry;
        this.screenshot = screenshot;
        position = new Vec3(entry.x() + 0.5, entry.y(), entry.z() + 0.5);
    }

    @Override
    public Vec3 getPos(float partialTick) {
        return position;
    }

    private boolean isCurrent() {
        return GeotaggedScreenshots.ALBUM == album && album.getScreenshot(entry.name()) == screenshot
                && !GeotaggedScreenshots.SCREENSHOT_TASKS.isStopping();
    }

    @Override
    public boolean isVisible(MapType mapType, double distanceToPlayer, boolean outsideVisibleArea) {
        if (mapType.isWorldIcon() || outsideVisibleArea || !isCurrent()) {
            return false;
        }

        Minecraft minecraft = Minecraft.getInstance();
        return !mapType.isMinimap() || minecraft.level != null
                && entry.dimension().equals(minecraft.level.dimension().location().toString());
    }

    @Override
    public double getIconScale(MapType mapType) {
        if (mapType.isLargeMap()) {
            LargeMapScreen map = ClientUtils.getCurrentGuiAs(LargeMapScreen.class);
            return FtbPreviewGeometry.largeMapScale(map == null ? 512 : map.getRegionTileSize());
        }
        return 1.5;
    }

    @Override
    public int getPriority() {
        return 900;
    }

    @Override
    public void addTooltip(TooltipList list) {
        if (isCurrent()) {
            list.string(entry.name());
        }
    }

    @Override
    public boolean onMousePressed(BaseScreen screen, MouseButton button) {
        if (!button.isLeft() || !isCurrent() || !(screen instanceof LargeMapScreen)) {
            return false;
        }

        Minecraft minecraft = Minecraft.getInstance();
        Screen parent = minecraft.screen;
        if (parent == null || ClientUtils.getCurrentGuiAs(LargeMapScreen.class) != screen) {
            return false;
        }

        minecraft.setScreen(new ScreenshotView(screenshot, position, parent));
        return true;
    }

    @Override
    public boolean onKeyPressed(BaseScreen screen, Key key) {
        return false;
    }

    @Override
    public void draw(MapType mapType, GuiGraphics graphics, int x, int y, int w, int h, boolean outsideVisibleArea, int iconAlpha) {
        if (!isVisible(mapType, 0, outsideVisibleArea) || w <= 0 || h <= 0 || iconAlpha <= 0) {
            return;
        }

        CompletableFuture<NativeImage> future = screenshot.getImageFuture(ImageType.THUMBNAIL);
        NativeImage image = future == null || !future.isDone() || future.isCompletedExceptionally() || future.isCancelled()
                ? null : future.getNow(null);
        ResourceLocation texture = image == null ? null : screenshot.getId(ImageType.THUMBNAIL);

        if (image == null || texture == null) {
            graphics.fill(x, y, x + w, y + h, (iconAlpha << 24) | 0x5FA9DB);
            return;
        }

        FtbPreviewGeometry.Bounds bounds = FtbPreviewGeometry.fit(image.getWidth(), image.getHeight(), w, h,
                mapType.isLargeMap() ? FtbPreviewGeometry.LARGE_MAP_SIZE : Math.max(w, h));
        graphics.pose().pushPose();
        graphics.pose().translate(x + bounds.x(), y + bounds.y(), 0);
        graphics.pose().scale((float) (bounds.width() / image.getWidth()), (float) (bounds.height() / image.getHeight()), 1F);
        if (iconAlpha != 255) {
            graphics.setColor(1F, 1F, 1F, iconAlpha / 255F);
        }

        try {
            RenderUtil.renderImage(graphics, texture, image.getWidth(), image.getHeight(), image.getWidth(), image.getHeight(), 0, 0);
        } finally {
            if (iconAlpha != 255) {
                graphics.setColor(1F, 1F, 1F, 1F);
            }
            graphics.pose().popPose();
        }
    }
}
