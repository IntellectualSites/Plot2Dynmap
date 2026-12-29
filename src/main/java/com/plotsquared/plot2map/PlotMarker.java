package com.plotsquared.plot2map;

import com.sk89q.worldedit.regions.CuboidRegion;
import org.bukkit.World;

import java.util.Collection;

/**
 * The marker of a plot, independent of the web map it is displayed on.
 *
 * @param title plain text
 * @param hover HTML shown when hovering over the plot, or null
 * @param popup HTML shown when clicking the plot
 */
record PlotMarker(World world, String plotId, String title, String hover, String popup,
                  Collection<CuboidRegion> regions, AreaStyle style) {

}
