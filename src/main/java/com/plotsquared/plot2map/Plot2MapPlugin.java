package com.plotsquared.plot2map;

import com.plotsquared.core.PlotSquared;
import com.plotsquared.core.configuration.Settings;
import com.plotsquared.core.database.DBFunc;
import com.plotsquared.core.plot.Plot;
import com.plotsquared.core.plot.flag.implementations.DescriptionFlag;
import com.plotsquared.core.plot.flag.implementations.HideInfoFlag;
import com.plotsquared.core.plot.world.PlotAreaManager;
import com.plotsquared.core.util.query.PlotQuery;
import org.apache.commons.lang3.StringEscapeUtils;
import org.apache.commons.lang3.StringUtils;
import org.bstats.bukkit.Metrics;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TimeZone;
import java.util.UUID;
import java.util.logging.Level;
import java.util.stream.Collectors;

@SuppressWarnings("unused")
public class Plot2MapPlugin extends JavaPlugin implements Runnable {

    private static final String DEF_INFO_ELEMENT = "%key% <span style=\"font-weight:bold;\">%values%</span><br>";
    private static final String DEF_INFO_WINDOW =
            "<div class=\"infowindow\">" + "<span style=\"font-size:120%;\">%id%</span><br>" + "%creationdate%" +
                    "%alias%" + "%owner%" + "%members%" + "%trusted%" + "%rating%" + "%denied%" + "%flags%" + "%biome%" +
                    "%description%" + "</div>";
    private static final String HIDDEN_INFO_WINDOW =
            "<div class=\"infowindow\"><span style=\"font-size:120%;\">%id%</span></div>";

    /**
     * Owner name of server plots. The dashes prevent conflicts with player names.
     */
    private static final String SERVER_OWNER = "-Server-";

    /**
     * Name of this plugin before version 8.
     */
    private static final String OLD_NAME = "Plot2Dynmap";

    private final List<PlotMap> maps = new ArrayList<>();
    private long updatePeriod;
    private String infoWindow;
    private String infoElement;
    private AreaStyle defStyle;
    private Map<String, AreaStyle> cusStyle;
    private Map<String, AreaStyle> cusWildStyle;
    private Map<String, AreaStyle> ownerStyle;
    private boolean stop;
    private final BiomeCache biomeCache = new BiomeCache();
    private PlotAreaManager plotAreaManager;

    private String formatInfoWindow(final PlotWrapper plot) {
        String v = "<div class=\"plotinfo\">" + (plot.hideInfo() ? HIDDEN_INFO_WINDOW : this.infoWindow) + "</div>";
        v = v.replace("%id%", plot.plotId().toCommaSeparatedString());
        v = v.replace(
                "%alias%",
                this.infoElement.replace("%values%", StringEscapeUtils.escapeHtml4(plot.alias())).replace("%key%", "Alias")
        );
        v = v.replace("%owner%", this.infoElement.replace("%values%", plot.owner()).replace("%key%", "Owner"));
        v = v.replace("%trusted%", this.infoElement.replace("%values%", plot.trusted()).replace("%key%", "Trusted"));
        v = v.replace("%members%", this.infoElement.replace("%values%", plot.helpers()).replace("%key%", "Members"));
        v = v.replace("%denied%", this.infoElement.replace("%values%", plot.denied()).replace("%key%", "Denied"));
        v = v.replace(
                "%flags%",
                this.infoElement.replace("%values%", StringEscapeUtils.escapeHtml4(plot.flags())).replace("%key%", "Flags")
        );
        v = v.replace("%owner%", plot.owner());
        v = v.replace(
                "%creationdate%",
                this.infoElement.replace("%values%", plot.creationDate()).replace("%key%", "Creation Date")
        );
        v = v.replace("%rating%", this.infoElement.replace("%values%", plot.rating()).replace("%key%", "Rating"));
        v = v.replace("%biome%", this.infoElement.replace("%values%", plot.biome()).replace("%key%", "Biome"));
        v = v.replace(
                "%description%",
                this.infoElement
                        .replace("%key%", "Description")
                        .replace("%values%", StringEscapeUtils.escapeHtml4(plot.description()))
        );
        return v;
    }

