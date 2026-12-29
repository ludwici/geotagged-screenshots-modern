package com.ccr4ft3r.geotaggedscreenshots;

import com.ccr4ft3r.geotaggedscreenshots.compat.MapCompat;
import com.ccr4ft3r.geotaggedscreenshots.compat.ftb.FtbScreenshotMarkers;
import com.ccr4ft3r.geotaggedscreenshots.config.ClientConfig;
import com.ccr4ft3r.geotaggedscreenshots.container.GeotaggedScreenshot;
import com.ccr4ft3r.geotaggedscreenshots.container.ImageType;
import com.ccr4ft3r.geotaggedscreenshots.container.ScreenshotMetadata;
import com.ccr4ft3r.geotaggedscreenshots.container.WorldScreenshotAlbum;
import com.ccr4ft3r.geotaggedscreenshots.util.ImageUtil;
import com.ccr4ft3r.geotaggedscreenshots.util.ScreenshotTasks;
import com.ccr4ft3r.geotaggedscreenshots.util.xaero.XaeroWaypointUtil;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.logging.LogUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;
import java.io.File;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;

public class GeotaggedScreenshots implements ClientModInitializer {
    public static final ScreenshotTasks SCREENSHOT_TASKS = new ScreenshotTasks();
    public static WorldScreenshotAlbum ALBUM;
    private static Runnable journeyRefresh;
    private static Runnable dioramaRefresh;
    private static Runnable ftbRefresh;
    private static boolean xaeroSynchronized;
    private static int xaeroRetryTicks;
    private static final java.util.Set<String> nonScreenshotWaypoints = new java.util.HashSet<>();

