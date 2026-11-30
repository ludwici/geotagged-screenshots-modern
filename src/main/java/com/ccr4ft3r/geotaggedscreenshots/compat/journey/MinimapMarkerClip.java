package com.ccr4ft3r.geotaggedscreenshots.compat.journey;

import java.awt.geom.Point2D;
import java.util.function.Predicate;

public final class MinimapMarkerClip {
    private static final ThreadLocal<Predicate<Point2D.Double>> BOUNDARY = new ThreadLocal<>();

    private MinimapMarkerClip() {
    }

    public static void begin(Predicate<Point2D.Double> boundary) {
        BOUNDARY.set(boundary);
    }

    public static void end() {
        BOUNDARY.remove();
    }

    public static boolean shouldDraw(double x, double y, double width, double height, double rotation) {
        Predicate<Point2D.Double> boundary = BOUNDARY.get();
        return boundary == null || fits(boundary, x, y, width, height, rotation);
    }

    static boolean fits(Predicate<Point2D.Double> boundary, double x, double y, double width, double height, double rotation) {
        double cx = x + width / 2.0;
        double cy = y + height / 2.0;
        double radians = Math.toRadians(-rotation);
        double cos = Math.cos(radians);
        double sin = Math.sin(radians);

        // Match JourneyMap's integer blit bounds and its rotation around the image center.
        return contains(boundary, (int) x, (int) y, cx, cy, cos, sin)
                && contains(boundary, (int) (x + width), (int) y, cx, cy, cos, sin)
                && contains(boundary, (int) x, (int) (y + height), cx, cy, cos, sin)
                && contains(boundary, (int) (x + width), (int) (y + height), cx, cy, cos, sin);
    }

    private static boolean contains(Predicate<Point2D.Double> boundary, double x, double y, double cx, double cy, double cos, double sin) {
        double dx = x - cx;
        double dy = y - cy;
        return boundary.test(new Point2D.Double(cx + dx * cos - dy * sin, cy + dx * sin + dy * cos));
    }
}