    /**
     * The flags PlotSquared hides in the plot info. The setting doesn't exist in all supported PlotSquared versions, so it can't
     * be accessed directly.
     */
    private static Collection<?> getHiddenFlags() {
        try {
            return (Collection<?>) Settings.General.class.getField("HIDDEN_PLOT_INFO_FLAGS").get(null);
        } catch (final ReflectiveOperationException e) {
            return List.of();
        }
    }

    private AreaStyle getStyle(final String plotId, final String worldId, final PlotWrapper plot) {
        AreaStyle areaStyle = this.cusStyle.get(worldId + "/" + plotId);
        if (areaStyle == null) {
            areaStyle = this.cusStyle.get(plotId);
        }
        if (areaStyle == null) { /* Check for wildcard style matches */
            for (final String wc : this.cusWildStyle.keySet()) {
                final String[] tok = wc.split("\\|");
                if ((tok.length == 1) && plotId.startsWith(tok[0])) {
                    areaStyle = this.cusWildStyle.get(wc);
                } else if ((tok.length >= 2) && plotId.startsWith(tok[0]) && plotId.endsWith(tok[1])) {
                    areaStyle = this.cusWildStyle.get(wc);
                }
            }
        }
        if (areaStyle == null) { /* Check for owner style matches */
            if (!this.ownerStyle.isEmpty()) {
                String owner = plot.owner();
                if (owner == null) {
                    owner = "unknown";
                }
                areaStyle = this.ownerStyle.get(owner.toLowerCase());
            }
        }
        return areaStyle == null ? this.defStyle : areaStyle;
    }

    private void addMarker(final World world, final PlotWrapper plotWrapper, final List<PlotMarker> markers) {
        final Plot plot = plotWrapper.area().getPlot(plotWrapper.plotId());
        if (plot == null) {
            return;
        }
        final String plotId = plotWrapper.plotId().toCommaSeparatedString();
        final AreaStyle style = getStyle(plotId, world.getName(), plotWrapper);
        markers.add(new PlotMarker(
                world,
                plotId,
                style.label() == null ? plotId : style.label(),
                plot.getRegions(),
                style,
                formatInfoWindow(plotWrapper)
        ));
    }

