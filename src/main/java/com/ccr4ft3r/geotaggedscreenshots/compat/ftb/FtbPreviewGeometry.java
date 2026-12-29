package com.ccr4ft3r.geotaggedscreenshots.compat.ftb;

final class FtbPreviewGeometry {
    static final int LARGE_MAP_SIZE = 18;

    private FtbPreviewGeometry() {
    }

    static double largeMapScale(int regionTileSize) {
        return LARGE_MAP_SIZE * 128D / Math.max(1, regionTileSize);
    }

    static Bounds fit(int imageWidth, int imageHeight, int slotWidth, int slotHeight, int maxSide) {
        double scale = Math.min((double) Math.min(slotWidth, maxSide) / imageWidth,
                (double) Math.min(slotHeight, maxSide) / imageHeight);
        double width = imageWidth * scale;
        double height = imageHeight * scale;
        return new Bounds((slotWidth - width) / 2D, (slotHeight - height) / 2D, width, height);
    }

    record Bounds(double x, double y, double width, double height) {
    }
}
