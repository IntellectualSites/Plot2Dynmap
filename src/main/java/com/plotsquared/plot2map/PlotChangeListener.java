package com.plotsquared.plot2map;

import com.google.common.eventbus.Subscribe;
import com.plotsquared.core.events.PlayerEnterPlotEvent;
import com.plotsquared.core.events.PlayerLeavePlotEvent;
import com.plotsquared.core.events.PlayerTeleportToPlotEvent;
import com.plotsquared.core.events.PlotEvent;

/**
 * Listens to all changes of plots. The common superclass is used, as not all events exist in all supported PlotSquared versions.
 */
final class PlotChangeListener {

    private final Runnable onChange;

    PlotChangeListener(final Runnable onChange) {
        this.onChange = onChange;
    }

    @Subscribe
    public void onPlotEvent(final PlotEvent event) {
        // These are called all the time and don't change the plot
        if (event instanceof PlayerEnterPlotEvent
                || event instanceof PlayerLeavePlotEvent
                || event instanceof PlayerTeleportToPlotEvent) {
            return;
        }
        this.onChange.run();
    }

}
