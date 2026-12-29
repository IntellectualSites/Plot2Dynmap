package com.plotsquared.plot2map;

import com.sk89q.worldedit.regions.CuboidRegion;
import org.bukkit.World;

import java.util.Collection;

/**
 * The marker of a plot, independent of the web map it is displayed on.
 *
 * @param layer the layer the plot belongs to
 * @param title plain text
 * @param hover HTML shown when hovering over the plot, or null
 * @param popup HTML shown when clicking the plot
 * @param icon  or null
 */
record PlotMarker(PlotLayer layer, World world, String plotId, String title, String hover, String popup,
                  Collection<CuboidRegion> regions, AreaStyle style, PlotIcon icon) {

}
