package com.plotsquared.plot2map;

import org.bukkit.configuration.file.FileConfiguration;

/**
 * The settings of the marker layer.
 */
record LayerSettings(String name, boolean hideByDefault, int priority, int minZoom) {

    static LayerSettings of(final FileConfiguration config) {
        return new LayerSettings(
                config.getString("layer.name"),
                config.getBoolean("layer.hidebydefault"),
                config.getInt("layer.layerprio"),
                config.getInt("layer.minzoom")
        );
    }

}
