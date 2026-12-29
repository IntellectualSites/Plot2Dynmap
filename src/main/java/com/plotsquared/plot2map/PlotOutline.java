package com.plotsquared.plot2map;

import com.sk89q.worldedit.math.BlockVector2;
import com.sk89q.worldedit.regions.CuboidRegion;

import java.awt.Rectangle;
import java.awt.geom.Area;
import java.awt.geom.PathIterator;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;

/**
 * The corners of a marker polygon.
 */
record PlotOutline(double[] x, double[] z) {

    /**
     * Combines the regions of a plot into a single outline. If that is not possible, because the merged plots surround a plot
     * that is not part of the merge, an outline is returned for every region instead, as dynmap doesn't support polygons with
     * holes.
     */
    static List<PlotOutline> of(final Collection<CuboidRegion> regions) {
        final Area area = toArea(regions);
        if (area.isSingular()) {
            return toRings(area);
        }
        return regions.stream().map(region -> toRings(new Area(toRectangle(region))).get(0)).toList();
    }

    /**
     * Combines the regions of a plot into a single polygon, for maps that support polygons with holes. The first ring is the
     * outer one, all others are holes.
     */
    static List<PlotOutline> rings(final Collection<CuboidRegion> regions) {
        return toRings(toArea(regions)).stream()
                .sorted(Comparator.comparingDouble(PlotOutline::enclosedArea).reversed())
                .toList();
    }

    /**
     * The center of a plot. If that is outside the plot, because the merged plots surround it, the center of the largest region
     * is used.
     */
    static BlockVector2 center(final Collection<CuboidRegion> regions) {
        final Rectangle bounds = toArea(regions).getBounds();
        final int x = (int) bounds.getCenterX();
        final int z = (int) bounds.getCenterY();
        return regions.stream().anyMatch(region -> toRectangle(region).contains(x, z))
                ? BlockVector2.at(x, z)
                : regions.stream()
                // The regions are not ordered, so the position is used to always select the same one
                .max(Comparator.<CuboidRegion>comparingLong(region -> (long) region.getWidth() * region.getLength())
                        .thenComparingInt(region -> -region.getMinimumPoint().z())
                        .thenComparingInt(region -> -region.getMinimumPoint().x()))
                .map(region -> region.getCenter().toBlockPoint().toBlockVector2())
                .orElseThrow();
    }

    private static Area toArea(final Collection<CuboidRegion> regions) {
        final Area area = new Area();
        for (final CuboidRegion region : regions) {
            area.add(new Area(toRectangle(region)));
        }
        return area;
    }

    private static Rectangle toRectangle(final CuboidRegion region) {
        return new Rectangle(
                region.getMinimumPoint().x(),
                region.getMinimumPoint().z(),
                region.getWidth(),
                region.getLength()
        );
    }

    private static List<PlotOutline> toRings(final Area area) {
        final List<PlotOutline> rings = new ArrayList<>();
        final List<double[]> corners = new ArrayList<>();
        final double[] point = new double[6];
        for (final PathIterator path = area.getPathIterator(null); !path.isDone(); path.next()) {
            if (path.currentSegment(point) == PathIterator.SEG_CLOSE) {
                rings.add(new PlotOutline(
                        corners.stream().mapToDouble(corner -> corner[0]).toArray(),
                        corners.stream().mapToDouble(corner -> corner[1]).toArray()
                ));
                corners.clear();
            } else {
                corners.add(new double[]{point[0], point[1]});
            }
        }
        return rings;
    }

    private double enclosedArea() {
        double sum = 0;
        for (int i = 0; i < this.x.length; i++) {
            final int next = (i + 1) % this.x.length;
            sum += this.x[i] * this.z[next] - this.x[next] * this.z[i];
        }
        return Math.abs(sum) / 2;
    }

}
