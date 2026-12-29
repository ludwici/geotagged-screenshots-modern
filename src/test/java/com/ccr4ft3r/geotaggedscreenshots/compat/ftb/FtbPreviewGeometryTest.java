package com.ccr4ft3r.geotaggedscreenshots.compat.ftb;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class FtbPreviewGeometryTest {
    @Test
    void keepsPreviewSizeAtEveryMapZoom() {
        for (int tileSize : new int[]{2, 16, 128, 512, 1024, 2048}) {
            double size = Math.max(6, tileSize / 128D * FtbPreviewGeometry.largeMapScale(tileSize));
            assertEquals(18, size, 0.000001);
        }
    }

    @Test
    void centersWideImageWithoutDistortingIt() {
        FtbPreviewGeometry.Bounds bounds = FtbPreviewGeometry.fit(1920, 1080, 18, 18, 18);
        assertEquals(18, bounds.width(), 0.000001);
        assertEquals(10.125, bounds.height(), 0.000001);
        assertEquals(0, bounds.x(), 0.000001);
        assertEquals(3.9375, bounds.y(), 0.000001);
    }

    @Test
    void fitsPortraitImageInNormalizedMinimapSlot() {
        FtbPreviewGeometry.Bounds bounds = FtbPreviewGeometry.fit(100, 200, 1, 1, 1);
        assertEquals(0.5, bounds.width(), 0.000001);
        assertEquals(1, bounds.height(), 0.000001);
        assertEquals(0.25, bounds.x(), 0.000001);
        assertEquals(0, bounds.y(), 0.000001);
    }

    @Test
    void capsLargePreviewEvenIfTheWidgetIsBigger() {
        FtbPreviewGeometry.Bounds bounds = FtbPreviewGeometry.fit(100, 100, 40, 40, 18);
        assertEquals(18, bounds.width(), 0.000001);
        assertEquals(18, bounds.height(), 0.000001);
        assertEquals(11, bounds.x(), 0.000001);
        assertEquals(11, bounds.y(), 0.000001);
    }
}
