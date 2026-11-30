package com.ccr4ft3r.geotaggedscreenshots.compat.journey;

import org.junit.jupiter.api.Test;

import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MinimapMarkerClipTest {
    private static final Predicate<Point2D.Double> CIRCLE = point -> point.distanceSq(100, 100) < 10000;

    @Test
    void acceptsImageInsideCircle() {
        assertTrue(MinimapMarkerClip.fits(CIRCLE, 78, 88, 44, 24, 0));
    }

    @Test
    void rejectsImageOutsideCircleButInsideBoundingRectangle() {
        assertFalse(MinimapMarkerClip.fits(CIRCLE, 8, 8, 44, 24, 0));
    }

    @Test
    void rejectsPartiallyOutsideImage() {
        assertFalse(MinimapMarkerClip.fits(CIRCLE, 164, 88, 44, 24, 0));
    }

    @Test
    void accountsForImageRotation() {
        Rectangle2D.Double rect = new Rectangle2D.Double(0, 0, 100, 100);
        assertTrue(MinimapMarkerClip.fits(rect::contains, 12, 35, 60, 20, 0));
        assertFalse(MinimapMarkerClip.fits(rect::contains, 12, 5, 60, 20, 90));
    }

    @Test
    void doesNotClipOutsideMinimapPass() {
        MinimapMarkerClip.begin(CIRCLE);
        try {
            assertFalse(MinimapMarkerClip.shouldDraw(8, 8, 44, 24, 0));
        } finally {
            MinimapMarkerClip.end();
        }
        assertTrue(MinimapMarkerClip.shouldDraw(8, 8, 44, 24, 0));
    }
}