    @Override
    public void onInitializeClient() {
        ClientConfig.load();
        if (MapCompat.hasFtbChunks()) {
            FtbScreenshotMarkers.register();
        }
        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> stopScreenshotTasks());
        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> client.execute(GeotaggedScreenshots::load));
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> closeAlbum());
        ClientTickEvents.END_CLIENT_TICK.register(GeotaggedScreenshots::retryXaeroSync);
    }

    private static void retryXaeroSync(Minecraft client) {
        if (SCREENSHOT_TASKS.isStopping() || client.level == null) {
            return;
        }

        if (ALBUM == null) {
            load();
        }

        if (ALBUM == null || xaeroSynchronized || !MapCompat.hasXaero()) {
            return;
        }

        if (++xaeroRetryTicks < 20) {
            return;
        }

        xaeroRetryTicks = 0;
        xaeroSynchronized = XaeroWaypointUtil.loadExistingWaypoints();
        if (xaeroSynchronized) {
            regenerateMissingThumbnails();
            refreshMaps();
        }
    }

    private static void stopScreenshotTasks() {
        SCREENSHOT_TASKS.shutdown(3, TimeUnit.SECONDS);
    }

    private static void closeAlbum() {
        if (ALBUM != null) {
            ALBUM.getScreenshots().forEach(GeotaggedScreenshot::close);
            ALBUM = null;
            if (ftbRefresh != null) {
                ftbRefresh.run();
            }
        }

        nonScreenshotWaypoints.clear();
        xaeroSynchronized = false;
        xaeroRetryTicks = 0;
    }

    public static GeotaggedScreenshot findXaeroScreenshot(String name, int x, int y, int z) {
        Minecraft minecraft = Minecraft.getInstance();
        if (SCREENSHOT_TASKS.isStopping() || minecraft.level == null || !MapCompat.hasXaero()) {
            return null;
        }

        if (ALBUM == null) {
            String worldId = ScreenshotMetadata.currentWorldId();
            if (worldId == null) {
                return null;
            }

            if (loadAlbum(worldId)) {
                regenerateMissingThumbnails();
            }
        }

        GeotaggedScreenshot screenshot = ALBUM.getScreenshot(name);
        if (screenshot != null) {
            return screenshot;
        }

        if (nonScreenshotWaypoints.contains(name)) {
            return null;
        }

        screenshot = new GeotaggedScreenshot(name);
        if (!screenshot.getFile(ImageType.ORIGINAL).isFile()) {
            nonScreenshotWaypoints.add(name);
            return null;
        }

        ALBUM.add(screenshot);
        ScreenshotMetadata.importWaypoint(name, new Vec3(x, y, z), minecraft.level.dimension());
        regenerateMissingThumbnails();
        refreshMaps();

        return screenshot;
    }

    public static void setJourneyRefresh(Runnable callback) {
        journeyRefresh = callback;
    }

    public static void setDioramaRefresh(Runnable callback) {
        dioramaRefresh = callback;
    }

    public static void setFtbRefresh(Runnable callback) {
        ftbRefresh = callback;
    }

    private static void refreshMaps() {
        if (journeyRefresh != null) {
            journeyRefresh.run();
        }
        if (dioramaRefresh != null) {
            dioramaRefresh.run();
        }
        if (ftbRefresh != null) {
            ftbRefresh.run();
        }
    }

    private static boolean loadAlbum(String worldId) {
        if (ALBUM != null && ALBUM.getId().equals(worldId)) {
            return false;
        }

        closeAlbum();
        ALBUM = new WorldScreenshotAlbum(worldId);
        ScreenshotMetadata.load(worldId);
        for (ScreenshotMetadata.Entry entry : ScreenshotMetadata.entries()) {
            GeotaggedScreenshot screenshot = new GeotaggedScreenshot(entry.name());
            if (screenshot.getFile(ImageType.ORIGINAL).isFile()) {
                ALBUM.add(screenshot);
            }
        }

        return true;
    }

    public static void load() {
        if (SCREENSHOT_TASKS.isStopping()) {
            return;
        }

        String worldId = ScreenshotMetadata.currentWorldId();
        if (worldId == null) {
            return;
        }

        boolean newWorld = loadAlbum(worldId);
        int screenshotsBeforeXaero = ALBUM.getScreenshots().size();
        if (MapCompat.hasXaero()) {
            xaeroSynchronized = XaeroWaypointUtil.loadExistingWaypoints();
        }

        if (newWorld || ALBUM.getScreenshots().size() > screenshotsBeforeXaero) {
            regenerateMissingThumbnails();
        }

        refreshMaps();
    }

    public static void recordScreenshot(File screenshotFile, File thumbnailFile) {
        Minecraft minecraft = Minecraft.getInstance();
        if (SCREENSHOT_TASKS.isStopping() || minecraft.level == null) {
            return;
        }

        load();
        if (ALBUM == null) {
            return;
        }

        String name = screenshotFile.getName().replaceFirst("\\.[^.]+$", "");
        nonScreenshotWaypoints.remove(name);
        GeotaggedScreenshot screenshot = ALBUM.getScreenshot(name);
        if (screenshot == null) {
            screenshot = new GeotaggedScreenshot(name);
            ALBUM.add(screenshot);
        }
        screenshot.setFile(ImageType.ORIGINAL, screenshotFile).setFile(ImageType.THUMBNAIL, thumbnailFile);
        screenshot.getImageFuture(ImageType.THUMBNAIL);

        if (MapCompat.hasXaero()) {
            XaeroWaypointUtil.loadExistingWaypoints();
        }

        refreshMaps();
    }

    private static void regenerateMissingThumbnails() {
        if (SCREENSHOT_TASKS.isStopping()) {
            return;
        }

        List<GeotaggedScreenshot> missing = ALBUM.getScreenshots().stream()
                .filter(screenshot -> !screenshot.getFile(ImageType.THUMBNAIL).exists()
                        && screenshot.getFile(ImageType.ORIGINAL).exists())
                .toList();

        if (missing.isEmpty()) {
            return;
        }

        AtomicInteger completed = new AtomicInteger();
        LogUtils.getLogger().info("Regenerating thumbnails for {} screenshots", missing.size());
        displayMessage("started_thumbnail_regeneration", missing.size());

        for (GeotaggedScreenshot screenshot : missing) {
            SCREENSHOT_TASKS.submit(() -> {
                File originalFile = screenshot.getFile(ImageType.ORIGINAL);
                File thumbnailFile = null;
                try {
                    NativeImage image = ImageUtil.loadImage(originalFile).join();
                    if (image != null) {
                        try (image) {
                            thumbnailFile = ImageUtil.createThumbnail(image, originalFile);
                        }
                    }
                } catch (Exception e) {
                    LogUtils.getLogger().error("Couldn't regenerate thumbnail for {}", originalFile, e);
                }

                File generatedThumbnail = thumbnailFile;
                Minecraft.getInstance().execute(() -> {
                    if (SCREENSHOT_TASKS.isStopping() || ALBUM == null || ALBUM.getScreenshot(screenshot.getName()) != screenshot) {
                        return;
                    }
                    if (generatedThumbnail != null && generatedThumbnail.isFile()) {
                        screenshot.setFile(ImageType.THUMBNAIL, generatedThumbnail);
                        screenshot.getImageFuture(ImageType.THUMBNAIL);
                        if (journeyRefresh != null) {
                            journeyRefresh.run();
                        }
                    }

                    if (completed.incrementAndGet() == missing.size()) {
                        displayMessage("completed_thumbnail_regeneration", missing.size());
                    }
                });
            }, () -> {});
        }
    }

    private static void displayMessage(String key, int count) {
        if (!ClientConfig.CONFIG_DATA.displayThumbnailRegenerationInChat) {
            return;
        }

        Minecraft.getInstance().execute(() -> {
            if (!SCREENSHOT_TASKS.isStopping() && Minecraft.getInstance().player != null) {
                Minecraft.getInstance().player.displayClientMessage(Component.translatable("message." + ModConstants.MODID + "." + key, count), false);
            }
        });
    }
}
