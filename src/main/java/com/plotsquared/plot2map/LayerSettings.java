package com.plotsquared.plot2map;

import org.bukkit.configuration.file.FileConfiguration;

import java.util.EnumMap;
import java.util.Map;

/**
 * The settings of a marker layer.
 */
record LayerSettings(String name, boolean hideByDefault, int priority, int minZoom) {

    static Map<PlotLayer, LayerSettings> of(final FileConfiguration config) {
        final Map<PlotLayer, LayerSettings> settings = new EnumMap<>(PlotLayer.class);
        for (final PlotLayer layer : PlotLayer.values()) {
            settings.put(layer, new LayerSettings(
                    config.getString(layer.configPath() + ".name"),
                    config.getBoolean(layer.configPath() + ".hidebydefault"),
                    config.getInt(layer.configPath() + ".layerprio"),
                    config.getInt(layer.configPath() + ".minzoom")
            ));
        }
        return settings;
    }

}
