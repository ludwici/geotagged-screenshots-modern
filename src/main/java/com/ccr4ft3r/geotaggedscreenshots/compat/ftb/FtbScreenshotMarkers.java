package com.ccr4ft3r.geotaggedscreenshots.compat.ftb;

import com.ccr4ft3r.geotaggedscreenshots.GeotaggedScreenshots;
import com.ccr4ft3r.geotaggedscreenshots.container.GeotaggedScreenshot;
import com.ccr4ft3r.geotaggedscreenshots.container.ScreenshotMetadata;
import com.ccr4ft3r.geotaggedscreenshots.container.WorldScreenshotAlbum;
import com.mojang.logging.LogUtils;
import dev.ftb.mods.ftbchunks.api.client.event.AddMapIconEvent;
import dev.ftb.mods.ftbchunks.api.neoforge.FTBChunksClientEvent;
import net.neoforged.neoforge.common.NeoForge;
import dev.ftb.mods.ftbchunks.client.gui.map.LargeMapScreen;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class FtbScreenshotMarkers {
    private static WorldScreenshotAlbum cachedAlbum;
    private static final Map<String, List<FtbScreenshotIcon>> ICONS = new HashMap<>();
    private static boolean registered;
    private static boolean mapRefreshAvailable = true;

    private FtbScreenshotMarkers() {
    }

    public static void register() {
        if (registered) {
            return;
        }

        try {
            NeoForge.EVENT_BUS.addListener(FTBChunksClientEvent.MapIcon.class, event -> addIcons(event.getEventData()));
            GeotaggedScreenshots.setFtbRefresh(FtbScreenshotMarkers::refresh);
            registered = true;
        } catch (LinkageError error) {
            LogUtils.getLogger().warn("FTB Chunks screenshot integration is unavailable for the installed API", error);
        }
    }

    private static void refresh() {
        cachedAlbum = null;
        ICONS.clear();
        if (mapRefreshAvailable) {
            try {
                LargeMapScreen.refreshIconsIfOpen();
            } catch (LinkageError error) {
                mapRefreshAvailable = false;
                LogUtils.getLogger().debug("FTB Chunks large map refresh is unavailable", error);
            }
        }
    }

    private static void addIcons(AddMapIconEvent.Data event) {
        if (event.mapType().isWorldIcon() || GeotaggedScreenshots.SCREENSHOT_TASKS.isStopping()) {
            return;
        }

        WorldScreenshotAlbum album = GeotaggedScreenshots.ALBUM;
        if (album == null) {
            cachedAlbum = null;
            ICONS.clear();
            return;
        }

        if (cachedAlbum != album) {
            ICONS.clear();
            for (ScreenshotMetadata.Entry entry : ScreenshotMetadata.entries()) {
                GeotaggedScreenshot screenshot = album.getScreenshot(entry.name());
                if (screenshot != null) {
                    ICONS.computeIfAbsent(entry.dimension(), key -> new ArrayList<>()).add(new FtbScreenshotIcon(album, entry, screenshot));
                }
            }
            cachedAlbum = album;
        }

        List<FtbScreenshotIcon> icons = ICONS.get(event.dimension().identifier().toString());
        if (icons != null) {
            for (FtbScreenshotIcon icon : icons) {
                event.add(icon);
            }
        }
    }
}
