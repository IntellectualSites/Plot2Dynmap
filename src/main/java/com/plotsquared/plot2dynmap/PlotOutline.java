package com.plotsquared.plot2dynmap;

import com.sk89q.worldedit.regions.CuboidRegion;

import java.awt.Rectangle;
import java.awt.geom.Area;
import java.awt.geom.PathIterator;
import java.util.ArrayList;
import java.util.Collection;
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
        final Area area = new Area();
        for (final CuboidRegion region : regions) {
            area.add(new Area(toRectangle(region)));
        }
        if (area.isSingular()) {
            return List.of(of(area));
        }
        return regions.stream().map(region -> of(new Area(toRectangle(region)))).toList();
    }

    private static Rectangle toRectangle(final CuboidRegion region) {
        return new Rectangle(
                region.getMinimumPoint().x(),
                region.getMinimumPoint().z(),
                region.getWidth(),
                region.getLength()
        );
    }

    private static PlotOutline of(final Area area) {
        final List<double[]> corners = new ArrayList<>();
        final double[] point = new double[6];
        for (final PathIterator path = area.getPathIterator(null); !path.isDone(); path.next()) {
            if (path.currentSegment(point) != PathIterator.SEG_CLOSE) {
                corners.add(new double[]{point[0], point[1]});
            }
        }
        return new PlotOutline(
                corners.stream().mapToDouble(corner -> corner[0]).toArray(),
                corners.stream().mapToDouble(corner -> corner[1]).toArray()
        );
    }

}
