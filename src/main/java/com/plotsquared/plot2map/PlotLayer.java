package com.plotsquared.plot2map;

/**
 * The layers plots are separated into. Each of them can be toggled on the web map.
 */
enum PlotLayer {

    PLAYERS("layers.players", "plot2.markerset", "plotsquared_plots"),
    SERVER("layers.server", "plot2.serverset", "plotsquared_server_plots");

    private final String configPath;
    private final String dynmapId;
    private final String squaremapKey;

    PlotLayer(final String configPath, final String dynmapId, final String squaremapKey) {
        this.configPath = configPath;
        this.dynmapId = dynmapId;
        this.squaremapKey = squaremapKey;
    }

    String configPath() {
        return this.configPath;
    }

    String dynmapId() {
        return this.dynmapId;
    }

    String squaremapKey() {
        return this.squaremapKey;
    }

}
