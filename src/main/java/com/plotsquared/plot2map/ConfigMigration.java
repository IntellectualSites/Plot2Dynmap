package com.plotsquared.plot2map;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;

/**
 * Takes over the settings of Plot2Dynmap 7. The HTML of the popup is not taken over, as the placeholders have changed.
 */
final class ConfigMigration {

    private static final String[] SECTIONS = {"update", "layer", "plotstyle", "custstyle", "ownerstyle"};

    private ConfigMigration() {
    }

    static void migrate(final FileConfiguration oldConfig, final FileConfiguration config) {
        for (final String name : SECTIONS) {
            final ConfigurationSection section = oldConfig.getConfigurationSection(name);
            if (section != null) {
                copy(section, config, name);
            }
        }
    }

    private static void copy(final ConfigurationSection section, final FileConfiguration config, final String path) {
        for (final String key : section.getKeys(true)) {
            if (!section.isConfigurationSection(key)) {
                config.set(path + "." + key, section.get(key));
            }
        }
    }

}
