package com.plotsquared.plot2dynmap;

import java.util.List;

/**
 * A web map plots can be displayed on. The implementations must only be loaded if the plugin of the map is installed.
 */
interface PlotMap {

    /**
     * Replaces all markers on the map.
     */
    void update(List<PlotMarker> markers);

}
