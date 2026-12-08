package com.ccr4ft3r.geotaggedscreenshots.container;

import com.ccr4ft3r.geotaggedscreenshots.ModConstants;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.mojang.logging.LogUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.Vec3;

import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.StandardCopyOption;
import java.nio.file.Path;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.List;
import java.util.UUID;

public final class ScreenshotMetadata {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Map<String, Entry> ENTRIES = new LinkedHashMap<>();
    private static String worldId;

    private ScreenshotMetadata() {
    }

    public static String currentWorldId() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) {
            return null;
        }

        if (minecraft.getSingleplayerServer() != null) {
            return "singleplayer:" + minecraft.getSingleplayerServer().getWorldPath(LevelResource.ROOT).getFileName();
        }

        if (minecraft.getCurrentServer() != null) {
            return "multiplayer:" + minecraft.getCurrentServer().ip;
        }

        return "world:" + minecraft.level.dimension().location();
    }

    public static synchronized void load(String id) {
        if (id.equals(worldId)) {
            return;
        }

        worldId = id;
        ENTRIES.clear();
        read(path(id), ENTRIES);
    }

    private static void read(Path path, Map<String, Entry> target) {
        if (!Files.isRegularFile(path)) {
            return;
        }

        try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            Entry[] entries = GSON.fromJson(reader, Entry[].class);
            if (entries != null) {
                for (Entry entry : entries) {
                    if (entry != null && entry.name() != null && entry.dimension() != null) {
                        target.put(entry.name(), entry);
                    }
                }
            }
        } catch (Exception exception) {
            LogUtils.getLogger().warn("Could not load screenshot locations from {}", path, exception);
        }
    }

    public static synchronized Collection<Entry> entries() {
        return List.copyOf(ENTRIES.values());
    }

    public static synchronized void saveScreenshot(String id, String name, Vec3 position, ResourceKey<Level> dimension) {
        if (id == null) {
            return;
        }

        Path path = path(id);
        Map<String, Entry> entries = ENTRIES;
        if (!id.equals(worldId)) {
            entries = new LinkedHashMap<>();
            read(path, entries);
        }

        entries.put(name, entry(name, position, dimension));
        write(path, entries);
    }

    public static synchronized void importWaypoint(String name, Vec3 position, ResourceKey<Level> dimension) {
        if (worldId != null && !ENTRIES.containsKey(name)) {
            ENTRIES.put(name, entry(name, position, dimension));
            write(path(worldId), ENTRIES);
        }
    }

    private static Entry entry(String name, Vec3 position, ResourceKey<Level> dimension) {
        return new Entry(name, (int) Math.floor(position.x), (int) Math.floor(position.y),
                (int) Math.floor(position.z), dimension.location().toString());
    }

    private static Path path(String worldId) {
        String id = UUID.nameUUIDFromBytes(worldId.getBytes(StandardCharsets.UTF_8)).toString();
        return ModConstants.SCREENSHOTS_DIR.toPath().resolve("geotagged_locations").resolve(id + ".json");
    }

    private static void write(Path path, Map<String, Entry> entries) {
        Path temporary = null;
        try {
            Files.createDirectories(path.getParent());
            temporary = Files.createTempFile(path.getParent(), path.getFileName().toString(), ".tmp");
            try (Writer writer = Files.newBufferedWriter(temporary, StandardCharsets.UTF_8)) {
                GSON.toJson(entries.values(), writer);
            }

            try {
                Files.move(temporary, path, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException exception) {
                Files.move(temporary, path, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (Exception exception) {
            LogUtils.getLogger().error("Could not save screenshot locations to {}", path, exception);
        } finally {
            if (temporary != null) {
                try {
                    Files.deleteIfExists(temporary);
                } catch (Exception exception) {
                    LogUtils.getLogger().warn("Could not remove temporary screenshot metadata {}", temporary, exception);
                }
            }
        }
    }

    public record Entry(String name, int x, int y, int z, String dimension) {
    }
}
