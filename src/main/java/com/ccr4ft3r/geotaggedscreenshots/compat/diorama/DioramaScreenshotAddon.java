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
    private final List<MapLayer> layers = new ArrayList<>();
    private DioramaApi api;
    private WorldId shownWorld;
    private boolean dirty = true;

    @Override
    public void onReady(DioramaApi api) {
        this.api = api;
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
                String label = entry.name().replaceAll("§.", "").strip();
                if (label.length() > Marker.MAX_LABEL_LENGTH) {
                    label = label.substring(0, Marker.MAX_LABEL_LENGTH);
                }
                marker = Marker.builder(DimensionId.of(entry.dimension()), entry.x() + 0.5, entry.y(), entry.z() + 0.5)
                        .rgb(0x5FA9DB).size(Marker.MAX_SIZE).label(label).build();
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

    public static void addHit(Screenshot screenshot, float x, float y, float half) {
        HITS.add(new Hit(screenshot, x, y, half));
    }

    public static boolean openAt(Screen screen, double x, double y) {
        if (screen != hitScreen || publishedAlbum == null || publishedAlbum != GeotaggedScreenshots.ALBUM
                || System.nanoTime() - hitFrame > 1_000_000_000L) {
            return false;
        }

        for (int index = HITS.size() - 1; index >= 0; index--) {
            Hit hit = HITS.get(index);
            if (Math.abs(x - hit.x()) <= hit.half() && Math.abs(y - hit.y()) <= hit.half()) {
                Screenshot screenshot = hit.screenshot();
                ScreenshotMetadata.Entry entry = screenshot.entry();
                if (publishedAlbum.getScreenshot(entry.name()) != screenshot.image()) {
                    return false;
                }
                Minecraft.getInstance().gui.setScreen(new ScreenshotView(screenshot.image(), new Vec3(entry.x(), entry.y(), entry.z()), screen));
                HITS.clear();
                return true;
            }
        }
        return false;
    }

    public record Screenshot(ScreenshotMetadata.Entry entry, GeotaggedScreenshot image) {
    }

    private record Hit(Screenshot screenshot, float x, float y, float half) {
    }
}
