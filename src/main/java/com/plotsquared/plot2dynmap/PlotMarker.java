package com.plotsquared.plot2dynmap;

import com.sk89q.worldedit.regions.CuboidRegion;
import org.bukkit.World;

import java.util.Collection;

/**
 * The marker of a plot, independent of the web map it is displayed on.
 *
 * @param label       plain text
 * @param description HTML of the popup
 */
record PlotMarker(World world, String plotId, String label, Collection<CuboidRegion> regions, AreaStyle style,
                  String description) {

}
