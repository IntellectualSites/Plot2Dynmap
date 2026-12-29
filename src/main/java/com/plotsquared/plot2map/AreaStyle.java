package com.plotsquared.plot2map;

import org.bukkit.configuration.file.FileConfiguration;

/**
 * @param label name shown for the marker, or null to use the alias or plot ID
 * @param icon  file name of the icon, or empty for no icon
 */
record AreaStyle(String strokeColor, double strokeOpacity, int strokeWeight, String fillColor, double fillOpacity,
                 String label, String icon) {

    private static final AreaStyle FALLBACK = new AreaStyle("#6666CC", 0.8, 8, "#FFFFFF", 0.01, null, "");
    private static final int INVALID_COLOR = 0xFF0000;

    static AreaStyle of(final FileConfiguration config, final String path) {
        return of(config, path, FALLBACK);
    }

    static AreaStyle of(final FileConfiguration config, final String path, final AreaStyle def) {
        return new AreaStyle(
                config.getString(path + ".strokeColor", def.strokeColor),
                config.getDouble(path + ".strokeOpacity", def.strokeOpacity),
                config.getInt(path + ".strokeWeight", def.strokeWeight),
                config.getString(path + ".fillColor", def.fillColor),
                config.getDouble(path + ".fillOpacity", def.fillOpacity),
                config.getString(path + ".label", null),
                config.getString(path + ".icon", def.icon)
        );
    }

    int strokeRgb() {
        return parseColor(this.strokeColor);
    }

    int fillRgb() {
        return parseColor(this.fillColor);
    }

    private static int parseColor(final String color) {
        try {
            return Integer.parseInt(color.substring(1), 16);
        } catch (final NumberFormatException e) {
            e.printStackTrace();
            return INVALID_COLOR;
        }
    }

}
