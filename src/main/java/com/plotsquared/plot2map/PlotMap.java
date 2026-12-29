package com.plotsquared.plot2map;

import com.sk89q.worldedit.math.BlockVector2;
import org.bukkit.World;

import java.util.List;

/**
 * A web map plots can be displayed on. The implementations must only be loaded if the plugin of the map is installed.
 */
interface PlotMap {

    /**
     * Replaces all markers on the map.
     */
    void update(List<PlotMarker> markers);

    String name();

    /**
     * @return the address of the position on the map, or null if the address of the map is not configured or the world is not
     *         on the map
     */
    String link(World world, BlockVector2 position);

}
