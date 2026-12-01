package me.demro.wgextender.visual;

import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Builds the particle outline of a cuboid block selection.
 *
 * <p>The outline uses the outer block boundary: a single-block selection
 * produces a 1x1x1 box. Points are automatically thinned for large selections
 * so the particle budget is respected.</p>
 */
public final class SelectionOutlineBuilder {

    private static final double MIN_STEP = 0.25D;
    private static final int HARD_POINT_LIMIT = 20_000;

    private SelectionOutlineBuilder() {
    }

    public static @NotNull Outline build(int minX, int minY, int minZ,
                                         int maxX, int maxY, int maxZ,
                                         double spacing, int maxParticles) {
        if (minX > maxX || minY > maxY || minZ > maxZ) {
            throw new IllegalArgumentException("Selection minimum point must not be greater than maximum point.");
        }

        int width = maxX - minX + 1;
        int height = maxY - minY + 1;
        int length = maxZ - minZ + 1;
        int limit = Math.max(8, Math.min(maxParticles, HARD_POINT_LIMIT));

        double x1 = minX;
        double y1 = minY;
        double z1 = minZ;
        double x2 = (double) maxX + 1.0D;
        double y2 = (double) maxY + 1.0D;
        double z2 = (double) maxZ + 1.0D;

        double dx = x2 - x1;
        double dy = y2 - y1;
        double dz = z2 - z1;
        double totalLength = 4.0D * (dx + dy + dz);

        double step = Math.max(MIN_STEP, spacing);
        if (!Double.isFinite(step)) {
            step = 1.0D;
        }
        // Start close to the particle budget to avoid generating a huge list
        // for very large selections.
        step = Math.max(step, totalLength / Math.max(1, limit - 8));

        List<Point> points = buildPoints(x1, y1, z1, x2, y2, z2, step);
        double maxDimension = Math.max(dx, Math.max(dy, dz));
        int attempts = 0;
        while (points.size() > limit && step <= maxDimension * 2.0D && attempts++ < 32) {
            step *= 1.35D;
            points = buildPoints(x1, y1, z1, x2, y2, z2, step);
        }

        long volume = (long) width * height;
        if (length > 0 && volume > Long.MAX_VALUE / length) {
            volume = Long.MAX_VALUE;
        } else {
            volume *= length;
        }

        return new Outline(List.copyOf(points), width, height, length, volume);
    }

    private static @NotNull List<Point> buildPoints(double x1, double y1, double z1,
                                                    double x2, double y2, double z2,
                                                    double step) {
        Set<Point> points = new LinkedHashSet<>();
        // Bottom and top rectangles.
        addEdge(points, x1, y1, z1, x2, y1, z1, step);
        addEdge(points, x1, y1, z2, x2, y1, z2, step);
        addEdge(points, x1, y2, z1, x2, y2, z1, step);
        addEdge(points, x1, y2, z2, x2, y2, z2, step);
        // Vertical edges.
        addEdge(points, x1, y1, z1, x1, y2, z1, step);
        addEdge(points, x2, y1, z1, x2, y2, z1, step);
        addEdge(points, x1, y1, z2, x1, y2, z2, step);
        addEdge(points, x2, y1, z2, x2, y2, z2, step);
        // Remaining edges along Z.
        addEdge(points, x1, y1, z1, x1, y1, z2, step);
        addEdge(points, x2, y1, z1, x2, y1, z2, step);
        addEdge(points, x1, y2, z1, x1, y2, z2, step);
        addEdge(points, x2, y2, z1, x2, y2, z2, step);
        return new ArrayList<>(points);
    }

    private static void addEdge(@NotNull Set<Point> points,
                                double x1, double y1, double z1,
                                double x2, double y2, double z2,
                                double step) {
        double length = Math.max(Math.abs(x2 - x1), Math.max(Math.abs(y2 - y1), Math.abs(z2 - z1)));
        int segments = Math.max(1, (int) Math.ceil(length / step));

        for (int index = 0; index <= segments; index++) {
            double ratio = (double) index / segments;
            points.add(new Point(
                    quantize(x1 + (x2 - x1) * ratio),
                    quantize(y1 + (y2 - y1) * ratio),
                    quantize(z1 + (z2 - z1) * ratio)
            ));
        }
    }

    private static double quantize(double value) {
        double rounded = Math.rint(value * 10_000.0D) / 10_000.0D;
        return rounded == -0.0D ? 0.0D : rounded;
    }

    public record Point(double x, double y, double z) {
    }

    public record Outline(@NotNull List<Point> points,
                          int width,
                          int height,
                          int length,
                          long volume) {
    }
}
