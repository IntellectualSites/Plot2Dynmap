package com.plotsquared.plot2dynmap;

import org.bukkit.configuration.file.FileConfiguration;

/**
 * The settings of the marker layer.
 */
record LayerSettings(String name, boolean hideByDefault, int priority, int minZoom) {

    static LayerSettings of(final FileConfiguration config) {
        return new LayerSettings(
                config.getString("layer.name", "PlotSquared"),
                config.getBoolean("layer.hidebydefault", false),
                config.getInt("layer.layerprio", 10),
                config.getInt("layer.minzoom", 0)
        );
    }

}
