package com.ccr4ft3r.geotaggedscreenshots.compat.diorama;

import com.ccr4ft3r.geotaggedscreenshots.GeotaggedScreenshots;
import com.ccr4ft3r.geotaggedscreenshots.container.GeotaggedScreenshot;
import com.ccr4ft3r.geotaggedscreenshots.container.ScreenshotMetadata;
import com.ccr4ft3r.geotaggedscreenshots.container.WorldScreenshotAlbum;
import com.ccr4ft3r.geotaggedscreenshots.screens.ScreenshotView;
import com.mojang.logging.LogUtils;
import dev.diorama.api.DimensionId;
import dev.diorama.api.DioramaAddon;
import dev.diorama.api.DioramaApi;
import dev.diorama.api.DioramaEntrypoint;
import dev.diorama.api.LayerContent;
import dev.diorama.api.MapLayer;
import dev.diorama.api.Marker;
import dev.diorama.api.World;
import dev.diorama.api.WorldId;
import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.world.phys.Vec3;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

@DioramaEntrypoint
public final class DioramaScreenshotAddon implements DioramaAddon {
    private static final Map<Marker, Screenshot> SCREENSHOTS = new IdentityHashMap<>();
    private static final List<Hit> HITS = new ArrayList<>();
    private static WorldScreenshotAlbum publishedAlbum;
    private static Screen hitScreen;
    private static long hitFrame;
    private static PendingOpen pendingOpen;
    private final List<MapLayer> layers = new ArrayList<>();
    private DioramaApi api;
    private WorldId shownWorld;
    private boolean dirty = true;

    @Override
    public void onReady(DioramaApi api) {
        this.api = api;
        LogUtils.getLogger().info("Geotagged Diorama mouse diagnostic build active");
        GeotaggedScreenshots.setDioramaRefresh(() -> dirty = true);
        NeoForge.EVENT_BUS.addListener(ClientTickEvent.Post.class, event -> tick());
    }

    private void tick() {
        WorldId world = api.world().map(World::worldId).orElse(null);
        WorldScreenshotAlbum album = GeotaggedScreenshots.ALBUM;
        if (world == null || album == null || Minecraft.getInstance().level == null) {
            if (shownWorld != null || publishedAlbum != null) {
                clear();
            }
            return;
        }

        finishPendingOpen();
        if (!dirty && world.equals(shownWorld) && album == publishedAlbum) {
            return;
        }

        shownWorld = world;
        publishedAlbum = album;
        dirty = false;
        rebuild(album);
    }

    private void clear() {
        shownWorld = null;
        publishedAlbum = null;
        SCREENSHOTS.clear();
        HITS.clear();
        hitScreen = null;
        pendingOpen = null;
        for (MapLayer layer : layers) {
            layer.close();
        }
        layers.clear();
        dirty = true;
    }

    private void rebuild(WorldScreenshotAlbum album) {
        SCREENSHOTS.clear();
        HITS.clear();
        List<ScreenshotMetadata.Entry> entries = new ArrayList<>(ScreenshotMetadata.entries());
        Collections.reverse(entries);
        List<LayerContent> content = new ArrayList<>();
        LayerContent.Builder builder = LayerContent.builder();
        int count = 0;

        for (ScreenshotMetadata.Entry entry : entries) {
            if (count == MapLayer.MAX_OPEN * LayerContent.MAX_MARKERS) {
                break;
            }
            GeotaggedScreenshot screenshot = album.getScreenshot(entry.name());
            if (screenshot == null) {
                continue;
            }

            Marker marker;
            try {
                marker = Marker.builder(DimensionId.of(entry.dimension()), entry.x() + 0.5, entry.y(), entry.z() + 0.5)
                        .rgb(0x5FA9DB).size(DioramaPreviewRenderer.PREVIEW_SIZE).build();
            } catch (IllegalArgumentException exception) {
                LogUtils.getLogger().warn("Invalid Diorama screenshot location {}", entry.name(), exception);
                continue;
            }

            SCREENSHOTS.put(marker, new Screenshot(entry, screenshot));
            builder.add(marker);
            if (++count % LayerContent.MAX_MARKERS == 0) {
                content.add(builder.build());
                builder = LayerContent.builder();
            }
        }

        if (count % LayerContent.MAX_MARKERS != 0) {
            content.add(builder.build());
        }

        while (layers.size() > content.size()) {
            layers.remove(layers.size() - 1).close();
        }
        for (int index = 0; index < content.size(); index++) {
            if (index == layers.size()) {
                layers.add(api.openLayer("screenshots-" + (index + 1)));
            }
            layers.get(index).replace(content.get(index));
        }
    }