    @Override
    public void run() {
        if (stop) {
            return;
        }

        final List<PlotMarker> markers = new ArrayList<>();
        try {
            final Collection<?> hiddenFlags = getHiddenFlags();
            for (final World world : getServer().getWorlds()) {
                if (plotAreaManager.hasPlotArea(world.getName())) {
                    // Merged plots share a single marker, which is drawn for their base plot
                    final List<Plot> plots = PlotQuery.newQuery().inWorld(world.getName()).asList().stream()
                            .filter(plot -> plot.hasOwner() && plot.isBasePlot())
                            .toList();
                    if (this.infoWindow.contains("%biome%")) {
                        this.biomeCache.update(world, plots);
                    }
                    for (final Plot plot : plots) {
                        final String owner = DBFunc.SERVER.equals(plot.getOwner())
                                ? SERVER_OWNER
                                : PlotSquared.get().getImpromptuUUIDPipeline().getSingle(plot.getOwnerAbs(), 50);
                        final String[] helpers_list = new String[plot.getMembers().size()];
                        int i = 0;
                        for (UUID member : plot.getMembers()) {
                            helpers_list[i] = PlotSquared.get().getImpromptuUUIDPipeline().getSingle(member, 20);
                            i++;
                        }
                        String helpers = "";
                        if (helpers_list.length > 0) {
                            helpers = StringUtils.join(helpers_list, ",");
                        }
                        final String[] trusted_list = new String[plot.getTrusted().size()];
                        i = 0;
                        for (final UUID trusted : plot.getTrusted()) {
                            trusted_list[i] = PlotSquared.get().getImpromptuUUIDPipeline().getSingle(trusted, 20);
                            i++;
                        }
                        String trusted = "";
                        if (trusted_list.length > 0) {
                            trusted = StringUtils.join(trusted_list, ",");
                        }
                        final String[] denied_list = new String[plot.getDenied().size()];
                        i = 0;
                        for (final UUID deniedPlayer : plot.getDenied()) {
                            denied_list[i] = PlotSquared.get().getImpromptuUUIDPipeline().getSingle(deniedPlayer, 20);
                            i++;
                        }
                        String denied = "";
                        if (denied_list.length > 0) {
                            denied = StringUtils.join(denied_list, ",");
                        }
                        helpers = helpers.isEmpty() ? "None" : helpers;
                        trusted = trusted.isEmpty() ? "None" : trusted;
                        denied = denied.isEmpty() ? "None" : denied;

                        final String alias = plot.getAlias().isEmpty() ? "None" : plot.getAlias();
                        /*final Collection<Flag<?>> plotFlags =
                            FlagManager.getPlotFlags(plot).keySet();
                        if (plotFlags.size() > 0) {
                            flags = StringUtils.join(plotFlags, ",");
                        }*/
                        String flags = plot.getFlags().stream()
                                .filter(flag -> hiddenFlags.stream()
                                        .noneMatch(hidden -> flag.getName().equalsIgnoreCase(String.valueOf(hidden))))
                                .map(flag -> String.format("%s = %s", flag.getName(), flag.getValue()))
                                .collect(Collectors.joining(", "));
                        flags = flags.isEmpty() ? "None" : flags;

                        final long creationDate = Long.parseLong(String.valueOf(plot.getTimestamp()));
                        SimpleDateFormat sdf = new SimpleDateFormat(Settings.Timeformat.DATE_FORMAT);
                        sdf.setTimeZone(TimeZone.getTimeZone(Settings.Timeformat.TIME_ZONE));
                        String newDate = sdf.format(creationDate);

                        final String rating;
                        if (Double.isNaN(plot.getAverageRating())) {
                            rating = "None";
                        } else if (!Settings.General.SCIENTIFIC) {
                            BigDecimal roundRating = BigDecimal.valueOf(plot.getAverageRating()).setScale(
                                    2,
                                    RoundingMode.HALF_UP
                            );
                            rating = String.valueOf(roundRating);
                        } else {
                            rating = Double.toString(plot.getAverageRating());
                        }

                        final String descriptionFlag = plot.getFlag(DescriptionFlag.class);
                        final String description = descriptionFlag.isEmpty() ? "None" : descriptionFlag;

                        final PlotWrapper plotWrapper =
                                new PlotWrapper(owner, helpers, trusted, denied, plot.getId(), alias, flags, plot.getArea(),
                                        newDate, rating, this.biomeCache.get(plot), description,
                                        plot.getFlag(HideInfoFlag.class)
                                );
                        addMarker(world, plotWrapper, markers);
                    }
                }
            }
        } catch (final Exception e) {
            e.printStackTrace();
        }

        for (final PlotMap map : this.maps) {
            try {
                map.update(markers);
            } catch (final Exception e) {
                getLogger().log(Level.SEVERE, "Failed to update the plot markers", e);
            }
        }

        getServer().getScheduler().runTaskLaterAsynchronously(this, this, updatePeriod);
    }

