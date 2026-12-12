package com.ccr4ft3r.geotaggedscreenshots.container;

import com.ccr4ft3r.geotaggedscreenshots.util.ImageUtil;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.ExternalTextureProvider;
import net.minecraft.client.renderer.texture.TextureResources;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.Identifier;
import java.util.UUID;

import java.io.File;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

public class GeotaggedScreenshot {
    private final String name;
    private final Map<ImageType, File> fileByType = new EnumMap<>(ImageType.class);
    private final Map<ImageType, CompletableFuture<NativeImage>> futureByType = new EnumMap<>(ImageType.class);
    private final Map<ImageType, Identifier> textureByType = new EnumMap<>(ImageType.class);
    private final Map<ImageType, TextureResources> resourcesByType = new EnumMap<>(ImageType.class);

    public GeotaggedScreenshot(String name) {
        this.name = name;
    }

    public CompletableFuture<NativeImage> getImageFuture(ImageType type) {
        if (!futureByType.containsKey(type)) {
            File file = getFile(type);
            if (file.exists()) {
                futureByType.put(type, ImageUtil.loadImage(file));
            }
        }
        return futureByType.get(type);
    }

    public GeotaggedScreenshot setFile(ImageType type, File file) {
        fileByType.put(type, file);
        return this;
    }

    public File getFile(ImageType type) {
        return fileByType.computeIfAbsent(type, t -> {
            File png = new File(type.getDir(), name + ".png");
            if (png.exists() || type == ImageType.THUMBNAIL) {
                return png;
            }

            File jpg = new File(type.getDir(), name + ".jpg");
            return jpg.exists() ? jpg : png;
        });
    }

    public Identifier getId(ImageType type) {
        Identifier id = textureByType.get(type);
        if (id != null) {
            return id;
        }

        CompletableFuture<NativeImage> future = getImageFuture(type);
        if (future == null || !future.isDone()) {
            return null;
        }

        NativeImage image = future.getNow(null);
        if (image == null) {
            return null;
        }

        id = Identifier.fromNamespaceAndPath("geotagged_screenshots", "images/" + UUID.randomUUID().toString());
        TextureResources resources = TextureResources.from2dImage(() -> "Geotagged " + type.name().toLowerCase(), image);
        TextureManager textureManager = Minecraft.getInstance().getTextureManager();
        try {
            textureManager.registerProvider(id, new ExternalTextureProvider(resources));
            textureManager.getTexture(id);
        } catch (RuntimeException | Error exception) {
            try {
                textureManager.release(id);
            } finally {
                resources.close();
            }
            throw exception;
        }
        resourcesByType.put(type, resources);
        textureByType.put(type, id);
        return id;
    }

    public void close() {
        Arrays.stream(ImageType.values()).forEach(this::close);
    }

    public void close(ImageType type) {
        Identifier id = textureByType.remove(type);
        if (id != null) {
            Minecraft.getInstance().getTextureManager().release(id);
        }

        TextureResources resources = resourcesByType.remove(type);
        if (resources != null) {
            resources.close();
        }

        CompletableFuture<NativeImage> future = futureByType.remove(type);
        if (future != null) {
            future.thenAccept(image -> {
                if (image != null) {
                    image.close();
                }
            });
        }
    }

    public String getName() {
        return name;
    }
}