    public static boolean hasScreenshots() {
        return publishedAlbum != null && publishedAlbum == GeotaggedScreenshots.ALBUM && !SCREENSHOTS.isEmpty();
    }

    public static Screenshot screenshot(Marker marker) {
        if (publishedAlbum == null || publishedAlbum != GeotaggedScreenshots.ALBUM) {
            return null;
        }
        return SCREENSHOTS.get(marker);
    }

    public static void beginHits(Screen screen) {
        HITS.clear();
        hitScreen = screen;
        hitFrame = System.nanoTime();
    }

    public static void addHit(Screenshot screenshot, int left, int top, int right, int bottom) {
        if (left < right && top < bottom) {
            HITS.add(new Hit(screenshot, left, top, right, bottom));
        }
    }

    public static Screenshot hoveredAt(Screen screen, double x, double y) {
        if (screen != hitScreen || publishedAlbum == null || publishedAlbum != GeotaggedScreenshots.ALBUM
                || System.nanoTime() - hitFrame > 1_000_000_000L) {
            return null;
        }

        for (int index = HITS.size() - 1; index >= 0; index--) {
            Hit hit = HITS.get(index);
            if (x >= hit.left() && x < hit.right() && y >= hit.top() && y < hit.bottom()) {
                Screenshot screenshot = hit.screenshot();
                if (publishedAlbum.getScreenshot(screenshot.entry().name()) == screenshot.image()) {
                    return screenshot;
                }
            }
        }
        return null;
    }

    public static boolean queueOpenAt(Screen screen, double x, double y) {
        Screenshot screenshot = hoveredAt(screen, x, y);
        LogUtils.getLogger().info("Geotagged Diorama click: x={}, y={}, hits={}, hitScreenMatches={}, ageMs={}, found={}",
                x, y, HITS.size(), hitScreen == screen, (System.nanoTime() - hitFrame) / 1_000_000L, screenshot != null);
        if (screenshot == null) {
            return false;
        }

        try {
            if (!(screen instanceof DioramaMapAccess access)) {
                LogUtils.getLogger().warn("Geotagged Diorama map access unavailable");
                return false;
            }
            if (access.geotagged$overControls(x, y) || screen.getClass().getMethod("menu").invoke(screen) != null) {
                LogUtils.getLogger().info("Geotagged Diorama click blocked by map controls or menu");
                return false;
            }

            Object drawMode = screen.getClass().getMethod("drawMode").invoke(screen);
            if (!Boolean.FALSE.equals(drawMode.getClass().getMethod("active").invoke(drawMode))) {
                LogUtils.getLogger().info("Geotagged Diorama click blocked by drawing mode");
                return false;
            }
        } catch (ReflectiveOperationException | RuntimeException exception) {
            LogUtils.getLogger().warn("Geotagged Diorama could not inspect click context", exception);
            return false;
        }

        pendingOpen = new PendingOpen(screen, screenshot);
        LogUtils.getLogger().info("Geotagged Diorama queued screenshot {}", screenshot.entry().name());
        return true;
    }

    private static void finishPendingOpen() {
        PendingOpen pending = pendingOpen;
        pendingOpen = null;
        if (pending == null) {
            return;
        }

        Minecraft minecraft = Minecraft.getInstance();
        Screenshot screenshot = pending.screenshot();
        if (minecraft.gui.screen() != pending.screen() || publishedAlbum == null
                || publishedAlbum != GeotaggedScreenshots.ALBUM
                || publishedAlbum.getScreenshot(screenshot.entry().name()) != screenshot.image()) {
            LogUtils.getLogger().info("Geotagged Diorama queued click discarded because the map or album changed");
            return;
        }

        ScreenshotMetadata.Entry entry = screenshot.entry();
        minecraft.gui.setScreen(new ScreenshotView(screenshot.image(), new Vec3(entry.x(), entry.y(), entry.z()), pending.screen()));
        HITS.clear();
        LogUtils.getLogger().info("Geotagged Diorama opened screen: {}", minecraft.gui.screen());
    }

    private record PendingOpen(Screen screen, Screenshot screenshot) {
    }

    public record Screenshot(ScreenshotMetadata.Entry entry, GeotaggedScreenshot image) {
    }

    private record Hit(Screenshot screenshot, int left, int top, int right, int bottom) {
    }
}