    @Override
    public void onEnable() {
        // Just to be safe on our side. Prior versions should not load anyway...
        if (!Bukkit.getPluginManager().getPlugin("PlotSquared").getDescription().getVersion().startsWith("7")) {
            getLogger().severe("PlotSquared 7.x is required for Plot2Map to work!");
            getLogger().severe("Please update PlotSquared: https://www.spigotmc.org/resources/77506/");
            getLogger().severe("Disabling Plot2Map...");
            Bukkit.getPluginManager().disablePlugin(this);
            return;
        }
        if (Bukkit.getPluginManager().getPlugin(OLD_NAME) != null) {
            getLogger().severe("Plot2Dynmap has been renamed to Plot2Map, but both plugins are installed!");
            getLogger().severe("Please delete the old Plot2Dynmap jar from your plugins folder and restart the server.");
            getLogger().severe("Disabling Plot2Map...");
            Bukkit.getPluginManager().disablePlugin(this);
            return;
        }
        migrateConfig();
        final FileConfiguration config = getConfig();
        this.plotAreaManager = PlotSquared.get().getPlotAreaManager();

        config.options().copyDefaults(true);
        saveConfig();

        addMaps(LayerSettings.of(config));
        if (this.maps.isEmpty()) {
            getLogger().severe("Plot2Map requires dynmap or squaremap to work, but none of them is available!");
            getLogger().severe("Disabling Plot2Map...");
            Bukkit.getPluginManager().disablePlugin(this);
            return;
        }
        final Metrics metrics = new Metrics(this, 6400);

        this.infoWindow = config.getString("infowindow", DEF_INFO_WINDOW);
        this.infoElement = config.getString("infoelement", DEF_INFO_ELEMENT);

        /* Get style information */
        this.defStyle = AreaStyle.of(config, "plotstyle");
        this.cusStyle = new HashMap<>();
        this.ownerStyle = new HashMap<>();
        this.cusWildStyle = new HashMap<>();
        ConfigurationSection configurationSection = config.getConfigurationSection("custstyle");
        if (configurationSection != null) {
            final Set<String> ids = configurationSection.getKeys(false);

            for (final String id : ids) {
                if (id.indexOf('|') >= 0) {
                    this.cusWildStyle.put(id, AreaStyle.of(config, "custstyle." + id, this.defStyle));
                } else {
                    this.cusStyle.put(id, AreaStyle.of(config, "custstyle." + id, this.defStyle));
                }
            }
        }
        configurationSection = config.getConfigurationSection("ownerstyle");
        if (configurationSection != null) {
            final Set<String> ids = configurationSection.getKeys(false);

            for (final String id : ids) {
                this.ownerStyle.put(id.toLowerCase(), AreaStyle.of(config, "ownerstyle." + id, this.defStyle));
            }
        }

        /* Set up update job - based on period */
        int per = config.getInt("update.period", 60);
        if (per < 15) {
            per = 15;
        }
        this.updatePeriod = per * 20L;
        this.stop = false;
        getServer().getScheduler().runTaskLaterAsynchronously(this, this, 420L);
    }

    /**
     * Copies the config of Plot2Dynmap, unless there already is one for Plot2Map.
     */
    private void migrateConfig() {
        final Path config = new File(getDataFolder(), "config.yml").toPath();
        final Path oldConfig = getDataFolder().toPath().resolveSibling(OLD_NAME).resolve("config.yml");
        if (Files.exists(config) || !Files.exists(oldConfig)) {
            return;
        }
        try {
            Files.createDirectories(config.getParent());
            Files.copy(oldConfig, config);
            getLogger().info("Copied the existing config of Plot2Dynmap to " + config);
        } catch (final IOException e) {
            getLogger().log(Level.SEVERE, "Failed to copy the existing config of Plot2Dynmap", e);
        }
    }

    private void addMaps(final LayerSettings settings) {
        final PluginManager pluginManager = getServer().getPluginManager();
        final Plugin dynmap = pluginManager.getPlugin("dynmap");
        if (dynmap != null && dynmap.isEnabled()) {
            try {
                this.maps.add(DynmapPlotMap.create(dynmap, settings));
                getLogger().info("Displaying plots on dynmap");
            } catch (final IllegalStateException e) {
                getLogger().severe("Failed to set up dynmap: " + e.getMessage());
            }
        }
        if (pluginManager.isPluginEnabled("squaremap")) {
            this.maps.add(SquaremapPlotMap.create(settings));
            getLogger().info("Displaying plots on squaremap");
        }
    }

}
